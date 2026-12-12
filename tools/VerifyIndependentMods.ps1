[CmdletBinding()]
param(
    [ValidateSet('All', 'Integration', 'Pair', 'Providers')]
    [string] $Suite = 'All',
    [switch] $Offline
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$workspace = Split-Path -Parent $root
$versions = @{}
foreach ($name in 'SeedOfLight', 'EGO-Abnormalities', 'EGO-Curios', 'EGO-Equipment', 'Containment') {
    $file = Join-Path $workspace "$name/gradle.properties"
    $properties = ConvertFrom-StringData -StringData (Get-Content -LiteralPath $file -Raw)
    if ($properties.artifact -ne $name -or $properties.modVersion -notmatch '^[0-9]+\.[0-9]+\.[0-9]+$') {
        throw "Unexpected module metadata: $name"
    }
    $versions[$name] = $properties.modVersion
    if ($name -ne 'SeedOfLight' -and $properties.seedVersion -ne $versions.SeedOfLight) {
        throw "SeedOfLight version mismatch: $name"
    }
}

$options = @('-PindependentMods=true', '--no-configuration-cache', '--max-workers=4', '--console=plain')
if ($Offline) { $options += '--offline' }

function Invoke-Checks([string[]] $Tasks) {
    Write-Host "Checking: $($Tasks -join ' ')"
    & .\gradlew.bat @options @Tasks
    if ($LASTEXITCODE -ne 0) { throw "Verification failed: $($Tasks -join ' ')" }
}

Push-Location -LiteralPath $root
try {
    if ($Suite -in 'All', 'Providers') {
        $providers = @('EGO-Abnormalities', 'EGO-Curios', 'EGO-Equipment')
        foreach ($omitted in ($providers + 'none')) {
            $coordinates = foreach ($name in $providers) {
                if ($name -ne $omitted) { "org.unitego:${name}:$($versions[$name])" }
            }
            Invoke-Checks @("-PtestModCoordinates=$($coordinates -join ',')", ':Containment:test')
        }
    }
    if ($Suite -in 'All', 'Pair') {
        Invoke-Checks @('-PpairEquipment=true', ':EGO-Curios:test')
    }
    if ($Suite -in 'All', 'Integration') {
        Invoke-Checks @('-PcodeTestsOnly=true', 'verifyModProjects', 'test', 'verifyGeneratedResources', 'verifyBenchSelectionContracts')
    }
} finally {
    Pop-Location
}
