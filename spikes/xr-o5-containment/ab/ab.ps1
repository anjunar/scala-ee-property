# E-P81: an A/B of Property's budgets, v1.0.0 (A) against this tree with XR-O5 (B), alternately, on the P-cores of the
# reference machine (affinity 0xFFFF). A is `git archive v1.0.0 | tar -x -C <dir>` of this repository; Hooked runs on B
# only, since 1.0 has no containment hook. Outputs: <out>/{A,B}-<round>.json and .log, and <out>/run.txt.
# Compare with: node ab-compare.mjs <out> <round>...
param([Parameter(Mandatory)] [string]$A, [Parameter(Mandatory)] [string]$B, [Parameter(Mandatory)] [string]$Out,
      [int]$Rounds = 2, [int]$First = 1)
$ErrorActionPreference = 'Stop'
[System.Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity = [IntPtr]0xFFFF
New-Item -ItemType Directory -Force $Out | Out-Null
$trees = @{ A = $A; B = $B }
$sel = '.*Scalar.baselineFieldWrite .*Scalar.bp2Set.* .*Scalar.baselineWriteAndDirectListenerCall .*Scalar.bp3SetWithOneListener .*ListMutation.baselineArrayBuffer.* .*ListMutation.bp6AddAndRemoveLast .*ListMutation.bp6Update .*ListSetAll.bp7SetAllTwoEdits .*ListSetAll.bp7SetAllUnchanged .*SetMapMutation.baselineLinkedHashSet.* .*SetMapMutation.bp11SetAddAndRemove .*ListenerRegistration.*'
foreach ($tree in $trees.Values) { Push-Location $tree; sbt --server -batch shutdown | Out-Null; Pop-Location }
"processors: $([Environment]::ProcessorCount), affinity 0x{0:X}" -f [System.Diagnostics.Process]::GetCurrentProcess().ProcessorAffinity.ToInt64() | Tee-Object -Append "$Out\run.txt"
for ($r = $First; $r -lt $First + $Rounds; $r++) {
  foreach ($k in @('A', 'B')) {
    $extra = if ($k -eq 'B') { ' .*Hooked.*' } else { '' }
    $json = "$Out\$k-$r.json".Replace([string][char]92, "/")
    Push-Location $trees[$k]
    "round $r $k start $(Get-Date -Format o)" | Tee-Object -Append "$Out\run.txt"
    sbt --server -batch "benchmarks/Jmh/run -f 1 -wi 5 -i 5 -p n=100 -prof gc -rf json -rff $json -jvmArgsAppend -XX:-UseJVMCICompiler $sel$extra" *> "$Out\$k-$r.log"
    "round $r $k exit $LASTEXITCODE $(Get-Date -Format o)" | Tee-Object -Append "$Out\run.txt"
    sbt --server -batch shutdown | Out-Null
    Pop-Location
  }
}
