# ============================================================
# HAMS — one-shot dev launcher (Windows / PowerShell)
# Builds hams-common into your local Maven repo, then boots
# every service in its own window, in the correct order.
# ============================================================
#
# Usage:
#   1. Open PowerShell in this folder (backend\)
#   2. If scripts are blocked the first time:
#        Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
#   3. .\run-all.ps1
#
# Each service opens a new window so you can watch its log.
# Ctrl+C in a window stops just that service.
# ============================================================

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

function Step($msg) { Write-Host ""; Write-Host "==> $msg" -ForegroundColor Cyan }

# ---------- 1. Build the whole reactor once ----------
Step "Building all modules (mvn -DskipTests install)"
mvn -DskipTests install
if ($LASTEXITCODE -ne 0) { throw "Maven build failed. Fix compile errors above first." }

# ---------- 2. Launch each service in its own window ----------
function Start-Service([string]$module, [string]$title) {
  $cmd = "title $title; cd `"$root\$module`"; mvn spring-boot:run"
  Start-Process powershell -ArgumentList "-NoExit", "-Command", $cmd
}

Step "Starting hams-discovery (Eureka, port 8761)"
Start-Service "hams-discovery" "HAMS · Discovery 8761"
Start-Sleep -Seconds 18      # wait for Eureka to be ready

Step "Starting hams-auth (port 8081)"
Start-Service "hams-auth" "HAMS · Auth 8081"
Start-Sleep -Seconds 8

Step "Starting profile-management-service (port 9093)"
Start-Service "profile-management-service" "HAMS · Profiles 9093"
Start-Sleep -Seconds 6

Step "Starting doctor-schedule-service (port 9092)"
Start-Service "doctor-schedule-service" "HAMS · Slots 9092"
Start-Sleep -Seconds 4

Step "Starting hams-medical (port 8082)"
Start-Service "hams-medical" "HAMS · Medical 8082"
Start-Sleep -Seconds 4

Step "Starting appointment-scheduling-service (port 9091)"
Start-Service "appointment-scheduling-service" "HAMS · Appointments 9091"
Start-Sleep -Seconds 4

Step "Starting notification-service (port 8085)"
Start-Service "notification-service" "HAMS · Notifications 8085"
Start-Sleep -Seconds 4

Step "Starting hams-gateway LAST (port 8083)"
Start-Service "hams-gateway" "HAMS · Gateway 8083"

Write-Host ""
Write-Host "All services launched. Eureka dashboard: http://localhost:8761" -ForegroundColor Green
Write-Host "Frontend: cd ..\frontend && npm start  →  http://localhost:4200" -ForegroundColor Green
