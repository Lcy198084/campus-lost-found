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
    Write-Host ("Started: " + $title)
}

Write-Host '== Little Dragon Lost and Found - Start All =='

# 1. MySQL and Redis
if (-not (Test-Port 3307)) {
    Write-Host 'Starting MySQL and Redis containers...'
    Push-Location $root
    docker compose up -d | Out-Null
    Pop-Location
    $deadline = (Get-Date).AddSeconds(60)
    while (-not (Test-Port 3307) -and (Get-Date) -lt $deadline) { Start-Sleep -Seconds 2 }
}
Write-Host 'Database and cache ready'

# 2. Backend
if (-not (Test-Port 8080)) {
    Start-Background 'backend 8080' "Set-Location '$root\backend'; mvn spring-boot:run"
} else {
    Write-Host 'Backend 8080 already running'
}

# 3. AI service
if (-not (Test-Port 5000)) {
    Start-Background 'ai-service 5000' "Set-Location '$root\ai-service'; uv run flask --app app run --port 5000"
} else {
    Write-Host 'AI service 5000 already running'
}

# 4. Frontend
if (-not (Test-Port 5173)) {
    Start-Background 'frontend 5173' "Set-Location '$root\frontend'; npm run dev"
} else {
    Write-Host 'Frontend 5173 already running'
}

# 5. Wait for all services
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
    Write-Host ("Services not ready: backend=" + $backendReady + " ai=" + $aiReady + " frontend=" + $frontendReady)
    exit 1
}
Write-Host 'All services ready'

if (-not $NoBrowser) {
    $edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
    if (Test-Path $edge) {
        Start-Process $edge -ArgumentList '--app=http://localhost:5173'
    } else {
        Start-Process 'http://localhost:5173'
    }
}
Write-Host 'Open http://localhost:5173'
