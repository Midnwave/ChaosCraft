# Checks one mode's dodge attacks without building the whole plugin.
#
#   tools\check-attacks.ps1 -Mode doom                     every attack of the mode
#   tools\check-attacks.ps1 -Mode doom -Only magma_bellows,ash_wheel
#   tools\check-attacks.ps1 -Mode doom -Quick              fewer random layouts, for while you work
#   tools\check-attacks.ps1 -Mode doom -Extremes           every own setting at its lowest and highest
#
# Only the attack framework and that mode's attacks are compiled, so half-written
# attacks in other modes do not get in the way.
param(
    [Parameter(Mandatory)]
    [ValidateSet('chain', 'bluemoon', 'corruption', 'devilsdream', 'doom', 'fluffy', 'freezingice', 'tutorial')]
    [string]$Mode,
    [string[]]$Only,
    [switch]$Quick,
    # Each attack's own settings at their lowest and highest
    [switch]$Extremes
)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$java = $env:JAVA_HOME
if (-not $java) { $java = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine') }
if (-not $java) { $java = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User') }
$gradle = $env:GRADLE_USER_HOME
if (-not $gradle) { $gradle = [Environment]::GetEnvironmentVariable('GRADLE_USER_HOME', 'User') }
if (-not $gradle) { $gradle = Join-Path $env:USERPROFILE '.gradle' }
$joml = Get-ChildItem (Join-Path $gradle 'caches\modules-2\files-2.1\org.joml\joml') -Recurse -Filter 'joml-*.jar' |
    Where-Object { $_.Name -notmatch 'sources|javadoc' } | Select-Object -First 1
if (-not $joml) { throw 'JOML is not in the Gradle cache yet: run a Gradle build once' }

# Stay out of the way of whoever is using the computer: low priority (javac and java inherit it),
# two cores each, and only one of these jobs at a time however many are asked for.
$me = Get-Process -Id $PID
$me.PriorityClass = 'BelowNormal'
if ([Environment]::ProcessorCount -ge 4) {
    # The first half of the cores only, so the other half stays free (inherited as well)
    $me.ProcessorAffinity = [IntPtr][long]((1L -shl [int]([Environment]::ProcessorCount / 2)) - 1)
}
$lock = New-Object System.Threading.Mutex($false, 'Local\ChaosCraftJava')
try { $null = $lock.WaitOne() } catch [System.Threading.AbandonedMutexException] { }
$code = 1
try {

$scratch = if (Test-Path 'D:\') { 'D:\CC\claude-files\tmp\check' } else { Join-Path $env:TEMP 'cc-check' }
$out = Join-Path $scratch $Mode
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force $out | Out-Null

$base = Join-Path $root 'src\main\java\com\blockforge\chaoscraft'
$sources = @(Get-ChildItem (Join-Path $base 'api\rig') -Filter *.java)
$sources += 'Knob', 'Preset', 'Profile' | ForEach-Object { Get-Item (Join-Path $base "api\difficulty\$_.java") }
$sources += Get-ChildItem (Join-Path $base "modes\$Mode\attacks") -Filter *.java -Recurse
$list = Join-Path $out 'sources.txt'
[IO.File]::WriteAllLines($list, [string[]]($sources | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }))

& (Join-Path $java 'bin\javac.exe') '-J-XX:ActiveProcessorCount=2' -encoding utf8 -d (Join-Path $out 'classes') -cp $joml.FullName "@$list"
if ($LASTEXITCODE -ne 0) { throw 'Compiling failed' }

$catalog = @{
    chain = 'DodgeCatalog'; bluemoon = 'BlueMoonCatalog'; corruption = 'CorruptionCatalog'
    devilsdream = 'DevilsDreamCatalog'; doom = 'DoomCatalog'; fluffy = 'FluffyCatalog'
    freezingice = 'FreezingIceCatalog'; tutorial = 'TutorialCatalog'
}[$Mode]
$arguments = @('-XX:ActiveProcessorCount=2', '-cp', ((Join-Path $out 'classes') + ';' + $joml.FullName), "-Dcc.lists=$(Join-Path $root 'tools\lists')")
if ($Quick) { $arguments += '-Dcc.quick=true' }
$tool = if ($Extremes) { 'Extremes' } else { 'Checks' }
$arguments += "com.blockforge.chaoscraft.api.rig.$tool", "com.blockforge.chaoscraft.modes.$Mode.attacks.dodge.$catalog"
# -Only a,b arrives as one string when the script is run with -File
if ($Only) { $arguments += $Only -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ } }
& (Join-Path $java 'bin\java.exe') @arguments
$code = $LASTEXITCODE

} finally { $lock.ReleaseMutex() }
exit $code
