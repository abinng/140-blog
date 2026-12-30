[CmdletBinding()]
param([switch]$Install)
. "$PSScriptRoot\dev-common.ps1"
foreach ($name in 'frontend','java','cpp') {
    if (Get-DevProcess $name) { throw 'Stop running servers with scripts\stop-dev.ps1 before rebuilding.' }
}
Push-Location -LiteralPath $Root
try {
    & "$PSScriptRoot\build-cpp.cmd"
    if ($LASTEXITCODE) { throw 'C++ build or tests failed.' }
    & mvn.cmd -B -ntp -f blog-java/pom.xml package
    if ($LASTEXITCODE) { throw 'Java build or tests failed.' }
    if ($Install -or !(Test-Path -LiteralPath 'blog-frontend\node_modules\vite\bin\vite.js')) {
        & "$DevRoot\Nodejs\npm.cmd" --prefix blog-frontend ci --cache "$LocalDir\npm-cache" --no-audit --no-fund
        if ($LASTEXITCODE) { throw 'npm ci failed.' }
    }
    & "$DevRoot\Nodejs\npm.cmd" --prefix blog-frontend run build --cache "$LocalDir\npm-cache"
    if ($LASTEXITCODE) { throw 'Frontend build failed.' }
} finally { Pop-Location }
