# Mutation check of the collection tests (phase 2, E-P29): each mutation plants one realistic defect in the core, runs
# CollectionPropertySuite, CollectionItemPropertySuite and CoreSuite on the JVM, and restores the file, also if the run
# fails. The tests must fail for every mutation; the failing labels show which oracle caught the defect.
#
# Run from the repository root in PowerShell, with the sbt server reachable by the thin client:
#   $env:SBT_LOCAL_CACHE="$PWD/target/sbt-local-cache"; ./spikes/collection-mutations/Run-Mutations.ps1
param([string]$Out = "target/collection-mutations.txt")

$api      = "core/src/main/scala/com/anjunar/scalaee/property"
$internal = "$api/internal"
$mutations = @(
  @{ Name = "M1 a delivered listener's baseline moves to the log end instead of the delivery's end position (5.6, G1)";
     File = "$internal/CollectionNode.scala";
     Old  = "finally if r.baseVersion < endPosition then r.baseVersion = endPosition";
     New  = "finally if r.baseVersion < endPosition then r.baseVersion = logEnd" },
  @{ Name = "M2 the set fold reports an element removed and added again as added (7.5, net changes)";
     File = "$internal/SetMapNodes.scala";
     Old  = "      if first.added && last.added then";
     New  = "      if last.added then" },
  @{ Name = "M3 sortInPlace logs the inverse permutation (7.3, Permuted)";
     File = "$internal/ListNode.scala";
     Old  = "ListStep.Permuted(0, ArraySeq.unsafeWrapArray(permutation))";
     New  = "ListStep.Permuted(0, ArraySeq.unsafeWrapArray(order))" },
  @{ Name = "M4 the map fold drops the old value of a key removed and put again (7.6)";
     File = "$internal/SetMapNodes.scala";
     Old  = "byKey.get(e.key) match";
     New  = "byKey.remove(e.key); byKey.get(e.key) match" },
  @{ Name = "M5 netRemoved/netInserted (hashed) keep a cancelled element at the head of its chain (7.3, multiset difference)";
     File = "$api/Changes.scala";
     Old  = "else if hashed then heads.update(h, next(j))";
     New  = "else if hashed then ()" }
)

$utf8 = New-Object System.Text.UTF8Encoding($false)
$log = New-Object System.Collections.Generic.List[string]
$log.Add("Mutation check of the collection tests, $(Get-Date -Format o)")
foreach ($m in $mutations) {
  $path = Join-Path (Get-Location) $m.File
  $original = [System.IO.File]::ReadAllText($path, $utf8)
  $count = ([regex]::Matches($original, [regex]::Escape($m.Old))).Count
  $log.Add("")
  $log.Add("=== $($m.Name)")
  $log.Add("file $($m.File); occurrences of the original text: $count")
  if ($count -ne 1) { $log.Add("SKIPPED: the original text must occur exactly once"); continue }
  try {
    [System.IO.File]::WriteAllText($path, $original.Replace($m.Old, $m.New), $utf8)
    $result = sbt --client "scalaEePropertyTests/testOnly com.anjunar.scalaee.property.CollectionPropertySuite com.anjunar.scalaee.property.CollectionItemPropertySuite com.anjunar.scalaee.property.CoreSuite" 2>&1 |
      ForEach-Object { ($_ -replace "`e\[[0-9;]*m", "") }
    $lines = $result | Where-Object { $_ -match "Falsified|Passed|passed:|failed:|^\s*\+ mirror|==> X|listener|invariant|G2|summary|retains|context" }
    $lines | Select-Object -First 12 | ForEach-Object { $log.Add("  $_") }
    if ($result -match "failed: total \d+, failed [1-9]") { $log.Add("RESULT: caught") } else { $log.Add("RESULT: NOT CAUGHT") }
  } finally {
    [System.IO.File]::WriteAllText($path, $original, $utf8)
  }
  $restored = [System.IO.File]::ReadAllText($path, $utf8)
  $log.Add("restored: $($restored -eq $original)")
}
$log | Set-Content -Encoding utf8 $Out
$log
