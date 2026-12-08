# ReplicatorTable 1.12.2 构建脚本
# 用法: pwsh -File build.ps1   （或 Windows PowerShell 5.1，文件已带 BOM）
$ErrorActionPreference = 'Continue'

$proj  = Split-Path -Parent $MyInvocation.MyCommand.Path
$jdk   = 'D:\1.7转1.12.2\port\jdk8\jdk8u512-b09\bin'
$port  = 'D:\1.7转1.12.2\port'
$jei   = 'E:\360最后太刀\.minecraft\versions\1.12.2\mods\1.12.2-jei_4.13.1.225.jar'
$log4j = 'D:\mc\libraries\org\apache\logging\log4j\log4j-api\2.15.0\log4j-api-2.15.0.jar'
$guava = 'D:\mc\libraries\com\google\guava\guava\21.0\guava-21.0.jar'

$cp      = "D:\mcport\client-compat-mcp.jar;D:\mcport\forge-mcp2.jar;$jei;$log4j;$guava"
$build   = Join-Path $proj 'build'
$classes = Join-Path $build 'classes'
$dist    = Join-Path $proj 'dist'
$jarName = 'ReplicatorTable-1.12.2-0.1.2.jar'

Write-Host '== clean =='
Remove-Item $classes, $dist -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $classes, $dist | Out-Null

Write-Host '== javac =='
$files = @(Get-ChildItem (Join-Path $proj 'src\main\java') -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$javacArgs = @('-encoding', 'UTF-8', '-source', '1.8', '-target', '1.8', '-nowarn', '-Xmaxerrs', '200',
               '-cp', $cp, '-d', $classes) + $files
& "$jdk\javac.exe" @javacArgs *> (Join-Path $build 'compile.log')
if ($LASTEXITCODE -ne 0) {
    Get-Content (Join-Path $build 'compile.log') -Encoding utf8 | Select-Object -Last 40
    throw 'javac failed'
}
Write-Host '   javac ok'

Write-Host '== jar (mcp) =='
Push-Location $classes
& "$jdk\jar.exe" cf (Join-Path $build 'raw.jar') .
Pop-Location

Write-Host '== mcp -> srg =='
$mapFile = Join-Path $build 'remap.srg'
$merged = [System.IO.File]::ReadAllText("$port\mcp2srg.srg", [System.Text.Encoding]::UTF8) +
          [System.IO.File]::ReadAllText((Join-Path $proj 'lib\extra.srg'), [System.Text.Encoding]::UTF8)
[System.IO.File]::WriteAllText($mapFile, $merged, (New-Object System.Text.UTF8Encoding($false)))
& "$jdk\java.exe" -cp "$port\SpecialSource-1.11.0-shaded.jar;$port\client-srg.jar;$port\forge-srg.jar" `
    net.md_5.specialsource.SpecialSource `
    -i (Join-Path $build 'raw.jar') -o (Join-Path $build 'srg.jar') -m $mapFile *> (Join-Path $build 'remap.log')
if ($LASTEXITCODE -ne 0) { throw 'specialsource failed' }
Write-Host '   remap ok'

Write-Host '== package =='
$stage = Join-Path $build 'stage'
New-Item -ItemType Directory -Force $stage | Out-Null
Push-Location $stage
& "$jdk\jar.exe" xf (Join-Path $build 'srg.jar')
Pop-Location
Copy-Item (Join-Path $proj 'src\main\resources\*') $stage -Recurse -Force
Push-Location $stage
$manifest = Join-Path $stage 'META-INF\MANIFEST.MF'
$mf = @(
    'Manifest-Version: 1.0',
    'Specification-Title: ReplicatorTable',
    'Specification-Version: 0.1.2',
    'Specification-Vendor: ReplicatorTable Authors',
    'Implementation-Title: ReplicatorTable',
    'Implementation-Version: 0.1.2',
    'Implementation-Vendor: ReplicatorTable Authors',
    ''
) -join "`r`n"
[System.IO.File]::WriteAllText($manifest, $mf, (New-Object System.Text.UTF8Encoding($false)))
& "$jdk\jar.exe" cfm (Join-Path $dist $jarName) $manifest .
Pop-Location

Get-Item (Join-Path $dist $jarName) | Select-Object FullName, @{ n = 'KB'; e = { [math]::Round($_.Length / 1KB, 1) } }
