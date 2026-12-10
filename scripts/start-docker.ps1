$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$backendDir = Join-Path $projectRoot 'backend'
$frontendDir = Join-Path $projectRoot 'frontend'
$cmdExe = Join-Path ([Environment]::GetFolderPath('System')) 'cmd.exe'

function Fail([string]$message) {
  Write-Host "[失败] $message" -ForegroundColor Red
  exit 1
}
function PortIsListening([int]$port) {
  return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}
function UrlReady([string]$url) {
  try {
    $response = Invoke-WebRequest -Uri $url -TimeoutSec 3 -UseBasicParsing
    return $response.StatusCode -eq 200
  } catch { return $false }
}
function WaitForUrl([string]$url,[int]$seconds,[System.Diagnostics.Process]$process,[string]$name) {
  for ($elapsed = 0; $elapsed -lt $seconds; $elapsed += 2) {
    if (UrlReady $url) { return $true }
    if ($process.HasExited) { Fail "$name 已停止，请查看新打开的 $name 窗口中的报错。" }
    Start-Sleep -Seconds 2
  }
  Fail "$name 在 $seconds 秒内没有就绪，请查看新打开的 $name 窗口。"
}

Write-Host '拾光校园 一键启动' -ForegroundColor Cyan
Write-Host "项目目录: $projectRoot"
foreach ($toolName in @('docker','java','npm')) {
  if (-not (Get-Command $toolName -ErrorAction SilentlyContinue)) { Fail "找不到 $toolName，请先安装并重新打开终端。" }
}
if (-not (Test-Path -LiteralPath (Join-Path $backendDir 'mvnw.cmd'))) { Fail '找不到 backend\mvnw.cmd。' }
try { docker info --format '{{.ServerVersion}}' 2>$null | Out-Null }
catch { Fail 'Docker Desktop 未启动。请先打开 Docker Desktop，等待左下角显示 Engine running，再双击一键启动.cmd。' }
if ($LASTEXITCODE -ne 0) { Fail 'Docker Desktop 未启动。请等待 Engine running 后重试。' }

Write-Host '[1/3] 启动 MySQL...' -ForegroundColor Cyan
& docker compose -f (Join-Path $projectRoot 'docker-compose.yml') up -d --wait mysql
if ($LASTEXITCODE -ne 0) { Fail 'MySQL 启动失败。请在项目根目录运行 docker compose ps 查看状态。' }

Write-Host '[2/3] 检查后端...' -ForegroundColor Cyan
$backendUrl = 'http://127.0.0.1:8081/api/activities'
if (PortIsListening 8081) {
  if (-not (UrlReady $backendUrl)) { Fail '8081 已被其他程序占用。请先关闭该程序，然后重试。' }
  Write-Host '检测到后端已在 8081 运行，继续使用。'
} else {
  $backend = Start-Process -FilePath $cmdExe -ArgumentList @('/c', 'scripts\backend.cmd') -WorkingDirectory $projectRoot -PassThru
  WaitForUrl $backendUrl 120 $backend '后端' | Out-Null
}

Write-Host '[3/3] 检查前端...' -ForegroundColor Cyan
$frontendUrl = 'http://127.0.0.1:5173/'
if (PortIsListening 5173) {
  if (-not (UrlReady $frontendUrl)) { Fail '5173 已被其他程序占用。请先关闭该程序，然后重试。' }
  Write-Host '检测到前端已在 5173 运行，继续使用。'
} else {
  $frontend = Start-Process -FilePath $cmdExe -ArgumentList @('/c', 'scripts\frontend.cmd') -WorkingDirectory $projectRoot -PassThru
  WaitForUrl $frontendUrl 90 $frontend '前端' | Out-Null
}

$wifi = Get-NetIPConfiguration | Where-Object { $_.IPv4Address -and $_.NetAdapter.Status -eq 'Up' -and $_.IPv4DefaultGateway } | Select-Object -First 1
$localIp = if ($wifi) { $wifi.IPv4Address.IPAddress | Select-Object -First 1 } else { $null }
Write-Host ''
Write-Host '启动成功！请保持后端和前端窗口运行。' -ForegroundColor Green
Write-Host '本机访问: http://localhost:5173/'
if ($localIp) { Write-Host "同一局域网访问: http://${localIp}:5173/" }
Write-Host '默认账号: demo / 123456'
Write-Host '如果别人访问超时，请检查 Windows 防火墙是否允许专用网络入站 TCP 5173，以及路由器是否开启设备隔离。'
Start-Process 'http://localhost:5173/'
Write-Host '按 Enter 关闭此提示窗口（不会关闭已经启动的服务）。'
[void][Console]::ReadLine()
