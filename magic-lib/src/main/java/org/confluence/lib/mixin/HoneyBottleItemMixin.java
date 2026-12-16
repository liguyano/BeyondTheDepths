package org.confluence.lib.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.confluence.lib.common.LibEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Consumable.class)
public abstract class HoneyBottleItemMixin {
    @Inject(method = "onConsume", at = @At("HEAD"))
    private void addEffect(Level level, LivingEntity living, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        if (!level.isClientSide() && stack.is(Items.HONEY_BOTTLE)) {
            living.addEffect(new MobEffectInstance(LibEffects.HONEY, 300));
        }
    }
}
