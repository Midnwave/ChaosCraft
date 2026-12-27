# Control the ChaosCraft server through the Pterodactyl client API (UltraServers).
# Settings live outside the repo in %USERPROFILE%\.chaoscraft\ultraservers.env
#
#   server.ps1 status | start | stop | restart | kill | servers
#   server.ps1 cmd "say hello"
#   server.ps1 log [lines]
#   server.ps1 ls /plugins
#   server.ps1 get /server.properties C:\some\folder\server.properties
#   server.ps1 put C:\path\ChaosCraft.jar /plugins     (backs up the old file first)
#   server.ps1 rm /plugins/old.jar
param(
    [Parameter(Position = 0)]
    [ValidateSet('servers', 'status', 'start', 'stop', 'restart', 'kill', 'cmd', 'log', 'ls', 'get', 'put', 'rm')]
    [string]$Action = 'status',
    [Parameter(Position = 1)][string]$Arg1,
    [Parameter(Position = 2)][string]$Arg2
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$homeDir = Join-Path $env:USERPROFILE '.chaoscraft'
$configFile = Join-Path $homeDir 'ultraservers.env'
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
        $temp = [IO.Path]::GetTempFileName()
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
        if ($listed -or $listing.Count -ge 250) {
            $backupDir = Join-Path $homeDir ('backups\' + (Get-Date -Format 'yyyyMMdd-HHmmss') + $dir.Replace('/', '\'))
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
        $url = (Invoke-Panel GET "$server/files/upload").attributes.url
        curl.exe -sS --fail -A server-script -F "files=@$local" "$url&directory=$([Uri]::EscapeDataString($dir))"
        if ($LASTEXITCODE -ne 0) { throw "Upload failed (curl exit $LASTEXITCODE)" }
        "Uploaded $name to $dir"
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
