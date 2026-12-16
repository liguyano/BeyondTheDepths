param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$cp = Join-Path $root 'port-classpath.txt'
if (!(Test-Path $cp)) { throw 'Run portClasspath first' }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$index = @{}
$all = New-Object 'System.Collections.Generic.HashSet[string]'
foreach ($path in (Get-Content $cp)) {
    if (!(Test-Path -LiteralPath $path -PathType Leaf) -or $path -notmatch '\.jar$') { continue }
    $zip = [IO.Compression.ZipFile]::OpenRead($path)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -notmatch '^(net/minecraft/|net/neoforged/|com/geckolib/|com/mojang/blaze3d/).+\.class$' -or $entry.FullName.Contains('$')) { continue }
            $fq = $entry.FullName.Substring(0,$entry.FullName.Length-6).Replace('/','.')
            if (!$all.Add($fq)) { continue }
            $name = ($fq -split '\.')[-1]
            if (!$index.ContainsKey($name)) { $index[$name] = @() }
            $index[$name] += $fq
        }
    } finally { $zip.Dispose() }
}
$allowed = @('PlayerModel','PlayerRenderer','ItemRenderer','RenderType','WaterAnimal','Minecart','ConfiguredFeature','StatePropertiesPredicate','ItemTagsProvider','BlockAndTintGetter','LightTexture','BlockModelShaper','RegistryCodecs','Tuple','TriState','AbstractArrow','Util','MultiBufferSource','INBTSerializable','FluidType','ItemStackHandler')
$report = New-Object 'System.Collections.Generic.HashSet[string]'
$count = 0
Get-ChildItem $src -Filter '*.java' -Recurse | ForEach-Object {
    $file = $_
    $old = [IO.File]::ReadAllText($file.FullName)
    $new = [regex]::Replace($old, '(?m)^([ \t]*import\s+)((?:net\.minecraft|net\.neoforged)\.[\w.]+);', {
        param($m)
        $fq = $m.Groups[2].Value
        if ($all.Contains($fq)) { return $m.Value }
        $name = ($fq -split '\.')[-1]
        if ($allowed -notcontains $name) { return $m.Value }
        $prefix = if ($fq.StartsWith('net.minecraft.')) { 'net.minecraft.' } else { 'net.neoforged.' }
        $matches = @($index[$name] | Where-Object { $_ -and $_.StartsWith($prefix) })
        if ($matches.Count -eq 1) {
            [void]$report.Add("$fq -> $($matches[0])")
            return $m.Groups[1].Value + $matches[0] + ';'
        }
        return $m.Value
    })
    if ($all.Contains('com.geckolib.animation.object.LoopType') -and $new.Contains('Animation.LoopType') -and $new -match 'import com\.geckolib\.cache\.animation\.Animation;') {
        $new = $new.Replace('Animation.LoopType','LoopType')
        if (!$new.Contains('import com.geckolib.animation.object.LoopType;')) {
            $new = $new.Replace('import com.geckolib.cache.animation.Animation;', "import com.geckolib.cache.animation.Animation;`nimport com.geckolib.animation.object.LoopType;")
        }
    }
    switch ($file.Name) {
        'PlayerAnimationState.java' { $new = [regex]::Replace($new,'\bip\.(xRot|yRot|zRot|x|y|z)\b(?!\s*\()','ip.$1()') }
        'LibGameEvents.java' { $new = $new.Replace('DynamicBiomeUtils.markLoaded(level, pos.x, pos.z)','DynamicBiomeUtils.markLoaded(level, pos.x(), pos.z())') }
        'DynamicBiomeUtils.java' { $new = [regex]::Replace($new,'chunk\.getPos\(\)\.([xz])\b(?!\s*\()','chunk.getPos().$1()') }
        'NaturalSpawnerUtils.java' { $new = $new.Replace('pos.x - maxDataDistance','pos.x() - maxDataDistance').Replace('pos.x + maxDataDistance','pos.x() + maxDataDistance').Replace('pos.z - maxDataDistance','pos.z() - maxDataDistance').Replace('pos.z + maxDataDistance','pos.z() + maxDataDistance').Replace('Math.abs(i - pos.x)','Math.abs(i - pos.x())').Replace('Math.abs(j - pos.z)','Math.abs(j - pos.z())') }
        'LibFeatureUtils.java' { $new = $new.Replace('Math.abs(chunkpos.x - i)','Math.abs(chunkpos.x() - i)').Replace('Math.abs(chunkpos.z - j)','Math.abs(chunkpos.z() - j)') }
        'LibUtils.java' { $new = $new.Replace('getChunkIfLoaded(level.getChunkSource(), chunkPos.x, chunkPos.z)','getChunkIfLoaded(level.getChunkSource(), chunkPos.x(), chunkPos.z())') }
    }
    if ($new -cne $old) {
        [IO.File]::WriteAllText($file.FullName,$new,$utf8)
        $count++
    }
}
$report | Sort-Object | Set-Content (Join-Path $root 'port-import-migrations.txt') -Encoding UTF8
$all | Sort-Object | Set-Content (Join-Path $root 'port-api-classes.txt') -Encoding UTF8
Write-Host "Updated $count Java files. Class index and import report written."
Write-Host 'Imports are candidate relocations only; compile and semantic review required. No removed API is stubbed.'
