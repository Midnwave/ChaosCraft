# Control the ChaosCraft server through the Pterodactyl client API (UltraServers).
# Settings live outside the repo in %USERPROFILE%\.chaoscraft\ultraservers.env
# Backups and temporary downloads go to D:\CC\claude-files when there is a D: drive
#
#   server.ps1 status | start | stop | restart | kill | servers
#   server.ps1 cmd "say hello"
#   server.ps1 log [lines]
#   server.ps1 ls /plugins
#   server.ps1 get /server.properties C:\some\folder\server.properties
#   server.ps1 put C:\path\ChaosCraft.jar /plugins     (backs up the old file first; add -New for a name
#                                                       that is not on the server yet)
#   server.ps1 put-all C:\path\pictures /plugins/BetterHud/assets/bloodnight
#                                                      (all files of a folder at once, old ones are backed up)
#   server.ps1 mkdir /plugins/ChaosCraft/sounds      (makes a folder; fine when it is already there)
#   server.ps1 rm /plugins/old.jar
#   server.ps1 backup /plugins/ChaosCraft             (zips a folder on the server and downloads it)
#   server.ps1 snapshots                              (the backups of the whole server that the host keeps)
#   server.ps1 snapshot "before the new mode"         (asks the host for a new one)
#   server.ps1 snapshot-restore <uuid>                (puts one back; the server has to be off)
#   server.ps1 ports                                  (the addresses and ports the server has)
#   server.ps1 port-add                               (asks the host for one more port)
param(
    [Parameter(Position = 0)]
    [ValidateSet('servers', 'status', 'start', 'stop', 'restart', 'kill', 'cmd', 'log', 'ls', 'get', 'put', 'put-all', 'mkdir', 'rm', 'backup',
        'snapshots', 'snapshot', 'snapshot-restore', 'ports', 'port-add')]
    [string]$Action = 'status',
    [Parameter(Position = 1)][string]$Arg1,
    [Parameter(Position = 2)][string]$Arg2,
    [switch]$New
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$homeDir = Join-Path $env:USERPROFILE '.chaoscraft'
$configFile = Join-Path $homeDir 'ultraservers.env'
$filesDir = if (Test-Path 'D:\') { 'D:\CC\claude-files' } else { $homeDir }
if (-not (Test-Path $configFile)) { throw "Missing $configFile" }
$config = @{}
foreach ($line in Get-Content $configFile) {
    if ($line -match '^\s*([A-Z_]+)\s*=\s*(.*?)\s*$') { $config[$Matches[1]] = $Matches[2] }
}
if (-not $config.PANEL_URL -or -not $config.API_KEY) { throw "Fill in PANEL_URL and API_KEY in $configFile" }

$base = ([Uri]$config.PANEL_URL).GetLeftPart([UriPartial]::Authority)
if ($base -notlike 'https://*') { throw 'PANEL_URL must start with https://' }
$headers = @{ Authorization = "Bearer $($config.API_KEY)"; Accept = 'Application/vnd.pterodactyl.v1+json' }

function Invoke-Panel($Method, $Path, $Body) {
    $request = @{ Method = $Method; Uri = "$base/api/client$Path"; Headers = $headers; UserAgent = 'server-script' }
    if ($Body) {
        $request.Body = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 5 -Compress))
        $request.ContentType = 'application/json'
    }
    Invoke-RestMethod @request
}

$servers = @((Invoke-Panel GET '').data.attributes)
if ($Action -eq 'servers') {
    $servers | Select-Object identifier, name, description
    return
}
$id = $config.SERVER_ID
if (-not $id) {
    if ($servers.Count -ne 1) { throw "Found $($servers.Count) servers. Run 'servers' and set SERVER_ID in $configFile" }
    $id = $servers[0].identifier
}
$server = "/servers/$id"

function ConvertTo-RemotePath($Path) {
    if (-not $Path) { return '/' }
    '/' + $Path.Replace('\', '/').Trim('/')
}

function Save-RemoteFile($Remote, $Local) {
    $link = Invoke-Panel GET "$server/files/download?file=$([Uri]::EscapeDataString($Remote))"
    Invoke-WebRequest -Uri $link.attributes.url -OutFile $Local -UseBasicParsing -UserAgent 'server-script'
}

# Runs a panel request, waiting out the panel's rate limit
function Invoke-Patiently([scriptblock]$Request) {
    for ($try = 1; ; $try++) {
        try { return & $Request }
        catch {
            $status = 0
            if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
            if ($status -ne 429 -or $try -ge 6) { throw }
            Start-Sleep -Seconds 15
        }
    }
}

# Big uploads sometimes drop partway with a connection error, so try a few times, each with a fresh
# upload address
function Send-Files([string[]]$Files, $Dir) {
    $parts = $Files | ForEach-Object { '-F'; "files=@$_" }
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        $url = (Invoke-Panel GET "$server/files/upload").attributes.url
        curl.exe -sS --fail -A server-script $parts "$url&directory=$([Uri]::EscapeDataString($Dir))"
        if ($LASTEXITCODE -eq 0) { return }
        if ($attempt -eq 5) { throw "Upload failed $attempt times (curl exit $LASTEXITCODE)" }
        "Upload attempt $attempt failed, trying again"
        Start-Sleep -Seconds 10
    }
}

