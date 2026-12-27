$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendDir = Join-Path $ProjectRoot "backend"
$ToolsDir = Join-Path $ProjectRoot ".tools"
$LogsDir = Join-Path $ProjectRoot "logs"

New-Item -ItemType Directory -Force -Path $LogsDir | Out-Null

# Prefer portable JDK 17 & Maven bundled inside .tools/, otherwise fall back to system PATH
$JdkDir = Get-ChildItem -Path $ToolsDir -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
if ($JdkDir) {
    $env:JAVA_HOME = $JdkDir.FullName
    $env:PATH = "$($env:JAVA_HOME)\bin;$env:PATH"
}
$MvnCmd = Join-Path $ToolsDir "apache-maven-3.9.9\bin\mvn.cmd"
if (-not (Test-Path $MvnCmd)) {
    $MvnCmd = "mvn"
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  Wipro Limited EMS & Payroll - Microservices (dev/H2)    " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "JAVA_HOME : $env:JAVA_HOME"
Write-Host "MAVEN     : $MvnCmd"
Write-Host ""

$JavaExe = Join-Path $env:JAVA_HOME "bin\java.exe"
if (-not (Test-Path $JavaExe)) {
    $JavaExe = "java"
}

function Start-ServiceJar {
    param(
        [string]$Name,
        [int]$Port,
        [string]$ExtraArgs = ""
    )
    $existing = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if ($existing) {
        Write-Host "[SKIP] $Name is already running on port $Port" -ForegroundColor Yellow
        return
    }
    $jar = Get-ChildItem -Path (Join-Path $BackendDir "$Name\target") -Filter "*.jar" -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch "\.original$" -and $_.Name -notmatch "sources|javadoc" } |
        Select-Object -First 1
    if (-not $jar) {
        Write-Host "[ERROR] JAR not found for $Name. Build first: mvn -f backend\pom.xml clean package -DskipTests" -ForegroundColor Red
        return
    }
    $outLog = Join-Path $LogsDir "$Name.log"
    $errLog = Join-Path $LogsDir "$Name.err.log"
    $argList = "-Xms128m -Xmx256m -jar `"$($jar.FullName)`" $ExtraArgs"
    Start-Process -FilePath $JavaExe -ArgumentList $argList -WorkingDirectory $BackendDir -RedirectStandardOutput $outLog -RedirectStandardError $errLog -WindowStyle Hidden
    Write-Host "[START] $Name launched on port $Port (log: logs\$Name.log)" -ForegroundColor Green
}

function Wait-ForPort {
    param([string]$Name, [int]$Port, [int]$TimeoutSec = 90)
    $elapsed = 0
    Write-Host "Waiting for $Name (port $Port)..." -NoNewline
    while ($elapsed -lt $TimeoutSec) {
        if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) {
            Write-Host " UP (${elapsed}s)" -ForegroundColor Green
            return $true
        }
        Start-Sleep -Seconds 2
        $elapsed += 2
        Write-Host "." -NoNewline
    }
    Write-Host " TIMEOUT!" -ForegroundColor Red
    return $false
}

# 1. Start Eureka Server first
Start-ServiceJar -Name "eureka-server" -Port 8761
Wait-ForPort -Name "eureka-server" -Port 8761 -TimeoutSec 90 | Out-Null

# 2. Start API Gateway
Start-ServiceJar -Name "api-gateway" -Port 8080

# 3. Start Domain Microservices (dev profile = embedded H2 MySQL compatibility mode)
$devProfile = "--spring.profiles.active=dev"
Start-ServiceJar -Name "auth-service" -Port 8081 -ExtraArgs $devProfile
Start-ServiceJar -Name "employee-service" -Port 8082 -ExtraArgs $devProfile
Start-ServiceJar -Name "department-service" -Port 8083 -ExtraArgs $devProfile
Start-ServiceJar -Name "attendance-service" -Port 8084 -ExtraArgs $devProfile
Start-ServiceJar -Name "leave-service" -Port 8085 -ExtraArgs $devProfile
Start-ServiceJar -Name "payroll-service" -Port 8086 -ExtraArgs $devProfile
Start-ServiceJar -Name "notification-service" -Port 8087 -ExtraArgs $devProfile

Write-Host ""
Write-Host "Waiting for API Gateway and microservices..." -ForegroundColor Cyan
Wait-ForPort -Name "api-gateway" -Port 8080 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "auth-service" -Port 8081 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "employee-service" -Port 8082 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "department-service" -Port 8083 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "attendance-service" -Port 8084 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "leave-service" -Port 8085 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "payroll-service" -Port 8086 -TimeoutSec 90 | Out-Null
Wait-ForPort -Name "notification-service" -Port 8087 -TimeoutSec 90 | Out-Null

Write-Host ""
Write-Host "All services started! Eureka Dashboard: http://localhost:8761" -ForegroundColor Green
Write-Host "To stop all services, run: .\stop-all.ps1" -ForegroundColor Gray
