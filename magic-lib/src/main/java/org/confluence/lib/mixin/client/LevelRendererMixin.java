package org.confluence.lib.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.confluence.lib.client.DynamicLightDispatcher;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LevelExtractor.class, priority = 899)
public class LevelRendererMixin {
    @Shadow @Final private LevelRenderer levelRenderer;
    @Inject(method = "extract", at = @At("HEAD"))
    private void extractLevel(DeltaTracker deltaTracker, Camera camera, float deltaPartialTick, CallbackInfo ci) {
        DynamicLightDispatcher.INSTANCE.beginFrame(levelRenderer, camera, camera.getViewRotationMatrix(new Matrix4f()), deltaPartialTick);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void clearDynamicLight(ClientLevel level, CallbackInfo ci) {
        DynamicLightDispatcher.setLevel(level);
    }
}
