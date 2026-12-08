# 通过 Modrinth API 创建项目并上传两个版本
# 用法：powershell -ExecutionPolicy Bypass -File tools/publish_modrinth.ps1 -Token <PAT>
param(
    [Parameter(Mandatory = $true)][string]$Token,
    [string]$Slug    = 'replicator-table',
    [string]$Title   = 'Replicator Table',
    [string]$Version = '0.1.2',
    [string]$Jar1122 = '',
    [string]$Jar1201 = '',
    [string]$Icon    = '',
    [string]$Changelog = ''
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
if (-not $Jar1122) { $Jar1122 = Join-Path $root "release\ReplicatorTable-1.12.2-$Version.jar" }
if (-not $Jar1201) { $Jar1201 = Join-Path $root "release\ReplicatorTable-1.20.1-$Version.jar" }
if (-not $Icon)    { $Icon    = Join-Path $root 'release\branding\icon_512.png' }
foreach ($f in @($Jar1122, $Jar1201, $Icon)) { if (-not (Test-Path $f)) { throw "缺少文件: $f" } }
if (-not $Changelog) {
    $Changelog = 'MIT 许可证与 LICENSE 随包；512x512 图标与 1200x400 头图；按版本区分的方块贴图；移除调试日志；补全 MANIFEST。'
}

$api = 'https://api.modrinth.com/v2'
$ua = 'ReplicatorTable-Publisher/1.0 (github.com/NikoTang496/ReplicatorTable)'
$tmp = Join-Path $env:TEMP ('mr_' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $tmp | Out-Null

$summary = '放入样机、消耗经验等级，复制出一件完全相同的物品（NBT 完整保留）。支持 Forge 1.12.2 与 1.20.1。'

$bodyLines = @(
    '# 复制台 / Replicator Table',
    '',
    '有些东西来之不易，但为了继续合成或集齐收藏，又得反复去刷同一件。复制台给这条路加了一个出口：**把已经拿到的东西放进去，付经验，拿一份一模一样的复制品。**',
    '',
    '## 怎么用',
    '',
    '1. 放下复制台，右键打开界面（铁砧式布局）。',
    '2. 左槽放想复制的物品，右槽会先显示一份灰色预览。',
    '3. 点中间的箭头，支付 **30 级经验**，取走复制品。',
    '4. 左槽的样机不会被消耗；取走成品后才能继续复制。',
    '5. 关闭界面时槽内物品退回背包，背包满了掉在脚边。支持 Shift+左键搬运。',
    '',
    '## 复制的是完整数据',
    '',
    '不是长得像，而是 `ItemStack` 级别的一致：NBT、耐久、附魔、自定义名称、模组自定义数据全部保留。对拔刀剑这类用 NBT 区分刀种的模组尤其重要——复制品不会变成另一把刀。',
    '',
    '## 配方',
    '',
    '```',
    '钻石    钻石    钻石',
    '工作台  下界之星  工作台',
    '铁块    黑曜石   铁块',
    '```',
    '',
    '## 版本',
    '',
    '| Minecraft | 加载器 |',
    '|---|---|',
    '| 1.12.2 | Forge 14.23.5.2860 |',
    '| 1.20.1 | Forge 47.4.29 |',
    '',
    'JEI 可选：装了可以在物品浏览器里看到配方和一段功能说明。',
    '',
    '## 配置',
    '',
    '默认 30 级经验一次。配置文件可选开启：同物品逐次涨价、复制次数上限、物品黑名单、声音/粒子/灰色预览开关。启动时会把配置位置与每项作用写进日志。',
    '',
    '## 许可证',
    '',
    'MIT。'
)
$body = $bodyLines -join "`n"

function Write-Json($obj, [string]$path) {
    $json = ($obj | ConvertTo-Json -Depth 8 -Compress)
    [System.IO.File]::WriteAllText($path, $json, (New-Object System.Text.UTF8Encoding($false)))
    return $path
}

Write-Host '== 创建项目（含两个初始版本）=='
function New-VersionPayload([string]$mc, [string]$part) {
    return @{
        name           = "ReplicatorTable $Version ($mc)"
        version_number = "$Version-$mc"
        changelog      = $Changelog
        dependencies   = @()
        game_versions  = @($mc)
        version_type   = 'release'
        loaders        = @('forge')
        file_parts     = @($part)
        primary_file   = $part
        featured       = $true
    }
}
$projectJson = Write-Json @{
    slug             = $Slug
    title            = $Title
    description      = $summary
    body             = $body
    categories       = @('utility', 'game-mechanics', 'storage')
    client_side      = 'required'
    server_side      = 'required'
    project_type     = 'mod'
    license_id       = 'MIT'
    is_draft         = $true
    initial_versions = @(
        (New-VersionPayload '1.12.2' 'f1122'),
        (New-VersionPayload '1.20.1' 'f1201')
    )
} (Join-Path $tmp 'project.json')

$out = & curl.exe -sS --max-time 180 -X POST "$api/project" `
    -H "Authorization: $Token" -H "User-Agent: $ua" `
    -F "data=<$projectJson;type=application/json" `
    -F "f1122=@$Jar1122;type=application/java-archive" `
    -F "f1201=@$Jar1201;type=application/java-archive" `
    -F "icon=@$Icon;type=image/png" 2>&1
$project = ($out -join '') | ConvertFrom-Json
if (-not $project.id) {
    Write-Host ($out -join '')
    throw '创建项目失败'
}
Write-Host ('   已创建: ' + $project.slug + '  id=' + $project.id)
Write-Host ('   版本数: ' + @($project.versions).Count)
$projectId = $project.id

function Publish-Version([string]$mc, [string]$jar) {
    Write-Host "== 上传版本 $mc =="
    $jsonPath = Write-Json @{
        name           = "ReplicatorTable $Version ($mc)"
        version_number = "$Version-$mc"
        changelog      = $Changelog
        dependencies   = @()
        game_versions  = @($mc)
        version_type   = 'release'
        loaders        = @('forge')
        project_id     = $projectId
        file_parts     = @('file')
        primary_file   = 'file'
        featured       = $true
    } (Join-Path $tmp "version_$mc.json")

    $out = & curl.exe -sS --max-time 180 -X POST "$api/version" `
        -H "Authorization: $Token" -H "User-Agent: $ua" `
        -F "data=<$jsonPath;type=application/json" `
        -F "file=@$jar;type=application/java-archive" 2>&1
    $v = ($out -join '') | ConvertFrom-Json
    if ($v.id) {
        Write-Host ('   已发布: ' + $v.version_number + '  id=' + $v.id)
    } else {
        Write-Host ($out -join '')
        throw "上传 $mc 版本失败"
    }
}

# 项目创建时已带上两个初始版本；如需补传新版本，取消下面两行注释
# Publish-Version '1.12.2' $Jar1122
# Publish-Version '1.20.1' $Jar1201

Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
Write-Host ''
Write-Host "完成: https://modrinth.com/mod/$Slug"
