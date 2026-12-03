$ErrorActionPreference='Stop'
$erpRoot=Split-Path -Parent $PSScriptRoot
Push-Location (Join-Path $erpRoot 'backend')
try { & mvn.cmd -s (Join-Path $erpRoot '.mvn\settings.xml') --batch-mode test; if($LASTEXITCODE -ne 0){throw 'Backend tests failed.'} } finally {Pop-Location}
Push-Location (Join-Path $erpRoot 'frontend')
try { & npm.cmd run build; if($LASTEXITCODE -ne 0){throw 'Frontend checks failed.'}; & npm.cmd run test:e2e; if($LASTEXITCODE -ne 0){throw 'Browser tests failed; check the isolated test backend and MySQL.'} } finally {Pop-Location}
