$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

# 1. Start all Spring Boot microservices (dev/H2 profile)
& (Join-Path $ProjectRoot "start-backend-dev.ps1")

# 2. Start React Vite frontend in a dedicated window if port 5173 is free
if (-not (Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue)) {
    $FrontendDir = Join-Path $ProjectRoot "frontend"
    Start-Process -FilePath "powershell.exe" -ArgumentList "-NoExit", "-Command", "Set-Location '$FrontendDir'; npm.cmd run dev" -WindowStyle Normal
    Write-Host ""
    Write-Host "[START] React Frontend starting on http://localhost:5173" -ForegroundColor Green
} else {
    Write-Host "[SKIP] React Frontend is already running on http://localhost:5173" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Open your browser at: http://localhost:5173" -ForegroundColor Cyan
Write-Host "Eureka Dashboard    : http://localhost:8761" -ForegroundColor Cyan
Write-Host "API Gateway         : http://localhost:8080" -ForegroundColor Cyan
