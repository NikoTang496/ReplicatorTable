# 启动 E: 实例的 1.12.2（Forge 14.23.5.2860）用于本地验证
# 用法: pwsh -File run_client.ps1 [-Memory 3G] [-Log <path>]
param(
    [string]$Memory = '3G',
    [string]$LogFile = ''
)

$mc      = 'E:\360最后太刀\.minecraft'
$version = '1.12.2'
$jdk     = 'D:\1.7转1.12.2\port\jdk8\jdk8u512-b09\bin'
$gameDir = Join-Path $mc "versions\$version"
if ([string]::IsNullOrEmpty($LogFile)) { $LogFile = Join-Path $gameDir 'runtest.log' }

$vjson = Join-Path $gameDir "$version.json"
$data = Get-Content $vjson -Raw | ConvertFrom-Json

$cp = New-Object System.Collections.Generic.List[string]
foreach ($lib in $data.libraries) {
    $parts = $lib.name.Split(':')
    if ($parts.Count -lt 3) { continue }
    $group = $parts[0]; $artifact = $parts[1]; $ver = $parts[2]
    $classifier = if ($parts.Count -ge 4) { $parts[3] } else { $null }
    $p = ($group -replace '\.', '\') + '\' + $artifact + '\' + $ver + '\' + $artifact + '-' + $ver
    if ($classifier) { $p += '-' + $classifier }
    $full = Join-Path $mc "libraries\$p.jar"
    if (Test-Path $full) { $cp.Add($full) }
}
$cp.Add((Join-Path $gameDir "$version.jar"))

$natives = Join-Path $gameDir 'natives-windows-x86_64'
$assetIndex = if ($data.assetIndex.id) { $data.assetIndex.id } else { '1.12' }

$javaArgs = @(
    "-Xmx$Memory",
    '-XX:+UseG1GC',
    "-Djava.library.path=$natives",
    '-cp', ($cp -join ';'),
    'net.minecraft.launchwrapper.Launch',
    '--username', 'Test',
    '--version', $version,
    '--gameDir', $gameDir,
    '--assetsDir', (Join-Path $mc 'assets'),
    '--assetIndex', $assetIndex,
    '--uuid', '00000000000000000000000000000000',
    '--accessToken', '0',
    '--userType', 'legacy',
    '--tweakClass', 'net.minecraftforge.fml.common.launcher.FMLTweaker',
    '--versionType', 'Forge'
)

Write-Host "classpath entries: $($cp.Count)"
Write-Host "log: $LogFile"
$proc = Start-Process -FilePath "$jdk\java.exe" -ArgumentList $javaArgs -PassThru `
    -RedirectStandardOutput $LogFile -RedirectStandardError (Join-Path $gameDir 'runtest.err.log') `
    -WorkingDirectory $gameDir -WindowStyle Normal
Write-Host "pid=$($proc.Id)"
$proc.Id | Set-Content (Join-Path $gameDir 'runtest.pid')
