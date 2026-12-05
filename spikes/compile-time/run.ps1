# Phase 6c, criterion (11) of 23.10 (A-P12, E-P62): the compile time of a file with 100 queries, on Scala 3.10.1 and
# 3.9.0. Needs the private file repository of spikes/scala-next-consumer/run.ps1 (the path artifact as 1.1.0-scratch,
# built with 3.9.0). Works in a copy of this directory under -Work; writes <Out>/compile-time-<version>.txt.
# Usage (PowerShell): spikes/compile-time/run.ps1 -Repo <this repository> -ScratchRepo <copy>/consumer-repo -Work <dir> [-Out <dir>]
param([Parameter(Mandatory)][string]$Repo, [Parameter(Mandatory)][string]$ScratchRepo, [Parameter(Mandatory)][string]$Work, [string]$Out = '')
$R = (Resolve-Path $Repo).Path
$out = if ($Out) { $Out } else { "$R\target\phase6" }
New-Item -ItemType Directory -Force $out | Out-Null
$out = (Resolve-Path $out).Path
Remove-Item -Recurse -Force $Work -ErrorAction SilentlyContinue
Copy-Item "$R\spikes\compile-time" $Work -Recurse
Set-Location $Work
$env:SCALA_EE_SCRATCH_REPO = (Resolve-Path $ScratchRepo).Path.Replace([string][char]92, '/')
$env:SBT_LOCAL_CACHE = "$Work/target/sbt-local-cache"
$sources = "$Work\sources".Replace([string][char]92, '/')
foreach ($v in '3.10.1', '3.9.0') {
  $env:CONSUMER_SCALA = $v
  sbt --server -batch "measure/run $sources" 2>&1 | Out-File -Encoding utf8 "$Work\measure-$v.txt"
  "measure with ${v}: exit $LASTEXITCODE"
  Get-Content "$Work\measure-$v.txt" | ForEach-Object { $_ -replace '^\[info\] ', '' } |
    Where-Object { $_ -match '^(compiler|cold|warm|the queries)' } | Set-Content -Encoding utf8 "$out\compile-time-$v.txt"
  Get-Content "$out\compile-time-$v.txt"
}
