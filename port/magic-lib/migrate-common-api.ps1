param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$encoding = New-Object System.Text.UTF8Encoding($false)
$map = [ordered]@{
 'net.minecraft.Util' = 'net.minecraft.util.Util'
 'net.minecraft.world.entity.projectile.AbstractArrow' = 'net.minecraft.world.entity.projectile.arrow.AbstractArrow'
 'net.neoforged.neoforge.common.util.TriState' = 'net.minecraft.util.TriState'
 'net.minecraft.client.gui.GuiGraphics' = 'net.minecraft.client.gui.GuiGraphicsExtractor'
}
$count = 0
Get-ChildItem (Join-Path $root 'src\main\java') -Filter '*.java' -Recurse | ForEach-Object {
 $old = [IO.File]::ReadAllText($_.FullName)
 $new = $old
 foreach ($key in $map.Keys) {
   $new = [regex]::Replace($new, '\b' + [regex]::Escape($key) + '\b', $map[$key])
 }
 $new = [regex]::Replace($new, '\bGuiGraphics\b', 'GuiGraphicsExtractor')
 $new = [regex]::Replace($new, '\.isClientSide\b(?!\s*\()', '.isClientSide()')
 $new = $new.Replace('.getMinBuildHeight()', '.getMinY()')
 # getMaxY is inclusive; the old maximum build height was exclusive.
 $new = [regex]::Replace($new, '(\b\w+(?:\.\w+\(\))*)\.getMaxBuildHeight\(\)', '($1.getMaxY() + 1)')
 if ($new -cne $old) {
   [IO.File]::WriteAllText($_.FullName,$new,$encoding)
   $count++
 }
}
Write-Host "Updated $count Java files. Method bodies and Mixin descriptors still need review."
$build = Join-Path $root 'build.gradle'
$old = [IO.File]::ReadAllText($build)
if (!$old.Contains('btd-classpath-report')) {
 $old += @'

// btd-classpath-report
tasks.register('portClasspath') {
    doLast {
        def out = file('port-classpath.txt')
        out.setText(sourceSets.main.compileClasspath.files.collect { it.absolutePath }.join(System.lineSeparator()), 'UTF-8')
        println "Wrote " + out
    }
}
'@
 [IO.File]::WriteAllText($build,$old,$encoding)
}
Write-Host 'Run portClasspath to record the actual 26.4 compile dependencies.'
