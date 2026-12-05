# Phase 6, criterion (5) of 23.10 (E-P61): the artifacts built with Scala 3.9.0 under an application compiled with 3.10.1.
# In a scratch copy (never the working tree, never ~/.ivy2/local): the copy's core, path artifact and engine are
# refreshed from the repository and published with Scala 3.9.0 as 1.1.0-scratch to a private file repository; the
# consumer (this directory, copied next to it) is compiled with 3.10.1 and with 3.9.0 and run; both outputs must agree
# but for their first line, which names the compiler.
# Usage (PowerShell): spikes/scala-next-consumer/run.ps1 -Repo <this repository> -Copy <a copy of it, as for
# spikes/api-additions> [-Out <directory>]; writes <Out>/scala-next-consumer-*.txt, by default <Repo>/target/phase6.
param([Parameter(Mandatory)][string]$Repo, [Parameter(Mandatory)][string]$Copy, [string]$Out = '')
$R = (Resolve-Path $Repo).Path
$C = (Resolve-Path $Copy).Path
$out = if ($Out) { $Out } else { "$R\target\phase6" }
New-Item -ItemType Directory -Force $out | Out-Null
$out = (Resolve-Path $out).Path
Set-Location $C
foreach ($d in 'core', 'path', 'resolution') { Remove-Item -Recurse -Force "$C\$d\src" ; Copy-Item "$R\$d\src" "$C\$d" -Recurse -Force }
Copy-Item "$R\build.sbt" "$C\build.sbt" -Force
Remove-Item "$C\apitest.sbt" -ErrorAction SilentlyContinue
$repo = $C.Replace([string][char]92, '/') + '/consumer-repo'
Remove-Item -Recurse -Force "$C\consumer-repo" -ErrorAction SilentlyContinue
Set-Content -Encoding utf8 "$C\consumer.sbt" "ThisBuild / publishTo := Some(Resolver.file(`"consumer`", file(`"$repo`")))`nThisBuild / version := `"1.1.0-scratch`"`n"
$env:SBT_LOCAL_CACHE = "$C/target/sbt-local-cache"
Remove-Item Env:SCALA_EE_API_BASELINE -ErrorAction SilentlyContinue
Remove-Item Env:SCALA_EE_PATH_API_BASELINE -ErrorAction SilentlyContinue
Remove-Item Env:SCALA_EE_SCALA_VERSION -ErrorAction SilentlyContinue
sbt --server -batch scalaEeProperty/publish scalaEePropertyPath/publish scalaEePropertyResolution/publish 2>&1 | Out-File -Encoding utf8 "$C\target-consumer-publish.txt"
"publish with Scala 3.9.0: exit $LASTEXITCODE"
Get-ChildItem -Recurse consumer-repo -Filter *.jar | Where-Object { $_.Name -notmatch 'sources|javadoc' } | Select-Object -ExpandProperty Name

$app = "$C\consumer-app"
Remove-Item -Recurse -Force $app -ErrorAction SilentlyContinue
New-Item -ItemType Directory $app | Out-Null
Copy-Item "$R\spikes\scala-next-consumer\build.sbt" $app ; Copy-Item "$R\spikes\scala-next-consumer\project" $app -Recurse ; Copy-Item "$R\spikes\scala-next-consumer\app" $app -Recurse
Set-Location $app
$env:SCALA_EE_SCRATCH_REPO = $repo
$env:SBT_LOCAL_CACHE = "$app/target/sbt-local-cache"
foreach ($v in '3.10.1', '3.9.0') {
  $env:CONSUMER_SCALA = $v
  sbt --server -batch app/run 2>&1 | Out-File -Encoding utf8 "$app\run-$v.txt"
  "consumer compiled with ${v}: exit $LASTEXITCODE"
  # the program's lines (a forked run's output, with or without sbt's [info] prefix), after a line naming the compiler
  $lines = Get-Content "$app\run-$v.txt" | ForEach-Object { $_ -replace '^\[info\] ', '' } |
    Where-Object { $_ -match '^(Person|    |composition|slot|both|core:)' }
  @("compiled with Scala $v") + $lines | Set-Content -Encoding utf8 "$out\scala-next-consumer-$v.txt"
}
$a = Get-Content "$out\scala-next-consumer-3.10.1.txt" | Select-Object -Skip 1
$b = Get-Content "$out\scala-next-consumer-3.9.0.txt" | Select-Object -Skip 1
$diff = Compare-Object $a $b
"lines: 3.10.1 $($a.Count + 1), 3.9.0 $($b.Count + 1); differences but the compiler line: $(@($diff).Count)"
