param(
    # JDK 8 的 bin 目录（含 javac.exe / jar.exe / java.exe）
    [string]$Jdk = $env:MC_JDK8,
    # 1.12.2 编译用 MCP 命名 jar（已带 Forge 补丁）
    [string]$McpJar = $env:MC_MCP_JAR,
    [string]$ForgeJar = $env:MC_FORGE_JAR,
    # 含 mcp2srg.srg / SpecialSource / client-srg.jar / forge-srg.jar 的目录
    [string]$SrgDir = $env:MC_SRG_DIR,
    # 可选依赖 jar（不传则自动找；找不到时 -NoJei 可跳过 JEI 插件）
    [string]$JeiJar = $env:MC_JEI_JAR,
    [string]$Log4jJar = $env:MC_LOG4J_JAR,
    [string]$GuavaJar = $env:MC_GUAVA_JAR,
    # 没有 JEI jar 时跳过 JEI 插件（编译范围缩小，jar 里就没有信息页）
    [switch]$NoJei,
    # 版本号；不传则从 ReplicatorTableMod.java 里读
    [string]$Version
)
$ErrorActionPreference = 'Continue'

$proj    = Split-Path -Parent $MyInvocation.MyCommand.Path
$build   = Join-Path $proj 'build'
$classes = Join-Path $build 'classes'
$dist    = Join-Path $proj 'dist'
$res     = Join-Path $proj 'src\main\resources'

if (-not $Version) {
    $modSrc = Join-Path $proj 'src\main\java\com\replicatortable\ReplicatorTableMod.java'
    if (Test-Path $modSrc) {
        $m = Select-String -Path $modSrc -Pattern 'VERSION\s*=\s*"([^"]+)"' | Select-Object -First 1
        if ($m) { $Version = $m.Matches[0].Groups[1].Value }
    }
}
if (-not $Version) { $Version = '0.0.0' }

function Fail($msg) {
    Write-Host ''
    Write-Host "构建中止：$msg" -ForegroundColor Red
    Write-Host '可用参数（或对应环境变量）：'
    Write-Host '  -Jdk      <path>   JDK 8 的 bin 目录            (MC_JDK8)'
    Write-Host '  -McpJar   <path>   client-compat-mcp.jar       (MC_MCP_JAR)'
    Write-Host '  -ForgeJar <path>   forge-mcp2.jar              (MC_FORGE_JAR)'
    Write-Host '  -SrgDir   <path>   含 mcp2srg.srg 等文件的目录  (MC_SRG_DIR)'
    Write-Host '  -JeiJar   <path>   1.12.2 的 JEI jar           (MC_JEI_JAR)'
    Write-Host '  -Log4jJar / -GuavaJar  编译期依赖'
    Write-Host '说明见 docs/BUILD.md'
    exit 1
}

# --- 参数缺省时尝试在常见位置查找 ---
if (-not $Jdk) {
    $cands = @(
        $env:JAVA_HOME,
        'C:\Program Files\Java\jdk1.8.0_211',
        'C:\Program Files\Java\jre1.8.0_211'
    ) | Where-Object { $_ }
    foreach ($c in $cands) {
        if (Test-Path (Join-Path $c 'bin\javac.exe')) { $Jdk = Join-Path $c 'bin'; break }
    }
}
if (-not $Jdk -or -not (Test-Path (Join-Path $Jdk 'javac.exe'))) { Fail '找不到 JDK 8（需要 javac.exe）' }

if (-not $McpJar)   { Fail '未指定 MCP 命名客户端 jar（-McpJar）' }
if (-not $ForgeJar) { Fail '未指定 Forge 命名 jar（-ForgeJar）' }
if (-not $SrgDir)   { Fail '未指定映射/重映射工具目录（-SrgDir）' }
foreach ($f in @($McpJar, $ForgeJar,
                 (Join-Path $SrgDir 'mcp2srg.srg'),
                 (Join-Path $SrgDir 'SpecialSource-1.11.0-shaded.jar'),
                 (Join-Path $SrgDir 'client-srg.jar'),
                 (Join-Path $SrgDir 'forge-srg.jar'))) {
    if (-not (Test-Path $f)) { Fail "缺少文件：$f" }
}

