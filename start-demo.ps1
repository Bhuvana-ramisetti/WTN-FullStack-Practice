param(
    [string]$Profile = "h2"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$wtnTools = "$env:LOCALAPPDATA\wtn-tools"
$toolPathInit = "`$env:SPRING_PROFILES_ACTIVE='$Profile'; "
if (Test-Path $wtnTools) {
    $jdk = Get-ChildItem $wtnTools -Directory -Filter "jdk-*" | Select-Object -First 1
    $mvn = Get-ChildItem $wtnTools -Directory -Filter "apache-maven-*" | Select-Object -First 1
    $node = Get-ChildItem $wtnTools -Directory -Filter "node-*" | Select-Object -First 1
    if ($jdk)  { $env:JAVA_HOME = $jdk.FullName; $toolPathInit += "`$env:JAVA_HOME='$($jdk.FullName)'; " }
    $extraPaths = @()
    if ($jdk)  { $extraPaths += "$($jdk.FullName)\bin" }
    if ($mvn)  { $extraPaths += "$($mvn.FullName)\bin" }
    if ($node) { $extraPaths += "$($node.FullName)" }
    if ($extraPaths.Count -gt 0) {
        $joined = $extraPaths -join ";"
        $env:PATH = "$joined;$env:PATH"
        $toolPathInit += "`$env:PATH='$joined;' + `$env:PATH; "
    }
}

function Wait-ForHealth($url, $name, $timeoutSec = 120) {
    Write-Host "Waiting for $name ($url)..." -ForegroundColor Yellow
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
            if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 400) {
                Write-Host "  $name is UP!" -ForegroundColor Green
                return
            }
        } catch {}
        Start-Sleep -Seconds 2
    }
    throw "$name did not respond within ${timeoutSec}s. Check its terminal window for errors."
}

function Wait-ForEurekaRegistration($timeoutSec = 60) {
    Write-Host "Waiting for services to register with Eureka..." -ForegroundColor Yellow
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        try {
            $apps = (Invoke-WebRequest -Uri "http://localhost:8761/eureka/apps" -UseBasicParsing -TimeoutSec 3).Content
            if ($apps -match "STUDENT-SERVICE" -and $apps -match "COURSE-SERVICE" -and $apps -match "MARKS-SERVICE") {
                Write-Host "  All microservices registered in Eureka!" -ForegroundColor Green
                return
            }
        } catch {}
        Start-Sleep -Seconds 2
    }
    Write-Warning "Timed out waiting for all services in Eureka; continuing..."
}

Write-Host "Starting KL University Student Management System (Profile: $Profile)..." -ForegroundColor Cyan

Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\eureka-server'; mvn spring-boot:run"
Wait-ForHealth "http://localhost:8761/actuator/health" "Eureka Server (8761)" 90

Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\student-service'; mvn spring-boot:run"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\course-service'; mvn spring-boot:run"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\marks-service'; mvn spring-boot:run"
Wait-ForHealth "http://localhost:8081/actuator/health" "Student Service (8081)" 150
Wait-ForHealth "http://localhost:8082/actuator/health" "Course Service (8082)" 150
Wait-ForHealth "http://localhost:8083/actuator/health" "Marks Service (8083)" 150

Wait-ForEurekaRegistration 60

Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\api-gateway'; mvn spring-boot:run"
Wait-ForHealth "http://localhost:8080/actuator/health" "API Gateway (8080)" 90
Start-Sleep -Seconds 3

Start-Process powershell -ArgumentList "-NoExit", "-Command", "${toolPathInit}Set-Location '$root\frontend'; npm run dev"
Wait-ForHealth "http://localhost:3000" "React Frontend (3000)" 60

Write-Host "All services are running! Open http://localhost:3000" -ForegroundColor Green
