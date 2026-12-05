# Phase 5, E-P43 and E-P55: the API check against a published baseline, in a scratch copy (never the working tree, never
# ~/.ivy2/local). Baseline: the core with two extra private[property] members (one in the class Property, one in the
# trait Observable), published as 0.1.0-SNAPSHOT with Scala 3.9.0 to a private file repository. New: the core without
# them, plus a changed internal method (Context.reset) and a changed private[property] method (Tracker.end, internal
# package).
#   A. no rule at all: what each tool reports by itself;
#   B. the rules of api-check/exclusions.txt: must pass;
#   C. the same, and Property.modify removed: must fail;
#   D. the rules, and Context.exitBatch, which the inline Property.batch compiles into its callers, with a defaulted
#      second parameter: must fail (phase 5 review, F1);
#   E. the rules, the core of B compiled with Scala 3.10.1: must pass, the release not compared on that axis (F4);
#   F. the rules, and Context.current, a member of the object Context that the inline Property.batch calls first,
#      renamed: must fail (F1, the object's name form).
# Usage (PowerShell): spikes/api-baseline/baseline-test.ps1 -Repo <this repository> -Copy <a copy of it, e.g. made with
# robocopy without target, .git and .bsp> [-Out <directory>]. The copy is changed; of the repository only -Out is
# written, by default <Repo>/target/phase5, which receives the summaries api-check-baseline-*.txt (E-P43, E-P55).
param([Parameter(Mandatory)][string]$Repo, [Parameter(Mandatory)][string]$Copy, [string]$Out = '')
$R = (Resolve-Path $Repo).Path
$C = (Resolve-Path $Copy).Path
$out = if ($Out) { $Out } else { "$R\target\phase5" }
New-Item -ItemType Directory -Force $out | Out-Null
$out = (Resolve-Path $out).Path
Set-Location $C
Copy-Item "$R\build.sbt" "$C\build.sbt" -Force
Copy-Item "$R\project\ApiCheck.scala" "$C\project\ApiCheck.scala" -Force
Copy-Item "$R\api-check\exclusions.txt" "$C\api-check\exclusions.txt" -Force
Remove-Item -Recurse -Force "$C\api-check\tool\src" ; Copy-Item "$R\api-check\tool\src" "$C\api-check\tool" -Recurse -Force
Remove-Item -Recurse -Force "$C\resolution\src" ; Copy-Item "$R\resolution\src" "$C\resolution" -Recurse -Force
Remove-Item -Recurse -Force "$C\core\src" ; Copy-Item "$R\core\src" "$C\core" -Recurse -Force
Remove-Item -Recurse -Force "$C\apitest-repo" -ErrorAction SilentlyContinue
$repo = $C.Replace([string][char]92, '/') + '/apitest-repo'
Set-Content -Encoding utf8 "$C\apitest.sbt" "ThisBuild / publishTo := Some(Resolver.file(`"apitest`", file(`"$repo`")))`nThisBuild / resolvers += `"apitest`" at `"file:///$repo`"`n"
$env:SBT_LOCAL_CACHE = "$C/target/sbt-local-cache"
Remove-Item Env:SCALA_EE_API_BASELINE -ErrorAction SilentlyContinue
Remove-Item Env:SCALA_EE_SCALA_VERSION -ErrorAction SilentlyContinue

function Edit-Source([string]$path, [string]$old, [string]$new) {
  $text = Get-Content -Raw $path
  if (-not $text.Contains($old)) { throw "not found in ${path}: $old" }
  $text.Replace($old, $new) | Set-Content -NoNewline -Encoding utf8 $path
}
$core = "$C\core\src\main\scala\com\anjunar\scalaee\property"

function Set-NewCore {
  Remove-Item -Recurse -Force "$C\core\src" ; Copy-Item "$R\core\src" "$C\core" -Recurse -Force
  Edit-Source "$core\internal\Context.scala" '  def reset(): Unit =' '  def reset(full: Boolean = true): Unit ='
  Edit-Source "$core\Tracking.scala" '    private[property] def end(): Unit =' '    private[property] def end(quiet: Boolean = false): Unit ='
}

