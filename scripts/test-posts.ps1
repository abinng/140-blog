# Run Spring MockMvc tests with a separate MySQL data directory and simulated GitHub principals.
[CmdletBinding()]
param()
$ErrorActionPreference='Stop'
$project=Split-Path -Parent $PSScriptRoot
$instance=Join-Path $project '.local\publishing-tests'
$testScripts=Join-Path $instance 'scripts'
New-Item -ItemType Directory -Force -Path $testScripts | Out-Null
Copy-Item -LiteralPath "$PSScriptRoot\dev-common.ps1","$PSScriptRoot\init-db.ps1" -Destination $testScripts
Copy-Item -LiteralPath "$project\database" -Destination $instance -Recurse -Force
. "$testScripts\dev-common.ps1"
Assert-DevPort 3308
& "$testScripts\init-db.ps1" -NoSeed
$channel = Get-Content -LiteralPath $AdminConfig | Where-Object { $_ -like 'shared-memory-base-name=*' }
if (!$channel) { throw 'Missing test database configuration.' }
$cfg=Join-Path $LocalDir 'test.properties'
(Get-Content -LiteralPath $DbConfig).Replace(':3307/',':3308/') | Set-Content -LiteralPath $cfg -Encoding ascii
$db=Start-DevProcess mysql "$MysqlBin\mysqld.exe" ($MysqlOptions + @('--port=3308','--bind-address=127.0.0.1','--shared-memory',"--$channel")) $Root
$previous=$env:BLOG_TEST_CONFIG
try {
    Wait-DevDatabase $db @("--defaults-file=$AdminConfig")
    $env:BLOG_TEST_CONFIG=([uri]$cfg).AbsoluteUri
    & mvn.cmd -B -ntp -f "$project\blog-java\pom.xml" '-Dtest=PublishingTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
    if ($LASTEXITCODE) { throw 'Publishing tests failed.' }
} finally {
    $env:BLOG_TEST_CONFIG=$previous
    Stop-DevProcess mysql
}
