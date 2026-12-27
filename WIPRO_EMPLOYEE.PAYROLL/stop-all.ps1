$ports = 5173, 8080, 8081, 8082, 8083, 8084, 8085, 8086, 8087, 8761
foreach ($port in $ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($c in $conns) {
        try {
            $proc = Get-Process -Id $c.OwningProcess -ErrorAction SilentlyContinue
            if ($proc) {
                Stop-Process -Id $proc.Id -Force
                Write-Host "Stopped $($proc.ProcessName) (PID $($proc.Id)) on port $port" -ForegroundColor Yellow
            }
        } catch {}
    }
}
Write-Host "Done stopping EMS & Payroll services." -ForegroundColor Green
