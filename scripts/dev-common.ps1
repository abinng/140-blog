$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$DevRoot = if ($env:BLOG_DEV_ROOT) { $env:BLOG_DEV_ROOT } else { 'D:\09_SW\_Dev' }
$LocalDir = Join-Path $Root '.local'
$LogDir = Join-Path $LocalDir 'logs'
$DataDir = Join-Path $LocalDir 'mysql-data'
$DbConfig = Join-Path $LocalDir 'db.properties'
$AdminConfig = Join-Path $LocalDir 'mysql-admin.cnf'
$MysqlHome = Join-Path $DevRoot 'MySQL\mysql-8.0.20-winx64'
$MysqlBin = Join-Path $MysqlHome 'bin'
$MysqlOptions = @('--no-defaults', "--basedir=$MysqlHome", "--datadir=$DataDir",
    '--mysqlx=OFF', '--skip-log-bin', '--secure-file-priv=NULL', '--local-infile=0',
    '--default-time-zone=+00:00', '--skip-name-resolve', '--console')
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

function Assert-DevPort([int]$Port) {
    $ips = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties()
    if ($ips.GetActiveTcpListeners().Port -contains $Port) {
        throw "Port $Port is busy. No unrelated processes will be stopped."
    }
}

function Get-DevProcess([string]$Name) {
    $file = Join-Path $LocalDir "$Name.pid"
    if (!(Test-Path -LiteralPath $file)) { return }
    $saved = Get-Content -LiteralPath $file -Raw | ConvertFrom-Json
    $p = Get-Process -Id $saved.id -ErrorAction SilentlyContinue
    if ($p -and $p.StartTime.ToUniversalTime().Ticks.ToString() -eq $saved.ticks -and $p.Path -eq $saved.path) {
        return $p
    }
}

function Start-DevProcess([string]$Name, [string]$Exe, [string[]]$Arguments, [string]$Directory) {
    if (Get-DevProcess $Name) { throw "Already running: $Name" }
    $params = @{}
    if ($Arguments.Count) { $params.ArgumentList = $Arguments | ForEach-Object { '"' + $_ + '"' } }
    $p = Start-Process -FilePath $Exe @params -WorkingDirectory $Directory -WindowStyle Hidden -PassThru -RedirectStandardOutput "$LogDir\$Name.out.log" -RedirectStandardError "$LogDir\$Name.err.log"
    if ($p.HasExited) { throw "$Name exited. See $LogDir" }
    @{ id=$p.Id; ticks=$p.StartTime.ToUniversalTime().Ticks.ToString(); path=[IO.Path]::GetFullPath($Exe) } |
        ConvertTo-Json | Set-Content -LiteralPath "$LocalDir\$Name.pid" -Encoding utf8
    return $p
}

function Stop-DevProcess([string]$Name) {
    $p = Get-DevProcess $Name
    if (!$p) { return }
    if ($Name -eq 'mysql') {
        & "$MysqlBin\mysqladmin.exe" "--defaults-file=$AdminConfig" shutdown
        if ($LASTEXITCODE -ne 0) { throw 'Could not shut down the project database safely.' }
    } else {
        Stop-Process -InputObject $p
    }
    if (!$p.WaitForExit(15000)) { throw "Timeout stopping $Name." }
    Write-Host "Stopped $Name."
}

function Wait-DevDatabase($Process, [string[]]$Options) {
    $ErrorActionPreference = 'Continue'
    for ($n = 0; $n -lt 60; $n++) {
        if ($Process.HasExited) { throw "MySQL stopped. See $LogDir\mysql.err.log" }
        & "$MysqlBin\mysql.exe" @Options -N -e 'SELECT 1' 2>&1 | Out-Null
        if ($LASTEXITCODE -eq 0) { return }
        Start-Sleep -Milliseconds 500
    }
    throw "Timed out waiting for MySQL. See $LogDir."
}
