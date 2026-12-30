# Bootstrap a new project-only database with no TCP listener during account setup.
[CmdletBinding()]
param([switch]$NoSeed)
. "$PSScriptRoot\dev-common.ps1"

if ((Test-Path -LiteralPath $DbConfig) -and (Test-Path -LiteralPath "$DataDir\auto.cnf") -and (Test-Path -LiteralPath $AdminConfig)) {
    Write-Host 'Database already initialized. No changes made.'
    return
}
if ((Test-Path -LiteralPath $DataDir) -or (Test-Path -LiteralPath $DbConfig) -or (Test-Path -LiteralPath $AdminConfig)) {
    throw "Incomplete previous setup. Inspect $LocalDir before retrying. Existing data is never reset."
}
if (!(Test-Path -LiteralPath "$MysqlBin\mysqld.exe")) { throw "Missing MySQL under $MysqlBin." }
function New-DevSecret {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    [BitConverter]::ToString($bytes).Replace('-', '')
}
$admin = New-DevSecret
$password = New-DevSecret
$channel = 'blog140_' + [guid]::NewGuid().ToString('N')
$opts = @('--no-defaults', '--protocol=MEMORY', "--shared-memory-base-name=$channel", '--user=root', '--skip-password')
$initOptions = ($MysqlOptions + '--initialize-insecure') | ForEach-Object { '"' + $_ + '"' }
$init = Start-Process -FilePath "$MysqlBin\mysqld.exe" -ArgumentList $initOptions -Wait -PassThru -WindowStyle Hidden -RedirectStandardError "$LogDir\mysql-init.err.log"
if ($init.ExitCode -ne 0) { throw "MySQL initialization failed. See $LogDir\mysql-init.err.log" }
if (!(Test-Path -LiteralPath "$DataDir\auto.cnf")) { throw 'Missing database directory.' }
$server = Start-DevProcess 'mysql' "$MysqlBin\mysqld.exe" ($MysqlOptions + @('--skip-networking', '--shared-memory', "--shared-memory-base-name=$channel")) $Root
try {
    Wait-DevDatabase $server $opts
    @('[client]', 'user=root', "password=$admin", 'protocol=MEMORY', "shared-memory-base-name=$channel") |
        Set-Content -LiteralPath $AdminConfig -Encoding ascii
    $change = "ALTER USER 'root'@'localhost' IDENTIFIED BY '$admin';"
    $change | & "$MysqlBin\mysql.exe" @opts
    if ($LASTEXITCODE -ne 0) { throw 'Could not secure the private MySQL instance.' }
    $auth = @("--defaults-file=$AdminConfig", '--default-character-set=utf8mb4')
    Push-Location -LiteralPath $Root
    try {
        $files = @('schema.sql')
        if (!$NoSeed) { $files += @('seed.sql', 'demo.sql') }
        $files += 'verify.sql'
        foreach ($file in $files) {
            & "$MysqlBin\mysql.exe" @auth -e "source database/$file"
            if ($LASTEXITCODE -ne 0) { throw "Failed to execute $file." }
        }
        $grant = "CREATE USER 'blog_140'@'127.0.0.1' IDENTIFIED BY '$password'; GRANT SELECT, INSERT, UPDATE, DELETE ON blog_140.* TO 'blog_140'@'127.0.0.1';"
        $grant | & "$MysqlBin\mysql.exe" @auth
        if ($LASTEXITCODE -ne 0) { throw 'Failed to set up the application user.' }
    } finally { Pop-Location }
    @('spring.datasource.url=jdbc:mysql://127.0.0.1:3307/blog_140?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',
      'spring.datasource.username=blog_140', "spring.datasource.password=$password") |
        Set-Content -LiteralPath $DbConfig -Encoding ascii
} finally {
    Stop-DevProcess mysql
}
Write-Host 'Initialized blog_140. Local connection settings saved under .local.'
