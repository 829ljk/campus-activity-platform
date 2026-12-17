# 图片链接可用性检测
# 用法：
#   .\check-image-url.ps1 "https://example.com/a.jpg"
#   .\check-image-url.ps1 "链接1" "链接2" "链接3"
#
# 判定标准：服务器返回的 Content-Type 以 image/ 开头，才说明这是一张图片文件。
# 额外模拟“从别的网站引用”（带 Referer），用来发现百度这类防盗链图床。

param(
    [Parameter(Mandatory = $true, ValueFromRemainingArguments = $true)]
    [string[]]$Urls
)

$ErrorActionPreference = 'Continue'

function Test-ImageUrl {
    param([string]$Url)

    Write-Host ""
    Write-Host "链接: $Url" -ForegroundColor Cyan

    $headers = @{
        'User-Agent' = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36'
        'Referer'    = 'http://example.com/'   # 模拟被别的网站引用，触发防盗链
    }

    try {
        $resp = Invoke-WebRequest -Uri $Url -Headers $headers -TimeoutSec 20 `
                    -UseBasicParsing -MaximumRedirection 5
    } catch {
        Write-Host "  ✗ 请求失败: $($_.Exception.Message)" -ForegroundColor Red
        Write-Host "    → 链接打不开，不要用" -ForegroundColor DarkGray
        return
    }

    $code = $resp.StatusCode
    $type = $resp.Headers['Content-Type']
    if ($type -is [array]) { $type = $type[0] }
    $size = $resp.RawContentLength

    Write-Host "  状态码      : $code"
    Write-Host "  Content-Type: $type"
    if ($size -gt 0) {
        Write-Host ("  大小        : {0:N1} KB" -f ($size / 1KB))
    }

    if ($code -eq 403) {
        Write-Host "  ✗ 403 禁止访问 —— 典型防盗链，别的网站引用会被拒" -ForegroundColor Red
        return
    }

    if ($type -notmatch '^image/') {
        Write-Host "  ✗ 不是图片，这是 $type" -ForegroundColor Red
        if ($type -match 'text/html') {
            Write-Host "    → 你复制的是网页地址，不是图片地址。打开后看到的是网页而不是整屏图片" -ForegroundColor DarkGray
        }
        return
    }

    if ($size -lt 1024) {
        Write-Host "  ⚠ 是图片但体积异常小，可能是占位图或报错图" -ForegroundColor Yellow
        return
    }

    Write-Host "  ✓ 可用：这是一张真实的图片直链" -ForegroundColor Green
}

foreach ($u in $Urls) { Test-ImageUrl -Url $u }

Write-Host ""
Write-Host "提示：判断标准只有一条 —— 在浏览器地址栏直接打开，如果是一张图铺满页面就行；" -ForegroundColor DarkGray
Write-Host "      如果看到的是网页（有文字、按钮、搜索框），那不是图片地址。" -ForegroundColor DarkGray