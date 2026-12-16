package org.confluence.lib.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.lib.client.DynamicLightDispatcher;
import org.confluence.lib.mixed.SelfGetter;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LevelRenderer.class, priority = 899)
public class LevelRendererMixin implements SelfGetter<LevelRenderer> {
    @ModifyReturnValue(
            method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN")
    )
    private static int enhanceLightColor(int original, LevelRenderer.BrightnessGetter brightnessGetter, BlockAndLightGetter level, BlockState state, BlockPos pos) {
        return DynamicLightDispatcher.getDynamicLight(level, state, pos, original);
    }

    @Inject(method = "extractLevel", at = @At("HEAD"))
    private void extractLevel(DeltaTracker deltaTracker, Camera camera, float deltaPartialTick, CallbackInfo ci) {
        DynamicLightDispatcher.INSTANCE.beginFrame(confluence$self(), camera, new Matrix4f(), deltaPartialTick);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void clearDynamicLight(ClientLevel level, CallbackInfo ci) {
        DynamicLightDispatcher.setLevel(level);
    }
}
