# 启动 E: 实例的 1.20.1（Forge 47.4.29）用于本地验证
param(
    [string]$Memory = '4G',
    [string]$LogFile = ''
)
$ErrorActionPreference = 'Continue'

$mc      = 'E:\360最后太刀\.minecraft'
$ver     = '1.20.1'
$java    = 'C:\Users\ASUS\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.9-hotspot\bin\java.exe'
$gameDir = Join-Path $mc "versions\$ver"
if ([string]::IsNullOrEmpty($LogFile)) { $LogFile = Join-Path $gameDir 'runtest.log' }

$json = Get-Content (Join-Path $gameDir "$ver.json") -Raw | ConvertFrom-Json

$cp = New-Object System.Collections.Generic.List[string]
foreach ($lib in $json.libraries) {
    $parts = $lib.name.Split(':')
    if ($parts.Count -lt 3) { continue }
    $group = $parts[0]; $artifact = $parts[1]; $v = $parts[2]
    $classifier = if ($parts.Count -ge 4) { $parts[3] } else { $null }
    $p = ($group -replace '\.', '\') + '\' + $artifact + '\' + $v + '\' + $artifact + '-' + $v
    if ($classifier) { $p += '-' + $classifier }
    $full = Join-Path $mc "libraries\$p.jar"
    if (Test-Path $full) { $cp.Add($full) }
}
$cp.Add((Join-Path $gameDir "$ver.jar"))

$natives = Join-Path $gameDir 'natives-windows-x86_64'
$vars = @{
    '${auth_player_name}'  = 'Test'
    '${version_name}'      = $ver
    '${game_directory}'    = $gameDir
    '${assets_root}'       = (Join-Path $mc 'assets')
    '${assets_index_name}' = $json.assetIndex.id
    '${auth_uuid}'         = '00000000000000000000000000000000'
    '${auth_access_token}' = '0'
    '${user_type}'         = 'legacy'
    '${version_type}'      = 'release'
    '${clientid}'          = ''
    '${auth_xuid}'         = ''
    '${classpath}'         = ($cp -join ';')
    '${natives_directory}' = $natives
    '${launcher_name}'     = 'dsh'
    '${launcher_version}'  = '1'
    '${library_directory}' = (Join-Path $mc 'libraries')
    '${classpath_separator}' = ';'
}
function Expand([string]$s) {
    foreach ($k in $vars.Keys) { $s = $s.Replace($k, [string]$vars[$k]) }
    return $s
}

function Resolve-Args($list) {
    $out = New-Object System.Collections.Generic.List[string]
    foreach ($item in $list) {
        if ($item -is [string]) { $out.Add((Expand $item)); continue }
        $allowed = $true
        foreach ($r in $item.rules) {
            if ($r.os -and $r.os.name -and $r.os.name -ne 'windows') { $allowed = $false }
            if ($r.arch -and $r.arch -ne 'x86_64') { $allowed = $false }
        }
        if ($allowed) {
            foreach ($v in $item.value) { $out.Add((Expand $v)) }
        }
    }
    return $out
}

$javaArgs = New-Object System.Collections.Generic.List[string]
foreach ($a in (Resolve-Args $json.arguments.jvm)) { $javaArgs.Add($a) }
$javaArgs.Add($json.mainClass)
foreach ($a in (Resolve-Args $json.arguments.game)) { $javaArgs.Add($a) }
$javaArgs.Insert(0, "-Xmx$Memory")

Write-Host "classpath entries: $($cp.Count)"
Write-Host "mainClass: $($json.mainClass)"
Write-Host "log: $LogFile"
$proc = Start-Process -FilePath $java -ArgumentList $javaArgs -PassThru `
    -RedirectStandardOutput $LogFile -RedirectStandardError (Join-Path $gameDir 'runtest.err.log') `
    -WorkingDirectory $gameDir
Write-Host "pid=$($proc.Id)"
$proc.Id | Set-Content (Join-Path $gameDir 'runtest.pid')
