[CmdletBinding()]
param([switch]$NoSeed)
. "$PSScriptRoot\dev-common.ps1"

$cpp = Join-Path $Root 'blog-cpp\build\blog-engine.exe'
$jar = Join-Path $Root 'blog-java\blog-server\target\blog-server.jar'
$front = Join-Path $Root 'blog-frontend'
$vite = Join-Path $front 'node_modules\vite\bin\vite.js'
foreach ($artifact in $cpp,$jar,$vite) {
    if (!(Test-Path -LiteralPath $artifact)) { throw "Missing $artifact. Run scripts\build.ps1 first." }
}
if (!(Test-Path -LiteralPath $DbConfig)) { & "$PSScriptRoot\init-db.ps1" -NoSeed:$NoSeed }

function Wait-DevHttp($Process, [string]$Url, [string]$Name) {
    for ($n=0; $n -lt 100; $n++) {
        if ($Process.HasExited) { throw "$Name exited. See $LogDir\$Name.err.log and $Name.out.log" }
        try {
            $reply = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3 -ErrorAction Stop
            if ($reply.StatusCode -eq 200) { return }
        } catch {
            if ($_.Exception.Response) { throw "Startup failed at $Url. See $LogDir." }
        }
        Start-Sleep -Milliseconds 400
    }
    throw "Timed out waiting for $Url. See $LogDir."
}

$started = @()
try {
    if (!(Get-DevProcess 'mysql')) {
        Assert-DevPort 3307
        $channel = (Get-Content -LiteralPath $AdminConfig | Where-Object { $_ -like 'shared-memory-base-name=*' })
        if (!$channel) { throw 'Missing local MySQL channel.' }
        $options = $MysqlOptions + @('--port=3307','--bind-address=127.0.0.1','--shared-memory',"--$channel")
        $db = Start-DevProcess 'mysql' "$MysqlBin\mysqld.exe" $options $Root
        $started += 'mysql'
        Wait-DevDatabase $db @("--defaults-file=$AdminConfig")
    }
    $services = @(
        @{ Name='cpp'; Port=8090; Path=$cpp; Options=@(); Dir=$Root; Route='/internal/v1/health' },
        @{ Name='java'; Port=8080; Path="$env:JAVA_HOME\bin\java.exe"; Options=@('-Dfile.encoding=UTF-8','-jar',$jar,'--spring.config.additional-location=file:./.local/db.properties,optional:file:./.local/github.properties'); Dir=$Root; Route='/api/v1/notes?size=1' },
        @{ Name='frontend'; Port=5173; Path="$DevRoot\Nodejs\node.exe"; Options=@($vite); Dir=$front; Route='/api/v1/graph' }
    )
    foreach ($svc in $services) {
        $proc = Get-DevProcess $svc.Name
        if (!$proc) {
            Assert-DevPort $svc.Port
            $proc = Start-DevProcess $svc.Name $svc.Path $svc.Options $svc.Dir
            $started += $svc.Name
        }
        Wait-DevHttp $proc "http://127.0.0.1:$($svc.Port)$($svc.Route)" $svc.Name
        Write-Host "Ready: $($svc.Name) on $($svc.Port)"
    }
    Write-Host '140-blog  http://localhost:5173/'
} catch {
    foreach ($name in 'frontend','java','cpp','mysql') {
        if ($started -contains $name) { Stop-DevProcess $name }
    }
    throw
}
