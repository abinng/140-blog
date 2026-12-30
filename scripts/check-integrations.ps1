# Reports booleans and fixed state labels only. No cookies, OAuth state or credentials.
[CmdletBinding()]
param([switch]$Reload,[switch]$CheckGiscus,[switch]$Record)
$ErrorActionPreference = 'Stop'
$base = Split-Path -Parent $PSScriptRoot
function Read-BlogSetting([string]$Path,[string]$Key) {
    $envValue = [Environment]::GetEnvironmentVariable($Key)
    if ($null -ne $envValue) { return $envValue.Trim() }
    if (!(Test-Path -LiteralPath $Path)) { return '' }
    $value = ''
    foreach ($line in [IO.File]::ReadAllLines($Path)) {
        if ($line -match "^\s*$Key\s*=\s*(.*?)\s*$") { $value=$Matches[1].Trim('"').Trim("'") }
    }
    return $value
}
$authFile = Join-Path $base '.local/github.properties'
$uiFile = Join-Path $base 'blog-frontend/.env.local'
$oauth = @('GITHUB_CLIENT_ID','GITHUB_CLIENT_SECRET','BLOG_OWNER_GITHUB_ID')
$comments = @('VITE_GISCUS_REPO','VITE_GISCUS_REPO_ID','VITE_GISCUS_CATEGORY','VITE_GISCUS_CATEGORY_ID')
$authMissing = @($oauth | Where-Object { !(Read-BlogSetting $authFile $_) })
$uiMissing = @($comments | Where-Object { !(Read-BlogSetting $uiFile $_) })
$validOwner = (Read-BlogSetting $authFile 'BLOG_OWNER_GITHUB_ID') -match '^[1-9][0-9]*$'
if ($Reload) {
    . "$PSScriptRoot\dev-common.ps1"
    Stop-DevProcess frontend
    Stop-DevProcess java
    & "$PSScriptRoot\start-dev.ps1"
}
$sessionStatus = 'unreachable'
$redirectStatus = 'not-checked'
try {
    $enabled = (Invoke-RestMethod 'http://localhost:5173/api/v1/session' -TimeoutSec 5).data.loginEnabled
    if ($enabled -eq $true) { $sessionStatus = 'enabled' } elseif ($enabled -eq $false) { $sessionStatus = 'disabled' }
} catch { $sessionStatus='unreachable' }
if ($sessionStatus -eq 'enabled') {
    Add-Type -AssemblyName System.Net.Http
    $handler = [System.Net.Http.HttpClientHandler]::new()
    $handler.AllowAutoRedirect = $false
    $handler.UseProxy = $false
    $client = [System.Net.Http.HttpClient]::new($handler)
    try {
        $client.Timeout = [TimeSpan]::FromSeconds(5)
        $result = $client.GetAsync('http://localhost:8080/oauth2/authorization/github').GetAwaiter().GetResult()
        $to = $result.Headers.Location
        $redirectStatus = 'unexpected'
        if ([int]$result.StatusCode -eq 302 -and $to.Scheme -eq 'https' -and $to.Host -eq 'github.com' -and
            $to.AbsolutePath -eq '/login/oauth/authorize' -and
            [uri]::UnescapeDataString($to.Query).Contains('redirect_uri=http://localhost:8080/login/oauth2/code/github')) {
            $redirectStatus = 'local-302-ok'
        }
    } catch { $redirectStatus='unreachable' }
    finally { $client.Dispose() }
}
$app = 'not-checked'
if ($CheckGiscus -and !$uiMissing.Count) {
    $repo = Read-BlogSetting $uiFile 'VITE_GISCUS_REPO'
    if ($repo -notmatch '^[A-Za-z0-9-]+/[A-Za-z0-9_.-]+$') { throw 'Invalid public repository name' }
    $repoId = Read-BlogSetting $uiFile 'VITE_GISCUS_REPO_ID'
    $category = Read-BlogSetting $uiFile 'VITE_GISCUS_CATEGORY'
    $categoryId = Read-BlogSetting $uiFile 'VITE_GISCUS_CATEGORY_ID'
    try {
        $url = 'https://giscus.app/api/discussions/categories?repo=' + [uri]::EscapeDataString($repo)
        $response = Invoke-RestMethod -Uri $url -TimeoutSec 15
        $app = 'mismatch'
        if ($response.repositoryId -ceq $repoId -and @($response.categories | Where-Object {
            $_.id -ceq $categoryId -and $_.name -ceq $category
        }).Count -eq 1) { $app = 'category-ok' }
    } catch { $app='unavailable' }
}
$summary = "OAuth=$($oauth.Count - $authMissing.Count)/3; ownerFormat=$validOwner; login=$sessionStatus; redirect=$redirectStatus; giscus=$($comments.Count - $uiMissing.Count)/4; app=$app"
Write-Output $summary
if ($authMissing.Count) { Write-Output ('Missing Java keys: ' + ($authMissing -join ', ')) }
if ($uiMissing.Count) { Write-Output ('Missing Vite keys: ' + ($uiMissing -join ', ')) }
if ($Record) {
    $log = Join-Path $base '.local/preflight.md'
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $log) | Out-Null
    $encoding = [Text.UTF8Encoding]::new($false)
    if (!(Test-Path -LiteralPath $log)) { [IO.File]::WriteAllText($log,"# 140-blog local preflight" + [Environment]::NewLine, $encoding) }
    $entry = '- ' + [DateTimeOffset]::Now.ToString('yyyy-MM-dd HH:mm:ss zzz') + '  ' + $summary
    [IO.File]::AppendAllText($log, [Environment]::NewLine + $entry + [Environment]::NewLine, $encoding)
}
