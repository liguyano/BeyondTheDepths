param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
Get-ChildItem (Join-Path $src 'common\block') -Filter 'HorizontalDirectionalWith*PartBlock.java' | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old.Replace('import com.mojang.serialization.MapCodec;', 'import net.minecraft.server.level.ServerLevel;')
    $new = [regex]::Replace($new,'(?m)^    public static final MapCodec<[^>]+> CODEC = simpleCodec\([^\r\n]+\);\r?\n','')
    $new = [regex]::Replace($new,'(?m)^    @Override\r?\n    protected MapCodec<[^\r\n]+\r?\n        return CODEC;\r?\n    }\r?\n','')
    $new = $new.Replace('super(properties);','super(properties.pushReaction(PushReaction.IMMOVEABLE));')
    $new = [regex]::Replace($new,'(?m)^    @Override\r?\n    public @Nullable PushReaction getPistonPushReaction\(BlockState state\) \{\r?\n        return PushReaction.BLOCK;\r?\n    }\r?\n','')
    $new = [regex]::Replace($new,'public void onRemove\(BlockState (\w+), Level (\w+), BlockPos (\w+), BlockState (\w+), boolean (\w+)\) \{\s*super\.onRemove\(\1, \2, \3, \4, \5\);',{
        param($m)
        $state = $m.Groups[1].Value
        $level = $m.Groups[2].Value
        $pos = $m.Groups[3].Value
        $piston = $m.Groups[5].Value
        return "protected void affectNeighborsAfterRemoval(BlockState $state, ServerLevel $level, BlockPos $pos, boolean $piston) {"+[Environment]::NewLine+"        super.affectNeighborsAfterRemoval($state, $level, $pos, $piston);"+[Environment]::NewLine+"        if ($level.getBlockState($pos).is(this)) return;"
    })
    $new = [regex]::Replace($new,'(?m)^        if \(newState\.getBlock\(\) instanceof HorizontalDirectionalWith\w+PartBlock\) return;\r?\n','')
    $new = [regex]::Replace($new,'(?m)^(\s*)(\w+)\.destroyBlock\((pos\.relative\([^\r\n]+\)|relative), false\);',{
        param($m)
        $indent = $m.Groups[1].Value
        $level = $m.Groups[2].Value
        $pos = $m.Groups[3].Value
        return "$indent"+"if ($level.getBlockState($pos).is(this)) $level.destroyBlock($pos, false);"
    })
    $new = $new.Replace('(part, posO) -> level.destroyBlock(posO, false)', '(part, posO) -> { if (level.getBlockState(posO).is(this) && level.getBlockState(posO).getValue(PART) == part && level.getBlockState(posO).getValue(FACING) == facing) level.destroyBlock(posO, false); }')
    if ($new -cne $old) { [IO.File]::WriteAllText($_.FullName,$new,$utf8); Write-Host "Updated $($_.Name)" }
}
$file = Join-Path $src 'common\recipe\EnvironmentLevelAccess.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('RegistryCodecs.homogeneousList(', 'RegistryCodecs.holderSet(').Replace('holder.getKey().location()', 'holder.unwrapKey().orElseThrow().location()')
[IO.File]::WriteAllText($file,$new,$utf8)
$file = Join-Path $src 'util\LibEntityUtils.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('player.server.isSingleplayerOwner(player.getGameProfile())','player.level().getServer().isSingleplayerOwner(new net.minecraft.server.players.NameAndId(player.getGameProfile()))')
[IO.File]::WriteAllText($file,$new,$utf8)
Write-Host 'Migrated seven multipart block classes, holder set codecs and owner identity.'
Write-Host 'The new removal hook and same-block guards require in-game tests for every part, adjacent structures, replacement, pistons and drops.'
Write-Host 'Private StatePropertiesPredicate tooltip internals and biome chunk persistence still need migration; no matching rules removed.'
