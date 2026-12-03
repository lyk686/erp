$ErrorActionPreference='Stop'
$erpRoot=Split-Path -Parent $PSScriptRoot
Push-Location (Join-Path $erpRoot 'frontend')
try {
  if (!(Test-Path -LiteralPath 'node_modules')) { & npm.cmd ci --no-audit --no-fund; if($LASTEXITCODE -ne 0){throw 'npm ci failed; check your npm registry/network.'} }
  & npm.cmd run build
  if($LASTEXITCODE -ne 0){throw 'Frontend build failed.'}
} finally {Pop-Location}
Push-Location (Join-Path $erpRoot 'backend')
try { & mvn.cmd -s (Join-Path $erpRoot '.mvn\settings.xml') --batch-mode package; if($LASTEXITCODE -ne 0){throw 'Backend build or tests failed.'} } finally {Pop-Location}
Write-Host 'Built backend\target\erp-1.0.0.jar (includes the web application).'
