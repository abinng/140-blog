# Add the two sample memos to an existing project database. Never use the system MySQL.
[CmdletBinding()]
param()
. "$PSScriptRoot\dev-common.ps1"
if (!(Get-DevProcess 'mysql')) { throw 'Start the development database first.' }
$client = Join-Path $MysqlBin 'mysql.exe'
$auth = @("--defaults-file=$AdminConfig", '--default-character-set=utf8mb4')
$instance = & $client @auth --batch --raw --skip-column-names -e "SELECT @@port, @@datadir"
if ($LASTEXITCODE -or !$instance) { throw 'Could not identify the project database.' }
$port, $dir = $instance -split "\t"
if ($port -ne '3307' -or $dir.TrimEnd('\','/') -ne $DataDir) {
    throw 'Wrong instance. Expected project MySQL on 3307 with .local/mysql-data.'
}
$backupDir = Join-Path $LocalDir 'backups'
New-Item -ItemType Directory -Path $backupDir -Force | Out-Null
$backup = Join-Path $backupDir ("blog_140-before-demo-{0}.sql" -f (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
& "$MysqlBin\mysqldump.exe" @auth --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF "--result-file=$backup" blog_140
if ($LASTEXITCODE -or !(Test-Path $backup) -or !(Get-Item $backup).Length) {
    throw 'Database backup failed. No changes made.'
}
Write-Host "Private backup: $backup"
Push-Location -LiteralPath $Root
try {
    & $client @auth -e "source database/demo.sql"
    if ($LASTEXITCODE) { throw 'Could not load demo memos.' }
    & $client @auth -B blog_140 -e "SELECT kind,state,COUNT(*) AS total FROM blog_post GROUP BY kind,state; SELECT COUNT(*) AS tag_links FROM blog_post_tag;"
    if ($LASTEXITCODE) { throw 'Could not read the final counts.' }
} finally { Pop-Location }
