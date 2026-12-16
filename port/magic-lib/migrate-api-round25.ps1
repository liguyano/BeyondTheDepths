param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
function Update-Source([string]$relative, [scriptblock]$transform) {
    $file = Join-Path $src $relative
    $old = [IO.File]::ReadAllText($file)
    $new = & $transform $old
    if ($new -cne $old) {
        [IO.File]::WriteAllText($file,$new,$utf8)
        Write-Host "Updated $relative"
    }
}
Update-Source 'util\LibUtils.java' {
    param($s)
    $s.Replace('FMLEnvironment.production','FMLEnvironment.isProduction()').Replace('FMLEnvironment.dist','FMLEnvironment.getDist()')
}
Update-Source 'common\recipe\AbstractAmountRecipe.java' {
    param($s)
    [regex]::Replace($s,'(?m)^    @Override\r?\n(?=    public (?:final ItemStack (?:getResultItem|assemble)\(|boolean canCraftInDimensions\(|NonNullList<Ingredient> getIngredients\(|abstract String getGroup\(|abstract ItemStack getToastSymbol\())','')
}
Update-Source 'common\recipe\EnvironmentLevelAccess.java' {
    param($s)
    # Use the public predicate codec rather than private implementation records.
    $pattern = '(?s)                for \(StatePropertiesPredicate\.PropertyMatcher property : predicate\.properties\(\)\) \{.*?                    list\.add\(Component\.translatable\("jei\.tooltip\.environment\.block\.predicates\.property", s\)\.withStyle\(ChatFormatting\.DARK_GRAY\)\);\s*\}'
    $replacement = @'
                var encoded = StatePropertiesPredicate.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, predicate).getOrThrow();
                for (var entry : encoded.getAsJsonObject().entrySet()) {
                    var value = entry.getValue();
                    String s = entry.getKey() + "=";
                    if (value.isJsonPrimitive()) {
                        s += value.getAsString();
                    } else if (value.isJsonObject()) {
                        var range = value.getAsJsonObject();
                        s += range.has("min") ? "[" + range.get("min").getAsString() : "(";
                        s += ", ";
                        s += range.has("max") ? range.get("max").getAsString() + "]" : ")";
                    } else {
                        s += value;
                    }
                    list.add(Component.translatable("jei.tooltip.environment.block.predicates.property", s).withStyle(ChatFormatting.DARK_GRAY));
                }
'@
    [regex]::Replace($s,$pattern,$replacement)
}
Update-Source 'common\worldgen\structure\GridPiece.java' {
    param($s)
    $s.Replace('fluidTickPaletteIndex = tag.getInt("FluidTickPaletteIndex");','fluidTickPaletteIndex = tag.getInt("FluidTickPaletteIndex").orElse(-1);').Replace('this.startPos = new ChunkPos(tag.getLong("StartPos"));','long packedStart = tag.getLong("StartPos").orElseThrow();'+[Environment]::NewLine+'        this.startPos = new ChunkPos((int) packedStart, (int) (packedStart >>> 32));').Replace('startPos.toLong()','(Integer.toUnsignedLong(startPos.x()) | ((long) startPos.z() << 32))').Replace('new ChunkPos(blockPos)','new ChunkPos(blockPos.getX() >> 4, blockPos.getZ() >> 4)')
}
Update-Source 'util\LibEntityUtils.java' {
    param($s)
    $s.Replace('neutralMob.isAngryAt(player)','player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && neutralMob.isAngryAt(player, serverLevel)').Replace('neutralMob.isAngryAt(owner)','owner.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && neutralMob.isAngryAt(owner, serverLevel)')
}
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$names = @('ResourceKey','Recipe','RecipeType','RecipeProvider','Ingredient','DataComponentIngredient','SlotDisplay','ChunkPos','Feature','Registries','LootItemConditionTypes','LivingDamageEvent','MobEffect','MobEffectInstance','HolderSet','Registry','StatePropertiesPredicate','BiomeResolver','NoiseBiomeResolver')
$classes = @($index | Where-Object { $names -contains ($_ -split '\.')[-1] })
$classes += 'net.minecraft.world.level.storage.loot.predicates.LootItemCondition$ConstantConditionEvaluationContext','net.minecraft.world.item.crafting.display.SlotDisplay$ItemStackSlotDisplay','net.minecraft.world.item.crafting.display.SlotDisplay$Composite','net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post'
$out = Join-Path $root 'port-api-recipe-world.txt'
[IO.File]::WriteAllText($out,'',$utf8)
foreach ($fq in ($classes | Sort-Object -Unique)) {
    [IO.File]::AppendAllText($out,"===== $fq ====="+[Environment]::NewLine,$utf8)
    $prior = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $sig = (& $javap -classpath $cp -p $fq 2>&1 | Out-String)
        [IO.File]::AppendAllText($out,$sig+[Environment]::NewLine,$utf8)
        if ($fq -eq 'net.minecraft.resources.ResourceKey' -and $sig -match 'public net\.minecraft\.resources\.Identifier identifier\(\);') {
            Update-Source 'common\recipe\EnvironmentLevelAccess.java' { param($s) $s.Replace('holder.unwrapKey().orElseThrow().location()','holder.unwrapKey().orElseThrow().identifier()') }
        }
    } finally { $ErrorActionPreference = $prior }
}
Write-Host "Exported recipe and world signatures ($((Get-Item $out).Length) bytes)."
Write-Host 'Legacy recipe methods retained as public compatibility methods. Feature placement and AmountIngredient empty semantics remain unresolved.'
Write-Host 'Test predicate tooltip formatting, chunk coordinate save roundtrip and neutral mob checks before release.'
