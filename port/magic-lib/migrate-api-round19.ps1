param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'common\recipe\ItemStackHandlerRecipeInput.java'
$old = [IO.File]::ReadAllText($file)
if ($old.Contains('extends ItemStackHandler implements RecipeInput')) {
$new = @'
package org.confluence.lib.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public class ItemStackHandlerRecipeInput extends ItemStacksResourceHandler implements RecipeInput {
    public final BlockEntity blockEntity;

    public ItemStackHandlerRecipeInput(BlockEntity blockEntity, int size) {
        super(size);
        this.blockEntity = blockEntity;
    }

    public NonNullList<ItemStack> getItems() {
        return stacks;
    }

    public void setItems(NonNullList<ItemStack> items) {
        setStacks(items);
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public int size() {
        return super.size();
    }
}
'@
[IO.File]::WriteAllText($file,$new,$utf8)
Write-Host 'Migrated recipe inventory; downstream callers must use transactional insert/extract.'
}
$file = Join-Path $src 'client\LibKeyBindings.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('import org.lwjgl.glfw.GLFW;', '').Replace('InputConstants.Type.KEYSYM,'+[Environment]::NewLine+'            GLFW.GLFW_KEY_UP,','InputConstants.getKey("key.keyboard.up"),')
$new = [regex]::Replace($new,'InputConstants\.Type\.KEYSYM,\s*GLFW\.GLFW_KEY_UP,','InputConstants.getKey("key.keyboard.up"),')
# Inspect the nested category directly. Earlier script did not produce the report.
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$classes = @('net.minecraft.client.KeyMapping$Category','net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent','net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent','net.neoforged.neoforge.data.event.DatapackRegistryGatherer','net.neoforged.neoforge.data.event.GlobalDatapackRegistryGatherer','net.neoforged.neoforge.data.event.PackGatherer','net.neoforged.neoforge.data.event.PackGatherer$WithRegistries','net.minecraft.data.tags.TagAppender','net.minecraft.world.entity.EntityType','net.minecraft.world.entity.EntityTypes','net.minecraft.world.level.material.Fluid','net.minecraft.world.level.material.FlowingFluid','net.neoforged.neoforge.transfer.item.ItemResource')
$api = @{}
$report = New-Object System.Text.StringBuilder
foreach ($fq in $classes) {
    $sig = (& $javap -classpath $cp -protected $fq 2>&1 | Out-String)
    if ($LASTEXITCODE -eq 0) { $api[$fq] = $sig }
    [void]$report.AppendLine("===== $fq =====")
    [void]$report.AppendLine($sig)
}
[IO.File]::WriteAllText((Join-Path $root 'port-api-datagen.txt'),$report.ToString(),$utf8)
$cat = 'net.minecraft.client.KeyMapping$Category'
if ($api.ContainsKey($cat) -and $api[$cat] -match 'static [^\r\n]*register\(net\.minecraft\.resources\.Identifier\)') {
    $new = $new.Replace('private static String category()', 'private static KeyMapping.Category category()')
    $new = $new.Replace('return "key.confluence_magic_lib.gameplay";','return KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("confluence_magic_lib", "gameplay"));')
}
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
Write-Host 'Exported port-api-datagen.txt. Registry bootstrap retained until verified.'
Write-Host 'Compile and verify inventory insertion, extraction, persistence and key binding. No fluid implementation removed.'
