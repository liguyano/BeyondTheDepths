param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$sig = & $javap -classpath $cp -public net.minecraft.world.level.block.Blocks | Out-String
if ($LASTEXITCODE -eq 0 -and $sig -match 'ColorCollection[^\r\n]*\bCONCRETE;') {
    $file = Join-Path $root 'src\main\java\org\confluence\lib\util\LibFeatureUtils.java'
    $old = [IO.File]::ReadAllText($file)
    $new = [regex]::Replace($old,'\bBlocks\.(BLUE|CYAN|GREEN|LIME|YELLOW|ORANGE|RED|WHITE)_CONCRETE\b','Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.$1)')
    [IO.File]::WriteAllText($file,$new,$utf8)
    Write-Host 'Migrated colored concrete references.'
} else { Write-Warning 'Concrete collection not confirmed; left unchanged.' }
Write-Host 'Run compileJava and then package the diagnostic files as instructed.'
