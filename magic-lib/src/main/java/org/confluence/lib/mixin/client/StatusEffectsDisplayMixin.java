package org.confluence.lib.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.inventory.StatusEffectsDisplay;
import net.minecraft.world.effect.MobEffectInstance;
import org.confluence.lib.mixed.ILibMobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StatusEffectsDisplay.class)
public abstract class StatusEffectsDisplayMixin {
    @ModifyExpressionValue(
            method = "extractEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectInstance;showIcon()Z"
            )
    )
    private boolean confluence$skipDisabledEffectIcon(boolean original, @Local MobEffectInstance instance) {
        if (original && !ILibMobEffectInstance.of(instance).confluence$isEnabled()) {
            return false;
        }
        return original;
    }
}
