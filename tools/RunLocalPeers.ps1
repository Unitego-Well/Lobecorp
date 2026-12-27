#requires -Version 7
param(
    [Parameter(Mandatory)][ValidatePattern('^[a-zA-Z0-9_-]+$')][string] $Batch,
    [Parameter(Mandatory)][ValidateRange(1024, 65535)][int] $Port,
    [switch] $March
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath "$PSScriptRoot/../../Containment/build/server-smoke/$Batch").Path
$java = (Get-Item -LiteralPath "$env:JAVA_HOME/bin/java.exe").FullName
$processes = @{}
$address = "127.0.0.1:$Port"

function Confirm-MarchDirectory([string] $Role, [string] $Directory, [string[]] $Program) {
    if ($Role -eq 'Host') {
        $properties = Get-Content -LiteralPath "$Directory/server.properties"
        $checks = @('level-name=world','server-ip=127.0.0.1',"server-port=$Port",'gamemode=creative','max-players=2')
        if ($Program -notcontains '--nogui' -or !(Test-Path -LiteralPath "$Directory/world/level.dat" -PathType Leaf) -or
            ($checks | Where-Object { $_ -notin $properties })) { throw 'Expected existing loopback smoke host' }
        return
    }
    $options = Get-Content -LiteralPath "$Directory/options.txt"
    $checks = @('fullscreen:false','onboardAccessibility:false','pauseOnLostFocus:false','soundCategory_master:0.0')
    if ($Program -notcontains '--quickPlayMultiplayer' -or $Program -notcontains $address -or
        (Get-Content -LiteralPath "$Directory/config/fml.toml") -notcontains 'earlyWindowControl = false' -or
        ($checks | Where-Object { $_ -notin $options })) { throw 'Expected existing hidden peer' }
}

