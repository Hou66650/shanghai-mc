param(
    [Parameter(Mandatory=$true)][string]$Game,
    [Parameter(Mandatory=$true)][string]$PrismLibraries,
    [Parameter(Mandatory=$true)][string]$Jdk,
    [Parameter(Mandatory=$true)][string]$Remapper,
    [Parameter(Mandatory=$true)][string]$Yarn,
    [string]$Python = 'python'
)
$ErrorActionPreference = 'Stop'
& $Python -X utf8 "$PSScriptRoot/build.py" --game $Game --libraries $PrismLibraries --jdk $Jdk --remapper $Remapper --yarn $Yarn
if ($LASTEXITCODE -ne 0) { throw 'Storm Front build failed' }
