# Spike E-P51: typed property paths from selector lambdas whose parameter is the entity type (docs/ARCHITECTURE.md,
# section 23). The library (the real Property core and spikes/property-paths/lib) is compiled on its own, as a user's
# build sees it; the application (user/) against its jar; each mistake of neg/ against the same jar, alone with the
# model. On Scala 3.9.0 and 3.10.1 on the JVM; on 3.9.0 for Scala.js (Node.js) and Scala Native, compiled together.
# Run from the repository root (PowerShell; scala-cli on the path; LLVM for Scala Native):
#   spikes/property-paths/run.ps1
$ErrorActionPreference = 'Continue'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = (Resolve-Path (Join-Path $here '../..')).Path
$core = Join-Path $root 'core/src/main/scala'
$work = Join-Path $here 'target'
New-Item -ItemType Directory -Force $work | Out-Null
$env:LLVM_BIN = 'C:/Program Files/LLVM/bin'
$esc   = [char]27
$ansi  = "$esc\[[0-9;]*m"
$noise = 'project root directory|^Wrote |^Compiling|^Compiled|^\s*$'

function Plain($line) { ("$line" -replace $ansi, '').Replace($root, '').Replace('\', '/') }

function Show-Errors($lines) {
  # Each compiler error: its header (kind, file, line) and its message, without the source excerpt.
  $result = @(); $inError = $false
  foreach ($l in ($lines | ForEach-Object { Plain $_ })) {
    if ($l -match '^-- .*Error: ') { $inError = $true; $result += "   $l"; continue }
    if ($l -match '^-- ') { $inError = $false; continue }
    if ($inError -and $l -match '^\s*\|\s*(\S.*)$') {
      $text = $Matches[1].Trim()
      if ($text -match 'Inline stack trace') { $inError = $false; continue }
      if ($text -notmatch '^[\^\- ]+$' -and $text -notmatch 'longer explanation') { $result += "      $text" }
    }
  }
  $result | Select-Object -First 8
}

foreach ($v in '3.9.0', '3.10.1') {
  "== Scala $v, JVM: the library compiled on its own (errors only: the core's deliberate catches warn on 3.10, E-P49)"
  scala-cli --power package -S $v --server=false $core "$here/lib" --library -o "$work/lib-$v.jar" -f 2>&1 |
    ForEach-Object { Plain $_ } | Where-Object { $_ -cmatch 'Error' }
  "== Scala $v, JVM: the application against the library's jar; what each outer macro found of its parameters"
  $env:PATHS_TRACE = '1'
  scala-cli compile -S $v --server=false "$here/user" --jar "$work/lib-$v.jar" 2>&1 | ForEach-Object { Plain $_ } |
    Where-Object { $_ -match 'E-P51 trace|Error|Warning' } | ForEach-Object { $_.Trim() -replace '^\|\s*', '' }
  Remove-Item Env:PATHS_TRACE
  "== Scala $v, JVM: run"
  scala-cli run -S $v --server=false "$here/user" --jar "$work/lib-$v.jar" 2>&1 | ForEach-Object { Plain $_ } |
    Where-Object { $_ -notmatch $noise }
  "== Scala $v, JVM: the mistakes of neg/, each compiled alone with the model against the library's jar"
  foreach ($f in Get-ChildItem "$here/neg" -Filter 'N*.scala' | Sort-Object { [int]($_.BaseName.Substring(1)) }) {
    $what = (Get-Content $f.FullName -TotalCount 1) -replace '^// Spike E-P51, a mistake the compiler must reject: ', ''
    $code = (Get-Content $f.FullName | Select-Object -Skip 7) -join ' / '
    $out  = scala-cli compile -S $v --server=false "$here/user/Model.scala" $f.FullName --jar "$work/lib-$v.jar" 2>&1
    $exit = $LASTEXITCODE
    "-- $($f.BaseName), ${what}: " + $(if ($exit -ne 0) { 'rejected' } else { 'ACCEPTED' })
    "   code: $($code.Trim())"
    Show-Errors $out
  }
}

"== Scala 3.9.0, Scala.js on Node.js: core, library and application compiled together"
scala-cli run --js -S 3.9.0 --server=false $core "$here/lib" "$here/user" 2>&1 | ForEach-Object { Plain $_ } |
  Where-Object { $_ -notmatch $noise }
"== Scala 3.9.0, Scala Native: core, library and application compiled together"
scala-cli run --native -S 3.9.0 --server=false $core "$here/lib" "$here/user" 2>&1 | ForEach-Object { Plain $_ } |
  Where-Object { $_ -notmatch "$noise|^\[info\]|Linking|Optimizing|Generating|Checking|Discovered|Lowering|Building|Total|Compiling to native|^\[warn\]" }

Remove-Item -Recurse -Force "$here/lib/.scala-build", "$here/user/.scala-build", "$here/neg/.scala-build", "$core/.scala-build",
  "$here/lib/.bsp", "$here/user/.bsp", "$core/.bsp" -ErrorAction SilentlyContinue
