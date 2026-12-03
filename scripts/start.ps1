param([switch]$Build,[int]$Port=18080)
$ErrorActionPreference='Stop'
$erpRoot=Split-Path -Parent $PSScriptRoot
$erpJar=Join-Path $erpRoot 'backend\target\erp-1.0.0.jar'
$erpLogs=Join-Path $erpRoot 'logs'
New-Item -ItemType Directory -Path $erpLogs -Force | Out-Null
$erpJava=(Get-Command java -ErrorAction Stop).Source
$erpVersion=& $erpJava -version 2>&1 | Out-String
if ($erpVersion -notmatch 'version "17\.') { throw 'Please use Java 17 (check JAVA_HOME and PATH).' }
if ($Build -or !(Test-Path -LiteralPath $erpJar)) { & (Join-Path $PSScriptRoot 'build.ps1'); if ($LASTEXITCODE -ne 0) { throw 'Build failed.' } }
$erpListener=Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
if ($erpListener) {
  try { $erpHealth=Invoke-RestMethod "http://127.0.0.1:$Port/api/health" -TimeoutSec 3; if($erpHealth.application -eq '澄川ERP') { Write-Host "ERP already running: http://127.0.0.1:$Port"; return } } catch {}
  throw "Port $Port is already used. No process was stopped. Choose -Port <port>."
}
$erpProcess=Start-Process -FilePath $erpJava -ArgumentList @('-Dfile.encoding=UTF-8','-jar',('"'+$erpJar+'"'),('--server.port='+$Port)) -WorkingDirectory $erpRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $erpLogs 'backend.log') -RedirectStandardError (Join-Path $erpLogs 'backend-error.log')
@{pid=$erpProcess.Id;port=$Port;jar=$erpJar}|ConvertTo-Json|Set-Content -LiteralPath (Join-Path $erpLogs 'run.json') -Encoding UTF8
for($erpAttempt=0;$erpAttempt -lt 60;$erpAttempt++) {
  if($erpProcess.HasExited) { throw "ERP exited. Read $erpLogs\backend.log" }
  try { $erpHealth=Invoke-RestMethod "http://127.0.0.1:$Port/api/health" -TimeoutSec 1; if($erpHealth.status -eq 'UP') { Write-Host "ERP started: http://127.0.0.1:$Port"; Write-Host 'MySQL mode. Schema and accounts are initialized manually using sql/.'; return } } catch {}
  Start-Sleep -Seconds 1
}
throw "Startup timeout. Read $erpLogs\backend.log"
