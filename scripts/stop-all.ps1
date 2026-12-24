param(
    [switch]$StopDocker
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot

foreach ($port in 5173, 8080, 5000) {
    $conns = Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
    foreach ($conn in $conns) {
        taskkill /F /T /PID $conn.OwningProcess 2>$null | Out-Null
        Write-Host ("Stopped port " + $port + " pid " + $conn.OwningProcess)
    }
}

if ($StopDocker) {
    Push-Location $root
    docker compose stop | Out-Null
    Pop-Location
    Write-Host 'Stopped MySQL and Redis containers'
}
Write-Host 'Application services stopped'