# Downloads a whole folder, one file at a time
function Save-RemoteFolder($Remote, $Local, $Counts) {
    $query = [Uri]::EscapeDataString($Remote)
    $entries = @((Invoke-Patiently { Invoke-Panel GET "$server/files/list?directory=$query" }).data.attributes)
    if ($entries.Count -ge 250) { "WARNING: $Remote has 250+ entries and the panel lists no more than that" }
    New-Item -ItemType Directory -Force $Local | Out-Null
    foreach ($entry in $entries) {
        $name = $entry.name
        if ($name -eq '.' -or $name -eq '..' -or $name.IndexOfAny([IO.Path]::GetInvalidFileNameChars()) -ge 0) {
            $Counts.skipped++
        } elseif (-not $entry.is_file) {
            Save-RemoteFolder "$Remote/$name" (Join-Path $Local $name) $Counts
        } elseif ($entry.size -eq 0) {
            [IO.File]::WriteAllBytes((Join-Path $Local $name), [byte[]]@())
            $Counts.files++
        } else {
            try {
                Invoke-Patiently { Save-RemoteFile "$Remote/$name" (Join-Path $Local $name) }
                $Counts.files++
            } catch {
                "WARNING: could not download $Remote/$name : $($_.Exception.Message)"
                $Counts.skipped++
            }
        }
    }
}

