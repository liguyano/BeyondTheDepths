package org.confluence.lib.mixin.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.mixed.ILibEntity;
import org.confluence.lib.mixed.SelfGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In 26.4 jumpFromGround is declared by LivingEntity, not Player.
 * Keep this client-side hook so reversed-gravity entities invert the jump impulse.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpMixin implements SelfGetter<LivingEntity> {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void confluence$flipJump(CallbackInfo ci) {
        LivingEntity self = confluence$self();
        if (ILibEntity.of(self).confluence$isShouldRot()) {
            Vec3 movement = self.getDeltaMovement();
            self.setDeltaMovement(movement.x, -movement.y, movement.z);
        }
    }
}
