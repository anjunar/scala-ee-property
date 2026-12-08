# A-P2 of the Anjunar stack plan: B-P6, B-P7, B-P8 and B-P11 before and after XR-O2 (collections that load on access,
# every read and write calls ensureLoaded first). A is the tree before XR-O2 (705f969^), B the release v1.0.0 (e10f215),
# which carries XR-O2 and nothing else of the core since A. Both run alternately, round by round, on the P-cores
# (affinity 0xFFFF, inherited by sbt and the forks), each in its own sbt server, shut down after each run, at the
# benchmarks' own sizes (the sizes of E-P31). Holds IdeaProjects\LOADRUN.lock for the whole run.
param([Parameter(Mandatory)] [string]$A, [Parameter(Mandatory)] [string]$B, [Parameter(Mandatory)] [string]$Out,
      [int]$Rounds = 2, [int]$From = 1)
$ErrorActionPreference = 'Stop'
$lock = 'C:\Users\Patrick\IdeaProjects\LOADRUN.lock'
if (Test-Path $lock) { throw "LOADRUN.lock exists: $(Get-Content $lock -Raw)" }
"Anjunar-Stack-Plan thread (Property A-P2: JMH A/B of B-P6, B-P7, B-P8, B-P11 before and after XR-O2), round(s) $From.., started $(Get-Date -Format o)" | Set-Content $lock
try {
  [System.Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity = [IntPtr]0xFFFF
  New-Item -ItemType Directory -Force $Out | Out-Null
  $trees = @{ A = $A; B = $B }
  $sel = '.*ListMutation.* .*ListSetAll.* .*ListenerRegistration.* .*SetMapMutation.*'
  foreach ($tree in $trees.Values) { Push-Location $tree; sbt --server -batch shutdown | Out-Null; Pop-Location }
  "processors: $([Environment]::ProcessorCount), affinity 0x{0:X}" -f [System.Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity.ToInt64() | Tee-Object -Append "$Out\run.txt"
  for ($r = $From; $r -lt $From + $Rounds; $r++) {
    foreach ($k in @('A', 'B')) {
      $json = "$Out\$k-$r.json".Replace([string][char]92, "/")
      Push-Location $trees[$k]
      "round $r $k start $(Get-Date -Format o)" | Tee-Object -Append "$Out\run.txt"
      sbt --server -batch "benchmarks/Jmh/run -f 1 -wi 5 -i 5 -prof gc -rf json -rff $json -jvmArgsAppend -XX:-UseJVMCICompiler $sel" *> "$Out\$k-$r.log"
      "round $r $k exit $LASTEXITCODE $(Get-Date -Format o)" | Tee-Object -Append "$Out\run.txt"
      sbt --server -batch shutdown | Out-Null
      Pop-Location
    }
  }
} finally {
  Remove-Item $lock -ErrorAction SilentlyContinue
  "lock released $(Get-Date -Format o)" | Tee-Object -Append "$Out\run.txt"
}