function Invoke-Check([string]$name, [string]$file, [string]$expect) {
  sbt --server -batch apiCheck 2>&1 | Out-File -Encoding utf8 "$C\target-apicheck-$name.txt"
  $code = $LASTEXITCODE
  Copy-Item "$C\target\phase5\api\summary.txt" "$out\api-check-baseline-$file.txt" -Force
  $result = (Get-Content "$C\target\phase5\api\summary.txt" | Where-Object { $_ -match '^result: ' }) -join ' '
  "$name exit $code, $result (expected: $expect)"
}

"== baseline: the core with two extra private[property] members, Scala 3.9.0"
Edit-Source "$core\Property.scala" '  def modify(f: T => T): Unit = node.set(f(get))' "  def modify(f: T => T): Unit = node.set(f(get))`n`n  private[property] def probeInClass: Int = 1"
Edit-Source "$core\Observable.scala" '  private[property] def node: Node' "  private[property] def node: Node`n  private[property] def probeInTrait: Int = 2"
Select-String -Path "$core\Property.scala", "$core\Observable.scala" -Pattern 'probeIn' | ForEach-Object { $_.Line.Trim() }
sbt --server -batch scalaEeProperty/publish scalaEePropertyResolution/publish 2>&1 | Out-File -Encoding utf8 "$C\target-publish.txt"
"publish exit $LASTEXITCODE"
Get-ChildItem -Recurse apitest-repo -Filter *.jar | Select-Object -ExpandProperty Name

"== new: without them; Context.reset and Tracker.end changed"
Set-NewCore
$env:SCALA_EE_API_BASELINE = '0.1.0-SNAPSHOT'

"== A. no rule"
Set-Content -Encoding utf8 "$C\api-check\exclusions.txt" "# none`n"
Invoke-Check 'A' 'A-no-rule' 'FAIL'

"== B. the rules of api-check/exclusions.txt"
Copy-Item "$R\api-check\exclusions.txt" "$C\api-check\exclusions.txt" -Force
Invoke-Check 'B' 'B-rules' 'PASS'

"== C. the rules, and Property.modify removed"
Edit-Source "$core\Property.scala" "  def modify(f: T => T): Unit = node.set(f(get))`n" ''
Invoke-Check 'C' 'C-break' 'FAIL'

"== D. the rules, and Context.exitBatch(outermost, deliver = true), called by the inline Property.batch"
Set-NewCore
Edit-Source "$core\internal\Context.scala" '  def exitBatch(outermost: Boolean): Unit =' '  def exitBatch(outermost: Boolean, deliver: Boolean = true): Unit ='
Invoke-Check 'D' 'D-inline-entry' 'FAIL'

"== E. the rules, the core of B compiled with Scala 3.10.1 against the 3.9.0 release"
Set-NewCore
$env:SCALA_EE_SCALA_VERSION = '3.10.1'
Invoke-Check 'E' 'E-scala-next' 'PASS, release not compared'
Remove-Item Env:SCALA_EE_SCALA_VERSION

"== F. the rules, and Context.current renamed, the member of the object Context that the inline Property.batch calls first"
Set-NewCore
Get-ChildItem -Recurse -Filter *.scala "$C\core\src\main\scala" | ForEach-Object {
  $text = Get-Content -Raw $_.FullName
  if ($text.Contains('Context.current')) { $text.Replace('Context.current', 'Context.currentContext') | Set-Content -NoNewline -Encoding utf8 $_.FullName }
}
Edit-Source "$core\internal\Context.scala" '  def current: Context = local.get()' '  def currentContext: Context = local.get()'
Invoke-Check 'F' 'F-inline-object' 'FAIL'

"== restore the copy"
Remove-Item -Recurse -Force "$C\core\src" ; Copy-Item "$R\core\src" "$C\core" -Recurse -Force
Remove-Item "$C\apitest.sbt"
Remove-Item Env:SCALA_EE_API_BASELINE
"done"
