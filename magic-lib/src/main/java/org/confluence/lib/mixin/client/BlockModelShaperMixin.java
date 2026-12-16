package org.confluence.lib.mixin.client;

import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.lib.common.block.ILibSimulatorBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = BlockModelResolver.class, priority = 900)
public abstract class BlockModelShaperMixin {
    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true)
    private BlockState simulator(BlockState state) {
        if (state.getBlock() instanceof ILibSimulatorBlock simulatorBlock) {
            state = simulatorBlock.getSimulatedBlock(true);
        }
        return state;
    }
}
