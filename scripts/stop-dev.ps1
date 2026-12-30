. "$PSScriptRoot\dev-common.ps1"
foreach ($name in 'frontend','java','cpp','mysql') {
    Stop-DevProcess $name
}
