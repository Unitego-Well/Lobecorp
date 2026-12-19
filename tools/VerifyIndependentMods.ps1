[CmdletBinding()]
param(
    [ValidateSet('All', 'Integration', 'Pair', 'Providers', 'Worlds', 'Clients', 'Photon', 'Peers')]
    [string] $Suite = 'All',
    [string] $LegacyWorldCopy,
    [ValidatePattern('^[0-9]+\.[0-9]+\.[0-9]+\+neoforge$')]
    [string] $LegacyJadeVersion,
    [switch] $Offline
)

$ErrorActionPreference = 'Stop'
if ($LegacyJadeVersion -and !$LegacyWorldCopy) { throw 'LegacyJadeVersion requires -LegacyWorldCopy' }
if ($LegacyWorldCopy) {
    if ($Suite -ne 'Worlds') { throw 'LegacyWorldCopy requires -Suite Worlds' }
    $LegacyWorldCopy = (Resolve-Path -LiteralPath $LegacyWorldCopy).Path
    if (!(Test-Path -LiteralPath (Join-Path $LegacyWorldCopy 'level.dat') -PathType Leaf)) { throw 'Missing level.dat' }
}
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
    $providers = @('EGO-Abnormalities', 'EGO-Curios', 'EGO-Equipment')
    if ($Suite -in 'Worlds', 'Clients', 'Photon', 'Peers') {
        $id = [guid]::NewGuid()
        $batch = Join-Path $root "build/independent-worlds/$id"
        $build = Join-Path $workspace 'Containment/build'
        $modes = if ($Suite -eq 'Photon') { 'photon' } else { 'minimal', 'full' }
        foreach ($mode in $modes) {
            $tasks = @()
            if ($mode -ne 'minimal') {
                $coordinates = foreach ($name in $providers) { "org.unitego:${name}:$($versions[$name])" }
                if ($LegacyJadeVersion) { $coordinates += "maven.modrinth:jade:$LegacyJadeVersion" }
                $tasks += "-PtestModCoordinates=$($coordinates -join ',')"
                if ($LegacyWorldCopy) { $tasks += "-PlegacyWorldCopy=$LegacyWorldCopy" }
            }
            if ($Suite -eq 'Peers') {
                $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
                try {
                    $listener.Start()
                    $port = $listener.LocalEndpoint.Port
                    Invoke-Checks ($tasks + @("-PserverSmokeBatch=$id-$mode", "-PserverSmokePort=$port", ':Containment:preparePeerSmoke'))
                } finally {
                    $listener.Stop()
                }
                & "$PSScriptRoot/RunLocalPeers.ps1" -Batch "$id-$mode" -Port $port
                continue
            }
            if ($Suite -in 'Clients', 'Photon') {
                if ($Suite -eq 'Photon') { $tasks += '-PsmokePhoton=true' }
                Write-Host "Client logs: $build/client-smoke/$id-$mode/game/logs"
                Invoke-Checks ($tasks + @("-PclientSmokeBatch=$id-$mode", ':Containment:runSmokeClient'))
                continue
            }
            $destination = New-Item -ItemType Directory -Path (Join-Path $batch $mode) -Force
            Write-Host "World logs: $($destination.FullName)"
            $started = [DateTime]::UtcNow
            try {
                Invoke-Checks ($tasks + @('-PheadlessGame=true', ':Containment:test'))
            } finally {
                foreach ($path in 'minecraft-junit/logs/latest.log', 'test-results/test/TEST-org.unitego.containment.IndependentWorldTest.xml',
                        'test-results/test/TEST-org.unitego.containment.EmployeeDutyTest.xml') {
                    $file = Get-Item -LiteralPath (Join-Path $build $path) -ErrorAction SilentlyContinue
                    if ($file -and $file.LastWriteTimeUtc -ge $started) { Copy-Item -LiteralPath $file.FullName -Destination $destination.FullName }
                }
            }
            $report = [xml](Get-Content -Raw -LiteralPath (Join-Path $destination.FullName 'TEST-org.unitego.containment.IndependentWorldTest.xml'))
            $expected = if ($mode -eq 'full' -and $LegacyWorldCopy) { 2 } else { 1 }
            if ([int]$report.testsuite.tests - [int]$report.testsuite.skipped -ne $expected) { throw "Incomplete world tests: $mode" }
            $staff = [xml](Get-Content -Raw -LiteralPath (Join-Path $destination.FullName 'TEST-org.unitego.containment.EmployeeDutyTest.xml'))
            if ([int]$staff.testsuite.tests - [int]$staff.testsuite.skipped -lt 1) { throw "Incomplete employee tests: $mode" }
            $log = Join-Path $destination.FullName 'latest.log'
            $issues = Select-String -LiteralPath $log -Pattern '/(ERROR|FATAL)\]|Serialization errors:|Skipping Entity with id |Failed to decode .*lobecorp:'
            if ($issues) { throw "Unresolved save data in $mode, see $log" }
        }
    }
    if ($Suite -in 'All', 'Providers') {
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
