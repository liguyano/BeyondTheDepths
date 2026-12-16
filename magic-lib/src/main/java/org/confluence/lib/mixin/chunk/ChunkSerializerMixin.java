package org.confluence.lib.mixin.chunk;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.confluence.lib.common.worldgen.biome.DynamicBiomeUtils;
import org.confluence.lib.mixed.ILevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SerializableChunkData.class)
public abstract class ChunkSerializerMixin {
    @Inject(method = "parse", at = @At("RETURN"))
    private static void readBackup(LevelHeightAccessor height, PalettedContainerFactory factory, CompoundTag chunkTag,
                                   CallbackInfoReturnable<SerializableChunkData> cir) {
        SerializableChunkData data = cir.getReturnValue();
        if (data == null) return;
        var codec = factory.biomeContainerCodec();
        ListTag tags = chunkTag.getListOrEmpty("sections");
        java.util.Map<Integer, CompoundTag> byY = new java.util.HashMap<>();
        for (int i = 0; i < tags.size(); i++) {
            tags.getCompound(i).ifPresent(tag -> byY.put((int) tag.getByteOr("Y", (byte) 0), tag));
        }
        for (var section : data.sectionData()) {
            if (section.chunkSection() == null) continue;
            CompoundTag tag = byY.get(section.y());
            PalettedContainerRO<Holder<Biome>> backup = tag == null ? null :
                    tag.getCompound("backup_biome").map(value -> codec.parse(NbtOps.INSTANCE, value).getOrThrow()).orElse(null);
            ILevelChunkSection.of(section.chunkSection()).confluence$setBackupBiome(backup);
        }
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void restoreMissingBackup(ServerLevel level, net.minecraft.world.entity.ai.village.poi.PoiManager poiManager, net.minecraft.world.level.chunk.storage.RegionStorageInfo regionInfo, ChunkPos pos, CallbackInfoReturnable<ProtoChunk> cir) {
        ProtoChunk chunk = cir.getReturnValue();
        if (chunk == null) return;
        for (LevelChunkSection section : chunk.getSections()) {
            var extra = ILevelChunkSection.of(section);
            if (extra.confluence$getBackupBiome() == null) {
                extra.confluence$setBackupBiome(DynamicBiomeUtils.judgeBackupBiome(section, level.registryAccess().lookupOrThrow(Registries.BIOME)));
            }
        }
    }

    @Inject(method = "write", at = @At("RETURN"))
    private void write(CallbackInfoReturnable<CompoundTag> cir) {
        SerializableChunkData data = (SerializableChunkData) (Object) this;
        var codec = data.containerFactory().biomeContainerCodec();
        java.util.Map<Integer, LevelChunkSection> byY = new java.util.HashMap<>();
        for (var section : data.sectionData()) {
            if (section.chunkSection() != null) byY.put(section.y(), section.chunkSection());
        }
        ListTag tags = cir.getReturnValue().getListOrEmpty("sections");
        for (int i = 0; i < tags.size(); i++) {
            tags.getCompound(i).ifPresent(tag -> {
                LevelChunkSection section = byY.get((int) tag.getByteOr("Y", (byte) 0));
                if (section == null) return;
                var backup = ILevelChunkSection.of(section).confluence$getBackupBiome();
                if (backup != null) tag.put("backup_biome", codec.encodeStart(NbtOps.INSTANCE, backup).getOrThrow());
            });
        }
    }
}
