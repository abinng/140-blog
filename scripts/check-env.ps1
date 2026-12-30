# 140-blog | Windows PowerShell 5.1 and PowerShell 7
# Local checks only. No downloads, service changes or persistent environment edits.
[CmdletBinding()]
param(
    [string] $DevRoot = $(if ($env:BLOG_DEV_ROOT) { $env:BLOG_DEV_ROOT } else { 'D:\09_SW\_Dev' }),
    [string] $MySqlService = 'mysql820',
    [switch] $Compile
)

$ErrorActionPreference = 'Stop'
$failed = 0

function Test-BlogTool {
    param([string] $Name, [scriptblock] $Check)
    try {
        $result = & $Check
        Write-Host "[OK]   $Name  $result" -ForegroundColor Green
    } catch {
        $script:failed++
        Write-Host "[FAIL] $Name  $($_.Exception.Message)" -ForegroundColor Red
    }
}

function Invoke-BlogTool {
    param([string] $File, [string[]] $Options)
    $lines = & $File @Options
    if ($LASTEXITCODE -ne 0) { throw "$File exited with $LASTEXITCODE. $($lines -join ' ')" }
    $lines
}

$vs = Join-Path $DevRoot 'VisualStudio\Community'
$vsTools = Join-Path $vs 'Common7\IDE\CommonExtensions\Microsoft\CMake'
$vcvars = Join-Path $vs 'VC\Auxiliary\Build\vcvars64.bat'
$cmake = Join-Path $vsTools 'CMake\bin\cmake.exe'
$ninja = Join-Path $vsTools 'Ninja\ninja.exe'
$vcpkg = Join-Path $DevRoot 'vcpkg'
$toolchain = Join-Path $vcpkg 'scripts\buildsystems\vcpkg.cmake'
$node = Join-Path $DevRoot 'Nodejs\node.exe'
$npm = Join-Path $DevRoot 'Nodejs\npm.cmd'

Test-BlogTool 'Git' { Invoke-BlogTool 'git.exe' '--version' }
Test-BlogTool 'JDK' {
    $compiler = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    $version = Invoke-BlogTool $compiler '-version'
    if ($version -notmatch '^javac 17(\.|$)') { throw "Expected JDK 17, found $version" }
    "$version ($env:JAVA_HOME)"
}
Test-BlogTool 'Maven' {
    $info = Invoke-BlogTool 'mvn.cmd' '-v'
    if (-not ($info -match 'Java version: 17[.,]')) {
        throw "Maven must use JDK 17. $info"
    }
    $info | Select-Object -First 1
    $info | Where-Object { $_ -match '^Maven home: ' }
}
Test-BlogTool 'Node.js' {
    $version = Invoke-BlogTool $node '-v'
    if ($version -notmatch '^v24[.]') { throw "Expected Node.js 24, found $version" }
    $version
}
Test-BlogTool 'npm' { Invoke-BlogTool $npm '-v' }
Test-BlogTool 'VS CMake' { Invoke-BlogTool $cmake '--version' | Select-Object -First 1 }
Test-BlogTool 'VS Ninja' { Invoke-BlogTool $ninja '--version' }
Test-BlogTool 'MSVC x64' {
    Invoke-BlogTool 'cmd.exe' @('/d','/c', ('call "{0}" >nul && where.exe cl.exe' -f $vcvars)) | Select-Object -First 1
}
Test-BlogTool 'vcpkg / oat++' {
    Get-Item -LiteralPath $toolchain | Out-Null
    (Get-Item -LiteralPath "$vcpkg\installed\x64-windows\share\oatpp\oatppConfig.cmake").FullName
}

Test-BlogTool 'MySQL binaries' {
    $bin = Join-Path $DevRoot 'MySQL\mysql-8.0.20-winx64\bin'
    Get-Item -LiteralPath "$bin\mysql.exe","$bin\mysqladmin.exe" | Out-Null
    Invoke-BlogTool "$bin\mysqld.exe" @('--no-defaults','--version')
}
$db = Get-Service -Name $MySqlService -ErrorAction SilentlyContinue
if ($db) { Write-Host "[INFO] System MySQL $MySqlService ($($db.Status)), independent of 140-blog" }
$listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
foreach ($port in 5173, 8080, 8090, 3307, 3306) {
    $state = if ($listeners.Port -contains $port) { 'listening' } else { 'idle' }
    Write-Host "[INFO] TCP $port  $state"
}

if ($Compile) {
    $probe = Join-Path ([IO.Path]::GetTempPath()) ("140-blog-" + [guid]::NewGuid().ToString('N'))
    $dir = New-Item -ItemType Directory -Path $probe
    Push-Location -LiteralPath $dir.FullName
    try {
        Test-BlogTool 'Java compile / run' {
            'class Check { public static void main(String[] args) { System.out.print("JDK " + Runtime.version()); } }' |
                Set-Content -LiteralPath Check.java -Encoding Ascii
            Invoke-BlogTool "$env:JAVA_HOME\bin\javac.exe" @('-encoding','UTF-8','--release','17','Check.java')
            Invoke-BlogTool "$env:JAVA_HOME\bin\java.exe" @('-cp','.','Check')
        }
        Test-BlogTool 'C++17 compile / link / run' {
            @'
cmake_minimum_required(VERSION 3.20)
project(BlogProbe LANGUAGES CXX)
find_package(oatpp CONFIG REQUIRED)
add_executable(check main.cpp)
target_compile_features(check PRIVATE cxx_std_17)
target_compile_options(check PRIVATE /utf-8)
target_link_libraries(check PRIVATE oatpp::oatpp)
'@ | Set-Content -LiteralPath CMakeLists.txt -Encoding Ascii
            @'
#include <iostream>
#include <oatpp/core/base/Environment.hpp>
int main() {
    oatpp::base::Environment::init();
    std::cout << "oat++ " << OATPP_VERSION << ", MSVC " << _MSC_VER;
    oatpp::base::Environment::destroy();
}
'@ | Set-Content -LiteralPath main.cpp -Encoding Ascii
            # Use MSVC's serial NMake for this tiny probe. Ninja can stall in a sandbox.
            $configure = 'call "{0}" >nul && "{1}" -S . -B build -G "NMake Makefiles" "-DCMAKE_TOOLCHAIN_FILE={2}" -DVCPKG_TARGET_TRIPLET=x64-windows -DVCPKG_MANIFEST_MODE=OFF -DCMAKE_BUILD_TYPE=Release' -f $vcvars,$cmake,$toolchain
            $build = $configure + (' && "{0}" --build build' -f $cmake)
            Invoke-BlogTool 'cmd.exe' @('/d','/c',$build) | Out-Null
            Invoke-BlogTool '.\build\check.exe'
        }
    } finally {
        Pop-Location
        if ((Resolve-Path -LiteralPath $dir.FullName).Path -eq $probe -and $dir.Name -match '^140-blog-[a-f0-9]{32}$') {
            Remove-Item -LiteralPath $dir.FullName -Recurse -Force
        }
    }
}

if ($failed) { Write-Host "$failed tool check(s) failed."; exit 1 }
Write-Host 'Tool checks passed. Service and port states are informational.'
exit 0
