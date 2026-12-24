param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

function Test-Port([int]$port) {
    return [bool](Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
}

function Start-Background([string]$title, [string]$command) {
    Start-Process powershell -WindowStyle Minimized -ArgumentList '-NoExit', '-Command', $command | Out-Null
    Write-Host "已启动 $title"
}

Write-Host '== 小火龙招领处 一键启动 =='

# 1. 数据库与缓存
$mysqlRunning = Test-Port 3307
if (-not $mysqlRunning) {
    Write-Host '启动 MySQL 与 Redis 容器...'
    Push-Location $root
    docker compose up -d | Out-Null
    Pop-Location
    $deadline = (Get-Date).AddSeconds(60)
    while (-not (Test-Port 3307) -and (Get-Date) -lt $deadline) { Start-Sleep -Seconds 2 }
}
Write-Host '数据库与缓存已就绪'

# 2. 后端
if (-not (Test-Port 8080)) {
    Start-Background '业务后端 8080' "Set-Location '$root\backend'; mvn spring-boot:run"
} else {
    Write-Host '业务后端 8080 已在运行'
}

# 3. AI 服务
if (-not (Test-Port 5000)) {
    Start-Background 'AI 推理服务 5000' "Set-Location '$root\ai-service'; uv run flask --app app run --port 5000"
} else {
    Write-Host 'AI 推理服务 5000 已在运行'
}

# 4. 前端
if (-not (Test-Port 5173)) {
    Start-Background '前端 5173' "Set-Location '$root\frontend'; npm run dev"
} else {
    Write-Host '前端 5173 已在运行'
}

# 5. 等待服务就绪
$deadline = (Get-Date).AddSeconds(150)
$backendReady = $false
$aiReady = $false
$frontendReady = $false
while ((Get-Date) -lt $deadline) {
    if (-not $backendReady) {
        try { Invoke-RestMethod 'http://127.0.0.1:8080/api/lost-items?size=1' -TimeoutSec 2 | Out-Null; $backendReady = $true } catch {}
    }
    if (-not $aiReady) {
        try {
            $h = Invoke-RestMethod 'http://127.0.0.1:5000/health' -TimeoutSec 2
            if ($h.code -eq 0) { $aiReady = $true }
        } catch {}
    }
    if (-not $frontendReady) {
        try {
            $resp = Invoke-WebRequest 'http://127.0.0.1:5173/' -UseBasicParsing -TimeoutSec 2
            if ($resp.StatusCode -eq 200) { $frontendReady = $true }
        } catch {}
    }
    if ($backendReady -and $aiReady -and $frontendReady) { break }
    Start-Sleep -Seconds 2
}

if (-not ($backendReady -and $aiReady -and $frontendReady)) {
    Write-Host "服务未全部就绪：后端=$backendReady AI=$aiReady 前端=$frontendReady"
    exit 1
}
Write-Host '业务后端、AI 服务、前端均已就绪'

if (-not $NoBrowser) {
    $edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
    if (Test-Path $edge) {
        Start-Process $edge -ArgumentList '--app=http://localhost:5173'
    } else {
        Start-Process 'http://localhost:5173'
    }
}
Write-Host '打开 http://localhost:5173'
