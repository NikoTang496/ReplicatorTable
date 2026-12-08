# 审计重映射结果：找出 jar 里仍带 MCP 名字（未映射到 SRG）的 net.minecraft 成员引用
# 这些引用在 1.12.2 运行时会导致 NoSuchMethodError / NoSuchFieldError
param(
    [string]$Jar = 'D:\1.7转1.12.2\复制台\1.12.2\dist\ReplicatorTable-1.12.2-0.1.0.jar',
    [string]$Jdk = 'D:\1.7转1.12.2\port\jdk8\jdk8u512-b09\bin'
)

$tmp = Join-Path $env:TEMP ('remapaudit_' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $tmp | Out-Null
& "$Jdk\jar.exe" xf $Jar -C 2>$null
Push-Location $tmp
& "$Jdk\jar.exe" xf $Jar
Pop-Location

$classes = Get-ChildItem $tmp -Recurse -Filter *.class | Where-Object { $_.FullName -like '*com\replicatortable*' }
$bad = New-Object System.Collections.Generic.List[string]

foreach ($c in $classes) {
    $clsName = $c.FullName.Substring($tmp.Length + 1) -replace '\\', '.' -replace '\.class$', ''
    $dump = & "$Jdk\javap.exe" -c -p -cp $tmp $clsName 2>&1 | Out-String
    foreach ($m in [regex]::Matches($dump, '//\s+(?:Method|InterfaceMethod)\s+(net/minecraft/[\w/$]+)\.([\w$<>]+):')) {
        $owner = $m.Groups[1].Value
        $name = $m.Groups[2].Value
        if ($name -like 'func_*' -or $name -like '<*') { continue }
        # 白名单：枚举常量、Forge 补丁/接口方法、java.lang 覆写（运行时同名存在）
        if ($owner -like '*EnumFacing' -or $owner -like '*SoundCategory' -or $owner -like '*EnumParticleTypes') { continue }
        if ($name -in @('getRegistryName','setRegistryName','openGui','getNextID','getEntityData','toString','hashCode','equals','getExtendedProperties')) { continue }
        $bad.Add("$clsName  ->  $owner.$name")
    }
    foreach ($m in [regex]::Matches($dump, '//\s+Field\s+(net/minecraft/[\w/$]+)\.([\w$]+):')) {
        $owner = $m.Groups[1].Value
        $name = $m.Groups[2].Value
        if ($name -like 'field_*') { continue }
        $bad.Add("$clsName  ->  $owner.$name  (field)")
    }
}

# ---- 第二遍：本模组类为 owner 的继承成员访问 ----
$selfBad = New-Object System.Collections.Generic.List[string]
foreach ($c in $classes) {
    $clsName = $c.FullName.Substring($tmp.Length + 1) -replace '\\\\', '.' -replace '\\.class$', ''
    $head = & "$Jdk\javap.exe" -p -cp $tmp $clsName 2>&1 | Out-String
    $declared = @()
    foreach ($m in [regex]::Matches($head, '(?m)^\s+(?:[\w\.\$\[\]<>,]+)\s+(\w+)\s*\(')) { $declared += $m.Groups[1].Value }
    foreach ($m in [regex]::Matches($head, '(?m)^\s+(?:[\w\.\$\[\]<>,]+)\s+(\w+)\s*;')) { $declared += $m.Groups[1].Value }
    $dump = & "$Jdk\javap.exe" -c -p -cp $tmp $clsName 2>&1 | Out-String
    $ownerPath = 'com/replicatortable/' + (($clsName -replace '^com\.replicatortable\.', '') -replace '\.', '/')
    foreach ($m in [regex]::Matches($dump, '//\s+(?:Method|InterfaceMethod)\s+(' + [regex]::Escape($ownerPath) + ')\.([\w$<>]+):')) {
        $name = $m.Groups[2].Value
        if ($name -like '<*') { continue }
        if ($declared -notcontains $name) { $selfBad.Add("$clsName  ->  this.$name()  (继承方法未映射)") }
    }
    foreach ($m in [regex]::Matches($dump, '//\s+Field\s+(' + [regex]::Escape($ownerPath) + ')\.([\w$]+):')) {
        $name = $m.Groups[2].Value
        if ($declared -notcontains $name) { $selfBad.Add("$clsName  ->  this.$name  (继承字段未映射)") }
    }
}
$selfUnique = $selfBad | Sort-Object -Unique
if ($selfUnique.Count -eq 0) { Write-Host 'OK: 没有本类 owner 的继承成员引用' }
else { Write-Host ("发现 " + $selfUnique.Count + " 处继承成员引用（需用 super./强转）:"); $selfUnique | ForEach-Object { Write-Host "  $_" } }

$unique = $bad | Sort-Object -Unique
if ($unique.Count -eq 0) {
    Write-Host 'OK: 没有残留的 MCP 名字引用'
} else {
    Write-Host ("发现 " + $unique.Count + " 处未映射引用：")
    $unique | ForEach-Object { Write-Host "  $_" }
}
