$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$backendDir = Join-Path $projectRoot 'backend'
$frontendDir = Join-Path $projectRoot 'frontend'
$cmdExe = Join-Path ([Environment]::GetFolderPath('System')) 'cmd.exe'
$backendPort = if ($env:CAMPUS_BACKEND_PORT) { [int]$env:CAMPUS_BACKEND_PORT } else { 8082 }
$frontendPort = if ($env:CAMPUS_FRONTEND_PORT) { [int]$env:CAMPUS_FRONTEND_PORT } else { 5174 }

# 可选的本机私密配置；文件已在 .gitignore 中排除，不打印、不提交任何值。
$localEnvPath = Join-Path $projectRoot '.env.local'
if (Test-Path -LiteralPath $localEnvPath) {
  foreach ($line in Get-Content -LiteralPath $localEnvPath -Encoding UTF8) {
    $entry = $line.Trim()
    if (-not $entry -or $entry.StartsWith('#')) { continue }
    $separator = $entry.IndexOf('=')
    if ($separator -lt 1) { continue }
    $name = $entry.Substring(0, $separator).Trim()
    $value = $entry.Substring($separator + 1).Trim()
    if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) {
      $value = $value.Substring(1, $value.Length - 2)
    }
    if (-not [Environment]::GetEnvironmentVariable($name, 'Process')) {
      [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
  }
}

$env:SERVER_PORT = [string]$backendPort
$env:BACKEND_PORT = [string]$backendPort
$env:FRONTEND_PORT = [string]$frontendPort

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
foreach ($toolName in @('java','npm')) {
  if (-not (Get-Command $toolName -ErrorAction SilentlyContinue)) { Fail "找不到 $toolName，请先安装并重新打开终端。" }
}
if (-not (Test-Path -LiteralPath (Join-Path $backendDir 'mvnw.cmd'))) { Fail '找不到 backend\mvnw.cmd。' }
Write-Host '[1/3] 使用本机文件数据库，无需 Docker。' -ForegroundColor Cyan

Write-Host '[2/3] 检查后端...' -ForegroundColor Cyan
$backendUrl = "http://127.0.0.1:${backendPort}/api/activities"
if (PortIsListening $backendPort) {
  if (-not (UrlReady $backendUrl)) { Fail "$backendPort 已被其他程序占用，请关闭该程序后重试。" }
  Write-Host "后端已在 $backendPort 运行，继续使用。"
} else {
  $backend = Start-Process -FilePath $cmdExe -ArgumentList @('/c', 'scripts\backend-standalone.cmd') -WorkingDirectory $projectRoot -PassThru
  WaitForUrl $backendUrl 300 $backend '后端' | Out-Null
}

Write-Host '[3/3] 检查前端...' -ForegroundColor Cyan
$frontendUrl = "http://127.0.0.1:${frontendPort}/"
if (PortIsListening $frontendPort) {
  if (-not (UrlReady $frontendUrl)) { Fail "$frontendPort 已被其他程序占用，请关闭该程序后重试。" }
  Write-Host "前端已在 $frontendPort 运行，继续使用。"
} else {
  $frontend = Start-Process -FilePath $cmdExe -ArgumentList @('/c', 'scripts\frontend.cmd') -WorkingDirectory $projectRoot -PassThru
  WaitForUrl $frontendUrl 180 $frontend '前端' | Out-Null
}

$wifi = Get-NetIPConfiguration | Where-Object { $_.IPv4Address -and $_.NetAdapter.Status -eq 'Up' -and $_.IPv4DefaultGateway } | Select-Object -First 1
$localIp = if ($wifi) { $wifi.IPv4Address.IPAddress | Select-Object -First 1 } else { $null }
Write-Host ''
Write-Host '启动成功！请保持后端和前端窗口运行。' -ForegroundColor Green
Write-Host "本机访问: http://localhost:${frontendPort}/"
if ($localIp) { Write-Host "同一局域网访问: http://${localIp}:${frontendPort}/" }
Write-Host '默认账号: demo / 123456'
Write-Host "如果别人访问超时，请检查 Windows 防火墙是否允许专用网络入站 TCP $frontendPort，以及路由器是否开启设备隔离。"
Start-Process "http://localhost:${frontendPort}/"
Write-Host '按 Enter 关闭此提示窗口（不会关闭已经启动的服务）。'
[void][Console]::ReadLine()
