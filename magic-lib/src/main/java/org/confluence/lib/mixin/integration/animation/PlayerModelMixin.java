package org.confluence.lib.mixin.integration.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.api.animation.third_person.ILibAbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    /**
     * 26.4 renders players from AvatarRenderState instead of passing the
     * LivingEntity directly into PlayerModel.setupAnim.
     * AvatarRenderer stores the entity id in the render state, so resolve
     * the client entity here and keep the existing GeckoLib animation flow.
     */
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
            at = @At("HEAD")
    )
    private void confluence$resetPlayerAnimation(AvatarRenderState state, CallbackInfo ci) {
        ILibAbstractClientPlayer player = confluence$getPlayer(state);
        if (player != null) {
            player.confluence$getAnimatable().reset();
        }
    }

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
            at = @At("TAIL")
    )
    private void confluence$updatePlayerAnimation(AvatarRenderState state, CallbackInfo ci) {
        ILibAbstractClientPlayer player = confluence$getPlayer(state);
        if (player != null) {
            player.confluence$getAnimatable().handleAnimations(state.partialTick);
        }
    }

    private static ILibAbstractClientPlayer confluence$getPlayer(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof LivingEntity && entity instanceof ILibAbstractClientPlayer player
                ? player
                : null;
    }
}
