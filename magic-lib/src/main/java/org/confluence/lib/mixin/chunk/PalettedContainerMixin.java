package org.confluence.lib.mixin.chunk;

import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.confluence.lib.mixed.IPalettedContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PalettedContainer.class)
public abstract class PalettedContainerMixin<T> implements IPalettedContainer<T> {
    @Shadow
    @Final
    private Strategy<T> strategy;

    @Override
    public PalettedContainer<T> confluence$recreateSingle(T ele) {
        return new PalettedContainer<>(ele, this.strategy);
    }
}
