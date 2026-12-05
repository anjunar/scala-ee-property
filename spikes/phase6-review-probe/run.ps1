# E-P66: the independent review's probe of phase 6 (written by the reviewer, Claude Fable; docs/phase6/report.md,
# section 15), run on a copy of this repository, never on the working tree: the probe project is appended to the copy's
# build.sbt. 226 cases (snippets/*.txt, plus renamed.txt for the test DSL's renamed entry points), each compiled with
# the Scala compiler at run time against the copy's class path; the outcome per case: RESULT (compiled and ran), ERROR
# (rejected, with the compiler's messages), COMPILER (the compiler crashed).
# Usage (PowerShell): .\run.ps1 -Copy <empty directory> -Out <directory>; runs Scala 3.9.0, then 3.10.1.
param([Parameter(Mandatory)][string]$Copy, [Parameter(Mandatory)][string]$Out)
$repo = (Resolve-Path "$PSScriptRoot\..\..").Path
New-Item -ItemType Directory -Force $Copy, $Out | Out-Null
robocopy $repo $Copy /E /XD target .git .bsp .idea .scala-build .metals .bloop /NFL /NDL /NJH /NJS /NP | Out-Null
robocopy "$PSScriptRoot\probe" "$Copy\probe" /E /NFL /NDL /NJH /NJS /NP | Out-Null
Get-Content "$repo\build.sbt", "$PSScriptRoot\probe-block.sbt" | Set-Content -Encoding utf8 "$Copy\build.sbt"
$snippets = Get-ChildItem "$Copy\probe\snippets\*.txt" | Where-Object Name -ne 'renamed.txt' | ForEach-Object { $_.FullName.Replace('\', '/') }
$renamed  = "$Copy\probe\snippets\renamed.txt".Replace('\', '/')
Set-Location $Copy
foreach ($v in '3.9.0', '3.10.1') {
  if ($v -eq '3.9.0') { Remove-Item Env:SCALA_EE_SCALA_VERSION -ErrorAction SilentlyContinue } else { $env:SCALA_EE_SCALA_VERSION = $v }
  $env:SBT_LOCAL_CACHE = "$Copy\target\sbt-cache-$v".Replace('\', '/')
  $o = "$Out\probe-$v.txt".Replace('\', '/'); $r = "$Out\renamed-$v.txt".Replace('\', '/')
  & sbt --server -batch "probe/run $o $($snippets -join ' ')" "probe/run $r $renamed" 2>&1 | Out-File -Encoding utf8 "$Out\sbt-$v.log"
  "$v exit $LASTEXITCODE"
}
