package org.confluence.lib.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.mixed.ILibEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @ModifyReturnValue(
            method = "isEntityUpsideDown(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("RETURN"),
            remap = false
    )
    private boolean confluence$upsideDown(boolean original, LivingEntity living) {
        if (!original && ILibEntity.of(living).confluence$isShouldRot()) {
            return true;
        }
        return original;
    }
}