function Start-Participant([string] $Role) {
    $directory = Join-Path $root $Role
    $modules = (Get-Content -LiteralPath "$directory/modules.txt" -Raw).Trim()
    $vm = Get-Content -LiteralPath "$directory/RunVmArgs.txt"
    $program = Get-Content -LiteralPath "$directory/RunProgramArgs.txt"
    if (!$modules.StartsWith('-Dfml.modFolders=') -or !$modules.Contains('containment_smoke%%') -or
        $vm -notcontains "-Dcontainment.peerPort=$Port" -or $vm -notcontains "-Dcontainment.peerRole=$Role" -or
        (!$March -and (Test-Path -LiteralPath "$directory/logs"))) { throw "Invalid or reused smoke directory: $Role" }
    if ($March) {
        Confirm-MarchDirectory $Role $directory $program
    } else {
        $null = New-Item -ItemType Directory -Path "$directory/config"
        'versionCheck = false' | Set-Content -LiteralPath "$directory/config/fml.toml"
        if ($Role -eq 'Host') {
            if ($program -notcontains '--nogui' -or (Test-Path -LiteralPath "$directory/world")) { throw 'Expected fresh dedicated server' }
            'advertiseDedicatedServerToLan = false' | Set-Content -LiteralPath "$directory/config/neoforge-server.toml"
            @('server-ip=127.0.0.1', "server-port=$Port", 'enable-query=false', 'enable-rcon=false',
              'management-server-enabled=false', 'online-mode=false', 'enforce-secure-profile=false',
              'max-players=2', 'gamemode=creative', 'difficulty=peaceful', 'level-type=minecraft:flat',
              'generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}]}',
              'level-seed=713', 'view-distance=3', 'simulation-distance=3', 'pause-when-empty-seconds=-1') |
                Set-Content -LiteralPath "$directory/server.properties" -Encoding ascii
        } else {
            if ($program -notcontains '--quickPlayMultiplayer' -or $program -notcontains $address) { throw 'Expected loopback client' }
            'earlyWindowControl = false' | Add-Content -LiteralPath "$directory/config/fml.toml"
            @('fullscreen:false','onboardAccessibility:false','pauseOnLostFocus:false','soundCategory_master:0.0','renderDistance:3') |
                Set-Content -LiteralPath "$directory/options.txt"
        }
    }
    $arguments = @('-Xmx1536m','-XX:ActiveProcessorCount=3','@RunClasspath.txt','@RunVmArgs.txt',
        "`"$modules`"",'net.neoforged.devlaunch.Main','@RunProgramArgs.txt')
    $processes[$Role] = Start-Process -FilePath $java -ArgumentList $arguments -WorkingDirectory $directory -WindowStyle Hidden `
        -RedirectStandardOutput "$directory/stdout.log" -RedirectStandardError "$directory/stderr.log" -PassThru
    Write-Host "Peer smoke $Role PID $($processes[$Role].Id) in $directory"
}

function Read-Receipt([string] $Role) {
    $log = "$root/$Role/logs/latest.log"
    if (!(Test-Path -LiteralPath $log)) { return '' }
    $stream = [IO.File]::Open($log, 'Open', 'Read', [IO.FileShare]::ReadWrite -bor [IO.FileShare]::Delete)
    try {
        $reader = [IO.StreamReader]::new($stream)
        try { return $reader.ReadToEnd() } finally { $reader.Dispose() }
    } finally {
        $stream.Dispose()
    }
}

$previousMarch = $env:CONTAINMENT_MARCH_PEERS
try {
    if ($March) {
        $env:CONTAINMENT_MARCH_PEERS = '1'
        foreach ($role in @('Host','PeerOne','PeerTwo')) {
            $directory = Join-Path $root $role
            Confirm-MarchDirectory $role $directory (Get-Content -LiteralPath "$directory/RunProgramArgs.txt")
        }
    }
    Start-Participant Host
    $server = $processes.Host
    $deadline = [DateTime]::UtcNow.AddMinutes(2)
    while (!(Read-Receipt Host).Contains("PEERS listening $address pid=$($server.Id)")) {
        if ($server.HasExited -or [DateTime]::UtcNow -gt $deadline) { throw "Server did not start: $root" }
        Start-Sleep -Milliseconds 500
    }
    $bindings = @(Get-NetTCPConnection -OwningProcess $server.Id -State Listen)
    if ($bindings.Count -ne 1 -or $bindings[0].LocalPort -ne $Port -or $bindings[0].LocalAddress -ne '127.0.0.1') {
        throw 'Unexpected dedicated server listener'
    }
    Start-Participant PeerOne
    Start-Participant PeerTwo
    $deadline = [DateTime]::UtcNow.AddMinutes(4)
    do {
        Start-Sleep -Milliseconds 750
        foreach ($role in $processes.Keys) {
            $child = $processes[$role]
            if ($child.HasExited -and $child.ExitCode -ne 0) { throw "$role failed: $root" }
        }
        if ([DateTime]::UtcNow -gt $deadline) { throw "Peer smoke timeout: $root" }
    } while ($processes.Values.HasExited -contains $false)
    foreach ($role in $processes.Keys) {
        $log = Read-Receipt $role
        $required = if ($March -and $role -eq 'Host') {
            'MARCH peers=2 packets=4 hits=1', 'PEERS both disconnected', 'All dimensions are saved'
        } elseif ($March) {
            'MARCH remote member=', "PEERS $role disconnected hidden=true grabbed=false"
        } elseif ($role -eq 'Host') {
            'PEERS two supervisors, foreign shifts rejected, own shifts started', 'PEERS both disconnected', 'All dimensions are saved'
        } else {
            "PEERS $role exclusive roster verified", "PEERS $role disconnected hidden=true grabbed=false"
        }
        if ($log -match '/(ERROR|FATAL)\]|DedicatedLanServerPinger' -or ($required | Where-Object { !$log.Contains($_) })) { throw "Invalid receipt: $root/$role" }
    }
    if ($March) { Write-Host "Verified two remote march contacts on $address" }
    else { Write-Host "Verified two remote supervisors on $address" }
} finally {
    $env:CONTAINMENT_MARCH_PEERS = $previousMarch
    foreach ($child in $processes.Values) {
        if (!$child.HasExited) { $child.Kill(); $child.WaitForExit() }
        $child.Dispose()
    }
}
