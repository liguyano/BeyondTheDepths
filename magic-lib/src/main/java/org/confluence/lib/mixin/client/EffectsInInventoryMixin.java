package org.confluence.lib.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import org.confluence.lib.mixed.ILibMobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @WrapOperation(
            method = "extractEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/client/extensions/common/IClientMobEffectExtensions;extractInventoryIcon(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIII)Z"
            )
    )
    private boolean confluence$skipDisabledEffectIcon(
            IClientMobEffectExtensions extensions,
            MobEffectInstance instance,
            AbstractContainerScreen<?> screen,
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            int color,
            Operation<Boolean> original
    ) {
        if (!ILibMobEffectInstance.of(instance).confluence$isEnabled()) {
            // Returning true tells EffectsInInventory not to draw the vanilla fallback icon.
            // Do not invoke the extension renderer for disabled effects.
            return true;
        }
        return original.call(extensions, instance, screen, graphics, x, y, width, height, color);
    }
}
