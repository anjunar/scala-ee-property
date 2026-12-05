# Phase 6, criterion (5) of 23.10 (E-P60): the engine of 1.1 adds to the engine of 1.0 and changes nothing; the path
# artifact's release check works. In a scratch copy (never the working tree, never ~/.ivy2/local). The repository has
# no history, so the baseline engine is the engine of this working tree without phase 6's additions: without
# ResolvedPath.scala, without PropertyResolver.resolve(path) and its cache, without the dependency on the path artifact.
# The baseline path artifact is this working tree's, with two extra private[property] members (HolderNames.probe,
# CaptureMarker.probe). Both are published as 0.1.0-SNAPSHOT with Scala 3.9.0 to a private file repository; then, with
# SCALA_EE_API_BASELINE and SCALA_EE_PATH_API_BASELINE set to it:
#   A. the working tree's engine and path artifact: must pass (additions only; private[property] members removed);
#   B. the engine's resolve(descriptor) with a defaulted second parameter: must fail (the negative control);
#   C. the path artifact with a public method added (PropertyPath.isEmpty): must pass;
#   D. the path artifact without PropertyPath./ (composition): must fail.
# Usage (PowerShell): spikes/api-additions/additions-test.ps1 -Repo <this repository> -Copy <a copy of it, made with
# robocopy without target, .git, .bsp and .scala-build> [-Out <directory>]. The copy is changed; of the repository only
# -Out is written, by default <Repo>/target/phase6, which receives the summaries api-additions-*.txt.
param([Parameter(Mandatory)][string]$Repo, [Parameter(Mandatory)][string]$Copy, [string]$Out = '')
$R = (Resolve-Path $Repo).Path
$C = (Resolve-Path $Copy).Path
$out = if ($Out) { $Out } else { "$R\target\phase6" }
New-Item -ItemType Directory -Force $out | Out-Null
$out = (Resolve-Path $out).Path
Set-Location $C
Remove-Item -Recurse -Force "$C\apitest-repo" -ErrorAction SilentlyContinue
$repo = $C.Replace([string][char]92, '/') + '/apitest-repo'
Set-Content -Encoding utf8 "$C\apitest.sbt" "ThisBuild / publishTo := Some(Resolver.file(`"apitest`", file(`"$repo`")))`nThisBuild / resolvers += `"apitest`" at `"file:///$repo`"`n"
$env:SBT_LOCAL_CACHE = "$C/target/sbt-local-cache"
Remove-Item Env:SCALA_EE_API_BASELINE -ErrorAction SilentlyContinue
Remove-Item Env:SCALA_EE_PATH_API_BASELINE -ErrorAction SilentlyContinue
Remove-Item Env:SCALA_EE_SCALA_VERSION -ErrorAction SilentlyContinue

function Edit-Source([string]$path, [string]$old, [string]$new) {
  $text = Get-Content -Raw $path
  if (-not $text.Contains($old)) { throw "not found in ${path}: $old" }
  $text.Replace($old, $new) | Set-Content -NoNewline -Encoding utf8 $path
}
function Restore([string]$dir) {
  Remove-Item -Recurse -Force "$C\$dir\src" ; Copy-Item "$R\$dir\src" "$C\$dir" -Recurse -Force
}
$res  = "$C\resolution\src\main\scala\com\anjunar\scalaee\property\resolution"
$path = "$C\path\src\main\scala\com\anjunar\scalaee\property\path"

function Invoke-Check([string]$name, [string]$file, [string]$expect) {
  sbt --server -batch apiCheck 2>&1 | Out-File -Encoding utf8 "$C\target-apicheck-$name.txt"
  $code = $LASTEXITCODE
  Copy-Item "$C\target\phase5\api\summary.txt" "$out\api-additions-$file.txt" -Force
  $result = (Get-Content "$C\target\phase5\api\summary.txt" | Where-Object { $_ -match '^result: ' }) -join ' '
  "$name exit $code, $result (expected: $expect)"
}

