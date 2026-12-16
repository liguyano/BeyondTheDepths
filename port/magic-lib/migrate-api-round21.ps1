param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$recipe = Join-Path $src 'common\recipe'
$helper = Join-Path $recipe 'LibRecipeCodecs.java'
if (!(Test-Path $helper)) {
    [IO.File]::WriteAllText($helper,@'
package org.confluence.lib.common.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class LibRecipeCodecs {
    private LibRecipeCodecs() {}

    public static final Codec<Ingredient> NONEMPTY_INGREDIENT =
            Ingredient.CODEC.flatXmap(LibRecipeCodecs::checkIngredient, LibRecipeCodecs::checkIngredient);

    public static final Codec<ItemStack> NONEMPTY_RESULT =
            ItemStack.CODEC.flatXmap(LibRecipeCodecs::checkResult, LibRecipeCodecs::checkResult);

    private static DataResult<Ingredient> checkIngredient(Ingredient ingredient) {
        return ingredient.isEmpty() ? DataResult.error(() -> "Empty recipe ingredient") : DataResult.success(ingredient);
    }

    private static DataResult<ItemStack> checkResult(ItemStack stack) {
        return stack.isEmpty() || stack.getCount() > stack.getMaxStackSize()
                ? DataResult.error(() -> "Invalid recipe result stack")
                : DataResult.success(stack);
    }
}
'@,$utf8)
}
$count = 0
Get-ChildItem $src -Recurse -Filter '*.java' | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old
    if ($_.DirectoryName -eq $recipe) {
        $new = $new.Replace('Ingredient.CODEC_NONEMPTY', 'LibRecipeCodecs.NONEMPTY_INGREDIENT')
        $new = $new.Replace('ItemStack.STRICT_CODEC', 'LibRecipeCodecs.NONEMPTY_RESULT')
    }
    if ($_.Name -eq 'HorizontalDirectionalWaterloggedBlock.java') {
        $new = $new.Replace('Fluids.WATER.getSource(false)', 'Fluids.WATER.getSource()')
    }
    if ($_.Name -eq 'LibGameEvents.java') {
        $new = $new.Replace('event.add(EntityType.PLAYER,', 'event.add(net.minecraft.world.entity.EntityTypes.PLAYER,')
    }
    if ($_.Name -eq 'LibEntityUtils.java') {
        $new = [regex]::Replace($new,'if \(data\.contains\(Player\.PERSISTED_NBT_TAG, Tag\.TAG_COMPOUND\)\) \{\s*return data\.getCompound\(Player\.PERSISTED_NBT_TAG\);\s*\}',@'
var existing = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (existing.isPresent()) {
            return existing.get();
        }
'@)
    }
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$utf8)
        Write-Host "Updated $($_.Name)"
        $count++
    }
}
Write-Host "Updated $count source files."
# Discover actual nested names in the compile jars, rather than guessing class names.
Add-Type -AssemblyName System.IO.Compression.FileSystem
$paths = @(Get-Content (Join-Path $root 'port-classpath.txt') | Where-Object { $_ })
$cp = $paths -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$classes = New-Object 'System.Collections.Generic.HashSet[string]'
foreach ($path in $paths) {
    if (!(Test-Path -LiteralPath $path -PathType Leaf) -or $path -notmatch '\.jar$') { continue }
    $zip = [IO.Compression.ZipFile]::OpenRead($path)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '^(net/minecraft/world/level/material/(Fluid|FlowingFluid|WaterFluid|LavaFluid)(\$[^/]+)?|net/neoforged/neoforge/fluids/(BaseFlowingFluid|ExtendedFluidProperties|FluidInstance)(\$[^/]+)?|net/neoforged/neoforge/common/extensions/(FluidPropertiesExtension|IFluidExtension|IFluidStateExtension)(\$[^/]+)?|net/minecraft/(client/player/LocalPlayer|world/entity/LivingEntity|world/entity/player/Player)|net/neoforged/neoforge/registries/(RegisterEvent|DeferredHolder)(\$[^/]+)?)\.class$') {
                [void]$classes.Add($entry.FullName.Substring(0,$entry.FullName.Length-6).Replace('/','.'))
            }
        }
    } finally { $zip.Dispose() }
}
$out = Join-Path $root 'port-api-fluid.txt'
[IO.File]::WriteAllText($out,'',$utf8)
foreach ($fq in ($classes | Sort-Object)) {
    [IO.File]::AppendAllText($out,"===== $fq ====="+[Environment]::NewLine,$utf8)
    $prior = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $sig = (& $javap -classpath $cp -p $fq 2>&1 | Out-String)
        $code = $LASTEXITCODE
        [IO.File]::AppendAllText($out,$sig+[Environment]::NewLine,$utf8)
        if ($code -ne 0) { Write-Warning "javap exit $code for $fq" }
    } finally { $ErrorActionPreference = $prior }
}
Write-Host "Exported $($classes.Count) actual fluid-related classes to $out ($((Get-Item $out).Length) bytes)."
Write-Host 'FluidBuilder and FluidTriple intentionally unchanged until constructors and extended properties are verified.'
Write-Host 'Recipe codec validation approximates legacy strict semantics; verify recipe data and count bounds before release.'
