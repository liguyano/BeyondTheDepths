param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$dir = Join-Path $root 'src\main\java\org\confluence\lib\common\data\gen'
$utf8 = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText((Join-Path $dir 'LibDataGenerator.java'),@'
package org.confluence.lib.common.data.gen;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibDamageTypes;

@EventBusSubscriber(modid = ConfluenceMagicLib.LIB_ID)
public final class LibDataGenerator {
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.add(Registries.DAMAGE_TYPE, LibDamageTypes::bootstrap);
    }

    @SubscribeEvent
    public static void gatherClient(GatherDataEvent.Client event) {
        event.addProvider(output -> new LibLanguageProvider(output, true));
        event.addProvider(output -> new LibLanguageProvider(output, false));
    }

    @SubscribeEvent
    public static void gatherServer(GatherDataEvent.Server event) {
        event.addProvider(LibEntityTypeTagsProvider::new);
        event.addProvider(LibDamageTypeTagsProvider::new);
        event.addProvider(LibItemTagsProvider::new);
    }
}
'@,$utf8)
$file = Join-Path $dir 'LibEntityTypeTagsProvider.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('.add(net.minecraft.world.entity.EntityTypes.SLIME);','.add(net.minecraft.world.entity.EntityTypes.SLIME.builtInRegistryHolder().key());')
[IO.File]::WriteAllText($file,$new,$utf8)
$file = Join-Path $dir 'LibLanguageProvider.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('super(output, ConfluenceMagicLib.LIB_ID, isEn ? "en_us" : "zh_cn");','super(output, isEn ? "en_us" : "zh_cn");')
$new = $new.Replace('"key.confluence_magic_lib.gameplay"', '"key.categories.confluence_magic_lib.gameplay"')
[IO.File]::WriteAllText($file,$new,$utf8)
# Inspect fluid constructors and extension properties before changing registration.
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$classes = @('net.minecraft.world.level.material.Fluid$Properties','net.neoforged.neoforge.fluids.BaseFlowingFluid','net.neoforged.neoforge.fluids.BaseFlowingFluid$Properties','net.neoforged.neoforge.fluids.BaseFlowingFluid$Source','net.neoforged.neoforge.fluids.BaseFlowingFluid$Flowing','net.neoforged.neoforge.fluids.ExtendedFluidProperties','net.neoforged.neoforge.fluids.ExtendedFluidProperties$Builder','net.neoforged.neoforge.common.extensions.FluidPropertiesExtension','net.neoforged.neoforge.common.extensions.IFluidExtension','net.neoforged.neoforge.common.extensions.IFluidStateExtension','net.neoforged.neoforge.common.data.LanguageProvider','net.minecraft.client.KeyMapping$Category','net.minecraft.core.registries.SingleRegistryBootstrap')
$report = New-Object System.Text.StringBuilder
foreach ($fq in $classes) {
    [void]$report.AppendLine("===== $fq =====")
    [void]$report.AppendLine((& $javap -classpath $cp -p -c $fq 2>&1 | Out-String))
}
[IO.File]::WriteAllText((Join-Path $root 'port-api-fluid.txt'),$report.ToString(),$utf8)
Write-Host 'Data generation migrated. Fluid API report exported; fluid implementation unchanged.'
Write-Host 'Verify language output namespace, category translation and generated damage registry entries with datagen before release.'