"== baseline: the engine without phase 6's additions; the path artifact with two private[property] probes"
Copy-Item "$R\build.sbt" "$C\build.sbt" -Force
Restore 'core' ; Restore 'resolution' ; Restore 'path'
Remove-Item "$res\ResolvedPath.scala"
Edit-Source "$res\PropertyResolver.scala" "import com.anjunar.scalaee.property.path.PropertyPath`n" ''
Edit-Source "$res\PropertyResolver.scala" "  private val paths = new ConcurrentHashMap[PropertyPath[?, ?], ResolvedPath[?, ?]]()`n" ''
$text  = Get-Content -Raw "$res\PropertyResolver.scala"
$start = $text.IndexOf('  /** The canonical path `path` resolved step by step')
$end   = $text.IndexOf('  /** The model of `descriptor`')
if ($start -lt 0 -or $end -lt $start) { throw 'resolve(path) not found' }
$text.Remove($start, $end - $start) | Set-Content -NoNewline -Encoding utf8 "$res\PropertyResolver.scala"
Edit-Source "$C\build.sbt" '.dependsOn(coreMatrix, pathMatrix)' '.dependsOn(coreMatrix)'
Edit-Source "$path\PathMacros.scala" 'private[property] object HolderNames:' "private[property] object HolderNames:`n  private[property] def probe: Int = 1"
Edit-Source "$path\PathCapture.scala" 'private[property] object CaptureMarker:' "private[property] object CaptureMarker:`n  private[property] def probe: Int = 2"
Select-String -Path "$res\PropertyResolver.scala" -Pattern 'PropertyPath|paths' | ForEach-Object { "still in the baseline engine: " + $_.Line.Trim() }
Select-String -Path "$path\PathMacros.scala", "$path\PathCapture.scala" -Pattern 'def probe' | ForEach-Object { $_.Line.Trim() }
sbt --server -batch scalaEeProperty/publish scalaEePropertyPath/publish scalaEePropertyResolution/publish 2>&1 | Out-File -Encoding utf8 "$C\target-publish.txt"
"publish exit $LASTEXITCODE"
Get-ChildItem -Recurse apitest-repo -Filter *.jar | Select-Object -ExpandProperty Name

"== new: the working tree's build, engine and path artifact"
Copy-Item "$R\build.sbt" "$C\build.sbt" -Force
Restore 'resolution' ; Restore 'path'
$env:SCALA_EE_API_BASELINE      = '0.1.0-SNAPSHOT'
$env:SCALA_EE_PATH_API_BASELINE = '0.1.0-SNAPSHOT'

"== A. the working tree"
Invoke-Check 'A' 'A-working-tree' 'PASS'

"== B. the engine's resolve(descriptor) with a defaulted second parameter"
Edit-Source "$res\PropertyResolver.scala" '  def resolve[T](descriptor: ClassDescriptor[T]): PropertyModel[T] = model(descriptor, Nil)' '  def resolve[T](descriptor: ClassDescriptor[T], strict: Boolean = false): PropertyModel[T] = model(descriptor, Nil)'
Invoke-Check 'B' 'B-engine-break' 'FAIL'
Restore 'resolution'

"== C. the path artifact with a public method added"
Edit-Source "$path\PropertyPath.scala" '  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W]' "  def isEmpty: Boolean = steps.isEmpty`n`n  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W]"
Invoke-Check 'C' 'C-path-addition' 'PASS'
Restore 'path'

"== D. the path artifact without PropertyPath./"
$text  = Get-Content -Raw "$path\PropertyPath.scala"
$line  = $text.IndexOf('  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W]')
$after = $text.IndexOf("`n", $line)
if ($line -lt 0) { throw '/ not found' }
$text.Remove($line, $after - $line + 1) | Set-Content -NoNewline -Encoding utf8 "$path\PropertyPath.scala"
Invoke-Check 'D' 'D-path-break' 'FAIL'
Restore 'path'
