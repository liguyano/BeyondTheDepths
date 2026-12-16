param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$dir = Join-Path $src 'common\data\gen'
foreach ($name in @('LibDamageTypeTagsProvider','LibEntityTypeTagsProvider','LibItemTagsProvider')) {
    $file = Join-Path $dir "$name.java"
    $old = [IO.File]::ReadAllText($file)
    $new = [regex]::Replace($old,'(?m)^import net\.neoforged\.neoforge\.common\.data\.ExistingFileHelper;\r?\n','')
    $new = $new.Replace(', @Nullable ExistingFileHelper helper','')
    $new = $new.Replace('super(output, registries, ConfluenceMagicLib.LIB_ID, helper);','super(output, registries);')
    $new = $new.Replace('super(output, lookup, ConfluenceMagicLib.LIB_ID, helper);','super(output, lookup);')
    $new = $new.Replace('super(output, registries, CompletableFuture.completedFuture(tag -> Optional.empty()), ConfluenceMagicLib.LIB_ID, helper);','super(output, registries);')
    $new = $new.Replace('import net.minecraft.data.tags.ItemTagsProvider;','import net.neoforged.neoforge.common.data.ItemTagsProvider;')
    $new = $new.Replace('EntityType.SLIME','net.minecraft.world.entity.EntityTypes.SLIME')
    if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8); Write-Host "Updated $name" }
}
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$classes = @('net.minecraft.client.KeyMapping$Category','net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent','net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent','net.neoforged.neoforge.data.event.DatapackRegistryGatherer','net.neoforged.neoforge.data.event.GlobalDatapackRegistryGatherer','net.neoforged.neoforge.data.event.PackGatherer','net.neoforged.neoforge.data.event.PackGatherer$WithRegistries','net.minecraft.data.tags.TagAppender','net.minecraft.data.recipes.RecipeProvider','net.minecraft.data.recipes.RecipeProvider$Runner')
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
    $file = Join-Path $src 'client\LibKeyBindings.java'
    $old = [IO.File]::ReadAllText($file)
    $new = $old.Replace('import org.lwjgl.glfw.GLFW;', 'import net.minecraft.resources.Identifier;')
    $new = [regex]::Replace($new,'InputConstants\.Type\.KEYSYM,\s*GLFW\.GLFW_KEY_UP,','InputConstants.getKey("key.keyboard.up"),')
    $new = $new.Replace('private static String category() {','private static KeyMapping.Category category() {')
    $new = $new.Replace('return "key.confluence_magic_lib.gameplay";','return KeyMapping.Category.register(Identifier.fromNamespaceAndPath("confluence_magic_lib", "gameplay"));')
    if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
    $file = Join-Path $dir 'LibLanguageProvider.java'
    $old = [IO.File]::ReadAllText($file)
    $new = $old.Replace('"key.confluence_magic_lib.gameplay"', '"key.categories.confluence_magic_lib.gameplay"')
    if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
} else { Write-Warning 'Custom category registration not confirmed; leaving key binding unchanged.' }
$file = Join-Path $dir 'LibDataGenerator.java'
$old = [IO.File]::ReadAllText($file)
# Only migrate registry bootstrap when the exact new registration method is confirmed.
$event = 'net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent'
if ($api.ContainsKey($event) -and $api[$event] -match 'public void register\(net\.minecraft\.core\.RegistrySetBuilder\);') {
$new = @'
package org.confluence.lib.common.data.gen;

import net.minecraft.core.RegistrySetBuilder;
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
        event.register(new RegistrySetBuilder().add(Registries.DAMAGE_TYPE, LibDamageTypes::bootstrap));
    }

    @SubscribeEvent
    public static void gatherClient(GatherDataEvent.Client event) {
        event.addProvider(output -> new LibLanguageProvider(output, true));
        event.addProvider(output -> new LibLanguageProvider(output, false));
    }

    @SubscribeEvent
    public static void gatherServer(GatherDataEvent.Server event) {
        event.addProvider(output -> new LibEntityTypeTagsProvider(output, event.registries()));
        event.addProvider(output -> new LibDamageTypeTagsProvider(output, event.registries()));
        event.addProvider(output -> new LibItemTagsProvider(output, event.registries()));
    }
}
'@
    [IO.File]::WriteAllText($file,$new,$utf8)
    Write-Host 'Migrated registry bootstrap and gather events.'
} else {
    # Keep the legacy bootstrap intact until the actual replacement can be determined.
    $new = $old.Replace(', lookup, helper)', ', lookup)')
    if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
    Write-Warning 'Registry bootstrap API differs; see port-api-datagen.txt. Existing bootstrap has not been removed.'
}
Write-Host 'Round 18 complete. Compile and test generated tags and key registration.'
