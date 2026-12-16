package org.confluence.lib.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import org.confluence.lib.client.DynamicLightDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Adds dynamic block light at the common light-coordinate calculation point.
 * In 26.4 this method belongs to LightCoordsUtil, not LevelRenderer.
 */
@Mixin(LightCoordsUtil.class)
public abstract class LightCoordsUtilMixin {
    @ModifyReturnValue(
            method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN")
    )
    private static int confluence$applyDynamicLight(int original, LightCoordsUtil.BrightnessGetter brightnessGetter, BlockAndLightGetter level, BlockState state, BlockPos pos) {
        return DynamicLightDispatcher.getDynamicLight(level, state, pos, original);
    }
}
