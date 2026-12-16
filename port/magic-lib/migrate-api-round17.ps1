param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'common\PlayerContainer.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('import net.neoforged.neoforge.common.util.INBTSerializable;', 'import net.minecraft.nbt.NbtOps;')
$new = $new.Replace(' implements INBTSerializable<ListTag>', '')
$new = [regex]::Replace($new,'(?m)^    @Override\r?\n(?=    public (?:void fromTag|ListTag createTag|ListTag serializeNBT|void deserializeNBT|void stopOpen))','')
$new = $new.Replace('CompoundTag compoundtag = tag.getCompound(k);','CompoundTag compoundtag = tag.getCompound(k).orElse(null);'+[Environment]::NewLine+'            if (compoundtag == null) continue;')
$new = $new.Replace('compoundtag.getByte("Slot") & 255','compoundtag.getByte("Slot").orElse((byte) -1) & 255')
$new = $new.Replace('ItemStack.parse(levelRegistry, compoundtag).orElse(ItemStack.EMPTY)','ItemStack.CODEC.parse(levelRegistry.createSerializationContext(NbtOps.INSTANCE), compoundtag).result().orElse(ItemStack.EMPTY)')
$new = $new.Replace('CompoundTag compoundtag = new CompoundTag();'+[Environment]::NewLine+'                compoundtag.putByte("Slot", (byte) i);'+[Environment]::NewLine+'                listtag.add(itemstack.save(levelRegistry, compoundtag));', 'CompoundTag compoundtag = (CompoundTag) ItemStack.CODEC.encodeStart(levelRegistry.createSerializationContext(NbtOps.INSTANCE), itemstack).getOrThrow();'+[Environment]::NewLine+'                compoundtag.putByte("Slot", (byte) i);'+[Environment]::NewLine+'                listtag.add(compoundtag);')
# Match LF and CRLF; do not alter the flat legacy Slot/item layout.
$new = [regex]::Replace($new,'CompoundTag compoundtag = new CompoundTag\(\);\s*compoundtag\.putByte\("Slot", \(byte\) i\);\s*listtag\.add\(itemstack\.save\(levelRegistry, compoundtag\)\);', 'CompoundTag compoundtag = (CompoundTag) ItemStack.CODEC.encodeStart(levelRegistry.createSerializationContext(NbtOps.INSTANCE), itemstack).getOrThrow();'+[Environment]::NewLine+'                compoundtag.putByte("Slot", (byte) i);'+[Environment]::NewLine+'                listtag.add(compoundtag);')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
$file = Join-Path $src 'client\event\LibClientModEvents.java'
$old = [IO.File]::ReadAllText($file)
$new = [regex]::Replace($old,'PoseStack pose = guiGraphics\.pose\(\);\s*pose\.pushPose\(\);\s*pose\.translate\(xOffset \+ 9, yOffset \+ 9, 200\);\s*guiGraphics\.blitSprite\(stacks\.isVisible\(\) \? minus : plus, 0, 0, 7, 7\);\s*pose\.popPose\(\);','guiGraphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, stacks.isVisible() ? minus : plus, xOffset + 9, yOffset + 9, 7, 7);')
$new = $new.Replace('                return false;','')
$new = $new.Replace('import com.mojang.blaze3d.vertex.PoseStack;','')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
# Capture exact signatures for the remaining data generation, input and transfer migrations.
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$names = @('SimpleContainer','Container','ItemStack','CompoundTag','ListTag','HolderLookup','StacksResourceHandler','ItemStacksResourceHandler','ICustomIngredient','IngredientType','GatherDataEvent','DataGenerator','TagsProvider','ItemTagsProvider','EntityTypeTagsProvider','DamageTypeTagsProvider','RegisterParticleGroupsEvent','SortedReloadListenerEvent','PreparableReloadListener','InputConstants','KeyMapping','ValueIOSerializable','IItemDecorator')
$classes = @($index | Where-Object { $names -contains ($_ -split '\.')[-1] })
$classes += 'com.mojang.blaze3d.platform.InputConstants$Type','net.minecraft.core.HolderLookup$Provider','net.neoforged.neoforge.data.event.GatherDataEvent$Client','net.neoforged.neoforge.data.event.GatherDataEvent$Server'
$report = New-Object System.Text.StringBuilder
foreach ($fq in ($classes | Sort-Object -Unique)) {
    [void]$report.AppendLine("===== $fq =====")
    [void]$report.AppendLine((& $javap -classpath $cp -protected $fq 2>&1 | Out-String))
}
[IO.File]::WriteAllText((Join-Path $root 'port-api-common.txt'),$report.ToString(),$utf8)
Write-Host 'Container persistence and item decoration patch applied; compile before use.'
Write-Host 'Legacy NBT method names retained; cross-version item data and slot roundtrip tests required. stopOpen signature still requires review.'
