$ErrorActionPreference='Stop'
$erpRoot=Split-Path -Parent $PSScriptRoot
$erpState=Join-Path $erpRoot 'logs\run.json'
if (!(Test-Path -LiteralPath $erpState)) { Write-Host 'No ERP process record.';return }
$erpRun=Get-Content -LiteralPath $erpState -Raw|ConvertFrom-Json
$erpProcess=Get-CimInstance Win32_Process -Filter "ProcessId=$($erpRun.pid)" -ErrorAction SilentlyContinue
if (!$erpProcess) {Write-Host 'ERP is already stopped.';return}
$erpExpected=[System.IO.Path]::GetFullPath((Join-Path $erpRoot 'backend\target\erp-1.0.0.jar'))
if ($erpRun.jar -ne $erpExpected -or $erpProcess.CommandLine -notlike "*$erpExpected*") { throw 'Process identity changed; refusing to stop an unrelated process.' }
Stop-Process -Id $erpRun.pid -ErrorAction Stop
Write-Host 'ERP stopped. Database files were preserved.'
