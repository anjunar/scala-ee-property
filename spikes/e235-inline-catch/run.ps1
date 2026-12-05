# Phase 5, E-P49: E235 ("Catching Throwable can lead to unexpected behavior", Scala 3.10) at the callers of an inline
# method whose body catches every throwable, as Property.batch does. The library is compiled on its own, as a user's
# build sees the core; then the caller against it, on 3.10.1 and on 3.9.0; then the bytecode of the typed and the
# untyped catch is compared. Run from the repository root (PowerShell, scala-cli and javap on the path):
#   spikes/e235-inline-catch/run.ps1
$ErrorActionPreference = 'Continue'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$work = Join-Path $here 'target'
New-Item -ItemType Directory -Force $work | Out-Null
foreach ($v in '3.10.1', '3.9.0') {
  "== Scala $v, the library on its own"
  scala-cli --power package -S $v --server=false "$here/lib" --library -o "$work/lib-$v.jar" -f 2>&1 |
    Select-String -Pattern 'Warning|^\s*\d+ \|.*(catch|nowarn)|Invalid|Unknown|Catching' | ForEach-Object { $_.Line }
  "== Scala $v, the caller against the library's jar"
  scala-cli compile -S $v --server=false "$here/user" --jar "$work/lib-$v.jar" 2>&1 |
    Select-String -Pattern 'Warning|^\s*\d+ \|.*lib\.B|Invalid|Unknown|Catching' | ForEach-Object { $_.Line }
}
"== bytecode of User.a (typed catch, v1) and User.b (untyped catch, v2), Scala 3.10.1"
scala-cli --power package -S 3.10.1 --server=false "$here/user" --jar "$work/lib-3.10.1.jar" --library -o "$work/user.jar" -f *> $null
$code = (javap -c -p -cp "$work/user.jar;$work/lib-3.10.1.jar" 'user.User$') -join "`n"
foreach ($m in ($code -split 'public int ')) {
  if ($m -match '^(a|b)\(\)') { "-- $($m.Substring(0, 3))"; ($m -split "`n") | Where-Object { $_ -match '^\s+\d+: |Exception table|Class java' } }
}
Remove-Item -Recurse -Force "$here/lib/.scala-build", "$here/user/.scala-build", "$here/lib/.bsp", "$here/user/.bsp" -ErrorAction SilentlyContinue