switch ($Action) {
    'status' {
        $r = (Invoke-Panel GET "$server/resources").attributes
        [pscustomobject]@{
            State    = $r.current_state
            MemoryMB = [math]::Round($r.resources.memory_bytes / 1MB)
            CPU      = $r.resources.cpu_absolute
            DiskMB   = [math]::Round($r.resources.disk_bytes / 1MB)
        }
    }
    { $_ -in 'start', 'stop', 'restart', 'kill' } {
        Invoke-Panel POST "$server/power" @{ signal = $Action } | Out-Null
        "Sent $Action"
    }
    'cmd' {
        if (-not $Arg1) { throw 'cmd needs a console command' }
        Invoke-Panel POST "$server/command" @{ command = $Arg1 } | Out-Null
        "Sent: $Arg1"
    }
    'ls' {
        $dir = [Uri]::EscapeDataString((ConvertTo-RemotePath $Arg1))
        (Invoke-Panel GET "$server/files/list?directory=$dir").data.attributes |
            Select-Object name, is_file, size, modified_at
    }
    'log' {
        $count = 80
        if ($Arg1) { $count = [int]$Arg1 }
        New-Item -ItemType Directory -Force (Join-Path $filesDir 'tmp') | Out-Null
        $temp = Join-Path $filesDir 'tmp\latest.log'
        try {
            Save-RemoteFile '/logs/latest.log' $temp
            Get-Content $temp -Tail $count -Encoding UTF8
        } finally { Remove-Item $temp -Force }
    }
    'get' {
        if (-not $Arg1 -or -not $Arg2) { throw 'get needs: remote-file local-file' }
        $local = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Arg2)
        Save-RemoteFile (ConvertTo-RemotePath $Arg1) $local
        "Saved $local"
    }
    'put' {
        if (-not $Arg1 -or -not $Arg2) { throw 'put needs: local-file remote-folder' }
        $local = (Resolve-Path -LiteralPath $Arg1).ProviderPath
        $name = Split-Path $local -Leaf
        $dir = ConvertTo-RemotePath $Arg2
        $listing = @((Invoke-Panel GET "$server/files/list?directory=$([Uri]::EscapeDataString($dir))").data.attributes)
        $listed = [bool]($listing | Where-Object { $_.is_file -and $_.name -ceq $name })
        # The panel lists at most 250 entries, so in a big folder "not listed" proves nothing
        if ($listed -or ($listing.Count -ge 250 -and -not $New)) {
            $backupDir = Join-Path $filesDir ('backups\' + (Get-Date -Format 'yyyyMMdd-HHmmss') + $dir.Replace('/', '\'))
            New-Item -ItemType Directory -Force $backupDir | Out-Null
            try {
                Save-RemoteFile ($dir.TrimEnd('/') + "/$name") (Join-Path $backupDir $name)
                "Backed up old $name to $backupDir"
            } catch {
                $status = 0
                if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
                # Only a definite "no such file" may be skipped
                if ($listed -or $status -ne 404) { throw "Could not back up the old $name, so nothing was uploaded. $_" }
            }
        }
        Send-Files $local $dir
        "Uploaded $name to $dir"
    }
    'put-all' {
        if (-not $Arg1 -or -not $Arg2) { throw 'put-all needs: local-folder remote-folder' }
        $files = @(Get-ChildItem -LiteralPath $Arg1 -File)
        if (-not $files) { throw "There are no files in $Arg1" }
        $dir = ConvertTo-RemotePath $Arg2
        $there = @((Invoke-Panel GET "$server/files/list?directory=$([Uri]::EscapeDataString($dir))").data.attributes)
        if ($there.Count -ge 250) { throw "$dir has more files than the panel lists, so what would be replaced is not known" }
        $old = @($files | Where-Object { $there.name -ccontains $_.Name })
        if ($old) {
            $backupDir = Join-Path $filesDir ('backups\' + (Get-Date -Format 'yyyyMMdd-HHmmss') + $dir.Replace('/', '\'))
            New-Item -ItemType Directory -Force $backupDir | Out-Null
            foreach ($file in $old) { Invoke-Patiently { Save-RemoteFile ($dir.TrimEnd('/') + "/$($file.Name)") (Join-Path $backupDir $file.Name) } }
            "Backed up $($old.Count) old files to $backupDir"
        }
        # A command cannot be longer than about 32,000 letters
        for ($i = 0; $i -lt $files.Count; $i += 100) { Send-Files $files[$i..([Math]::Min($i + 100, $files.Count) - 1)].FullName $dir }
        "Uploaded $($files.Count) files to $dir"
    }
    'backup' {
        if (-not $Arg1) { throw 'backup needs a remote folder' }
        $path = ConvertTo-RemotePath $Arg1
        if ($path -eq '/') { throw 'Back up one folder at a time, not the whole server' }
        $backupDir = Join-Path $filesDir ('backups\' + (Get-Date -Format 'yyyyMMdd-HHmmss') + $path.Replace('/', '\'))
        $counts = @{ files = 0; skipped = 0 }
        Save-RemoteFolder $path $backupDir $counts
        "Saved $($counts.files) files from $path to $backupDir ($($counts.skipped) skipped)"
    }
    'snapshots' {
        $most = (Invoke-Panel GET $server).attributes.feature_limits.backups
        $all = @((Invoke-Panel GET "$server/backups").data.attributes | Where-Object { $_ })
        "$($all.Count) of $most"
        $all | Select-Object uuid, name, created_at, completed_at, is_successful, is_locked, @{ n = 'MB'; e = { [math]::Round($_.bytes / 1MB) } }
    }
    'snapshot' {
        if (-not $Arg1) { throw 'snapshot needs a name' }
        (Invoke-Panel POST "$server/backups" @{ name = $Arg1 }).attributes | Select-Object uuid, name, created_at
    }
    'snapshot-restore' {
        if ($Arg1 -notmatch '^[0-9a-f-]{36}$') { throw 'snapshot-restore needs the uuid of a backup, see snapshots' }
        if ((Invoke-Panel GET "$server/resources").attributes.current_state -ne 'offline') { throw 'Stop the server first' }
        # Files made since the backup stay; everything that was in it is put back
        Invoke-Panel POST "$server/backups/$Arg1/restore" @{ truncate = $false } | Out-Null
        'The host is putting it back'
    }
    'ports' {
        # Every field, since hosts add their own (such as whether the port is filtered)
        (Invoke-Panel GET "$server/network/allocations").data.attributes | Format-List *
    }
    'port-add' {
        (Invoke-Panel POST "$server/network/allocations").attributes | Select-Object ip, ip_alias, port, is_default
    }
    'mkdir' {
        if (-not $Arg1) { throw 'mkdir needs a remote folder' }
        $path = ConvertTo-RemotePath $Arg1
        $cut = $path.LastIndexOf('/')
        $root = if ($cut -gt 0) { $path.Substring(0, $cut) } else { '/' }
        $name = $path.Substring($cut + 1)
        $there = (Invoke-Panel GET "$server/files/list?directory=$([Uri]::EscapeDataString($root))").data.attributes |
            Where-Object { -not $_.is_file -and $_.name -ceq $name }
        if ($there) { "$path is already there" } else {
            Invoke-Panel POST "$server/files/create-folder" @{ root = $root; name = $name } | Out-Null
            "Made $path"
        }
    }
    'rm' {
        if (-not $Arg1) { throw 'rm needs a remote path' }
        $path = ConvertTo-RemotePath $Arg1
        if ($path -eq '/') { throw 'Refusing to delete the server root' }
        $cut = $path.LastIndexOf('/')
        $root = $path.Substring(0, $cut)
        if (-not $root) { $root = '/' }
        Invoke-Panel POST "$server/files/delete" @{ root = $root; files = @($path.Substring($cut + 1)) } | Out-Null
        "Deleted $path"
    }
}