if (-not $JeiJar) {
    $hit = Get-ChildItem -Path (Split-Path -Parent $proj) -Recurse -Filter '1.12.2-jei_*.jar' -ErrorAction SilentlyContinue |
           Select-Object -First 1
    if ($hit) { $JeiJar = $hit.FullName }
}
if (-not $NoJei -and (-not $JeiJar -or -not (Test-Path $JeiJar))) {
    Write-Host '未找到 JEI jar，自动跳过 JEI 插件（传 -JeiJar 可启用）' -ForegroundColor Yellow
    $NoJei = $true
}
if (-not $Log4jJar) {
    $hit = Get-ChildItem -Path (Split-Path -Parent $proj) -Recurse -Filter 'log4j-api-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($hit) { $Log4jJar = $hit.FullName }
}
if (-not $GuavaJar) {
    $hit = Get-ChildItem -Path (Split-Path -Parent $proj) -Recurse -Filter 'guava-2*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($hit) { $GuavaJar = $hit.FullName }
}

$cpParts = @($McpJar, $ForgeJar)
foreach ($j in @($JeiJar, $Log4jJar, $GuavaJar)) { if ($j -and (Test-Path $j)) { $cpParts += $j } }
$cp = $cpParts -join ';'

Write-Host "JDK      : $Jdk"
Write-Host "MCP jar  : $McpJar"
Write-Host "Forge jar: $ForgeJar"
Write-Host "重映射   : $SrgDir"
Write-Host "JEI      : $(if ($NoJei) { '（跳过）' } else { $JeiJar })"

Write-Host '== clean =='
Remove-Item $classes, $dist -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $classes, $dist | Out-Null

Write-Host '== javac =='
$files = @(Get-ChildItem (Join-Path $proj 'src\main\java') -Recurse -Filter *.java |
           Where-Object { -not ($NoJei -and $_.FullName -match '\\jei\\') } |
           ForEach-Object { $_.FullName })
$javacArgs = @('-encoding', 'UTF-8', '-source', '1.8', '-target', '1.8', '-nowarn', '-Xmaxerrs', '200',
               '-cp', $cp, '-d', $classes) + $files
& "$Jdk\javac.exe" @javacArgs *> (Join-Path $build 'compile.log')
if ($LASTEXITCODE -ne 0) {
    Get-Content (Join-Path $build 'compile.log') -Encoding utf8 | Select-Object -Last 40
    throw 'javac failed'
}
Write-Host '   javac ok'

Write-Host '== jar (mcp) =='
Push-Location $classes
& "$Jdk\jar.exe" cf (Join-Path $build 'raw.jar') .
Pop-Location

Write-Host '== mcp -> srg =='
$mapFile = Join-Path $build 'remap.srg'
$merged = [System.IO.File]::ReadAllText((Join-Path $SrgDir 'mcp2srg.srg'), [System.Text.Encoding]::UTF8) +
          [System.IO.File]::ReadAllText((Join-Path $proj 'lib\extra.srg'), [System.Text.Encoding]::UTF8)
[System.IO.File]::WriteAllText($mapFile, $merged, (New-Object System.Text.UTF8Encoding($false)))
& "$Jdk\java.exe" -cp "$(Join-Path $SrgDir 'SpecialSource-1.11.0-shaded.jar');$(Join-Path $SrgDir 'client-srg.jar');$(Join-Path $SrgDir 'forge-srg.jar')" `
    net.md_5.specialsource.SpecialSource `
    -i (Join-Path $build 'raw.jar') -o (Join-Path $build 'srg.jar') -m $mapFile *> (Join-Path $build 'remap.log')
if ($LASTEXITCODE -ne 0) { throw 'specialsource failed' }
Write-Host '   remap ok'

Write-Host '== package =='
$stage = Join-Path $build 'stage'
New-Item -ItemType Directory -Force $stage | Out-Null
Push-Location $stage
& "$Jdk\jar.exe" xf (Join-Path $build 'srg.jar')
Pop-Location
Copy-Item (Join-Path $res '*') $stage -Recurse -Force

$version = $Version
$jarName = "ReplicatorTable-1.12.2-$version.jar"
Push-Location $stage
$manifest = Join-Path $stage 'META-INF\MANIFEST.MF'
$mf = @(
    'Manifest-Version: 1.0',
    "Specification-Title: ReplicatorTable",
    "Specification-Version: $version",
    'Specification-Vendor: ReplicatorTable Authors',
    'Implementation-Title: ReplicatorTable',
    "Implementation-Version: $version",
    'Implementation-Vendor: ReplicatorTable Authors',
    ''
) -join "`r`n"
[System.IO.File]::WriteAllText($manifest, $mf, (New-Object System.Text.UTF8Encoding($false)))
& "$Jdk\jar.exe" cfm (Join-Path $dist $jarName) $manifest .
Pop-Location

Get-Item (Join-Path $dist $jarName) | Select-Object FullName, @{ n = 'KB'; e = { [math]::Round($_.Length / 1KB, 1) } }
