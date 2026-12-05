# Spike E-P58 (docs/ARCHITECTURE.md 23.2, Q-P56): the path library compiled alone, without the core, on Scala 3.9.0 and
# 3.10.1; the application against the core's sources and the library's jar; an application without the core; a marker
# outside a path must not compile.
# Run from the repository root (PowerShell):
#   spikes/path-artifact/run.ps1
$ErrorActionPreference = 'Continue'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = (Resolve-Path (Join-Path $here '../..')).Path
$core = Join-Path $root 'core/src/main/scala'
$work = Join-Path $here 'target'
New-Item -ItemType Directory -Force $work | Out-Null
$esc = [char]27
function Plain($line) { ("$line" -replace "$esc\[[0-9;]*m", '').Replace($root, '').Replace('\', '/') }
# The core's own warnings under 3.10.1 (catching Throwable) are not this spike's subject.
$noise = '^Compiling|^Compiled|^Wrote|^\s*$|E235|Catching Throwable|case \w+: Throwable|longer explanation|^\s*\||^\d+ \||^\[warn\]|warning'
foreach ($v in '3.9.0', '3.10.1') {
  "== Scala ${v}: the library alone (no core on its class path)"
  scala-cli --power package -S $v --server=false "$here/lib" --library -o "$work/lib-$v.jar" -f 2>&1 |
    ForEach-Object { Plain $_ } | Where-Object { $_ -match 'rror|arn' }
  "   exit $LASTEXITCODE"
  "== Scala ${v}: the application against the core and the library's jar"
  scala-cli run -S $v --server=false $core "$here/user" --jar "$work/lib-$v.jar" 2>&1 |
    ForEach-Object { Plain $_ } | Where-Object { $_ -notmatch $noise }
  "   exit $LASTEXITCODE"
  "== Scala ${v}: an application without the core on its class path"
  scala-cli run -S $v --server=false "$here/plain" --jar "$work/lib-$v.jar" 2>&1 |
    ForEach-Object { Plain $_ } | Where-Object { $_ -notmatch $noise }
  "   exit $LASTEXITCODE"
  "== Scala ${v}: a marker outside a path (must fail)"
  scala-cli compile -S $v --server=false $core "$here/outside" --jar "$work/lib-$v.jar" 2>&1 |
    ForEach-Object { Plain $_ } | Where-Object { $_ -cmatch 'Error|may only' }
  "   exit $LASTEXITCODE"
}
