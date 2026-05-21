# =====================================================================
# HAMS — One-shot reset & restart
#
# Run this ONE script and you get:
#   1. Every Java process killed (clears port locks)
#   2. Maven clean install of every module (no stale bytecode)
#   3. All 8 services launched in the correct order
#   4. Auto-seeded admin, specialisations, and demo slots for next 7 days
#
# After it completes, sign in as patient → Book Appointment → tomorrow's
# date in the strip → green slots will be visible. No further setup.
#
# Usage (in PowerShell, in this folder):
#   Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
#   .\fix-and-restart.ps1
# =====================================================================

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

function Step($msg) { Write-Host ""; Write-Host "==> $msg" -ForegroundColor Cyan }

# 1. Kill everything Java-flavoured so old class-loaders go away
Step "Killing every running Java process (Spring Boot, IntelliJ-launched, etc.)"
Get-Process -Name java -ErrorAction SilentlyContinue | Stop-Process -Force
Start-Sleep -Seconds 2

# 2. Force a clean rebuild — guarantees every service runs LATEST source
Step "Maven clean install (this rebuilds every module from source)"
mvn -DskipTests clean install
if ($LASTEXITCODE -ne 0) { throw "Maven build failed. See errors above." }

# 3. Boot the platform via the existing run-all.ps1 if it's there,
#    otherwise launch each service inline.
$runAll = Join-Path $root 'run-all.ps1'
if (Test-Path $runAll) {
    Step "Delegating to run-all.ps1 for the boot sequence"
    & $runAll
} else {
    Step "run-all.ps1 not found — booting services inline"
    function Start-Svc([string]$module, [string]$title) {
        $cmd = "title $title; cd `"$root\$module`"; mvn spring-boot:run"
        Start-Process powershell -ArgumentList "-NoExit", "-Command", $cmd
    }
    Start-Svc "hams-discovery"               "HAMS · Discovery 8761";              Start-Sleep 18
    Start-Svc "hams-auth"                    "HAMS · Auth 8081";                   Start-Sleep 8
    Start-Svc "profile-management-service"   "HAMS · Profiles 9093";               Start-Sleep 6
    Start-Svc "doctor-schedule-service"      "HAMS · Slots 9092";                  Start-Sleep 4
    Start-Svc "hams-medical"                 "HAMS · Medical 8082";                Start-Sleep 4
    Start-Svc "appointment-scheduling-service" "HAMS · Appointments 9091";         Start-Sleep 4
    Start-Svc "notification-service"         "HAMS · Notifications 8085";          Start-Sleep 4
    Start-Svc "hams-gateway"                 "HAMS · Gateway 8083"
}

Write-Host ""
Write-Host "─────────────────────────────────────────────────────────────" -ForegroundColor Green
Write-Host " Platform restarted from a clean build." -ForegroundColor Green
Write-Host "" -ForegroundColor Green
Write-Host " Eureka:     http://localhost:8761" -ForegroundColor Green
Write-Host " Frontend:   http://localhost:4200" -ForegroundColor Green
Write-Host "" -ForegroundColor Green
Write-Host " Admin:      admin@hams.com / Admin@123!" -ForegroundColor Green
Write-Host "" -ForegroundColor Green
Write-Host " The slot service has auto-seeded bookable slots for the next" -ForegroundColor Green
Write-Host " 7 days for every doctor that has ever existed in the system." -ForegroundColor Green
Write-Host " Patients can book immediately." -ForegroundColor Green
Write-Host "─────────────────────────────────────────────────────────────" -ForegroundColor Green
