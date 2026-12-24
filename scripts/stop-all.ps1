param(
    [switch]$StopDocker
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot

foreach ($port in 5173, 8080, 5000) {
    $conns = Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
    foreach ($conn in $conns) {
        taskkill /F /T /PID $conn.OwningProcess 2>$null | Out-Null
        Write-Host "已停止端口 $port 对应进程 $($conn.OwningProcess)"
    }
}

if ($StopDocker) {
    Push-Location $root
    docker compose stop | Out-Null
    Pop-Location
    Write-Host '已停止 MySQL 与 Redis 容器'
}
Write-Host '应用服务已停止'
