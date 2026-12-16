package org.confluence.lib.mixin.client;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.LibStartupConfig;
import org.confluence.lib.common.item.GroupItem;
import org.confluence.lib.mixed.ILibAbstractContainerScreen;
import org.confluence.lib.mixed.ILibCreativeModeTab;
import org.confluence.lib.mixed.SelfGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin implements SelfGetter<CreativeModeInventoryScreen> {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Unique
    private CreativeModeTab confluence$lastCreativeModeTab;

    @Shadow
    private void refreshCurrentTabContents(Collection<ItemStack> items) { throw new AssertionError(); }

    @Unique
    private void confluence$check() {
        if (confluence$lastCreativeModeTab != selectedTab) {
            this.confluence$lastCreativeModeTab = selectedTab;
            ILibAbstractContainerScreen.of(confluence$self()).confluence$setShouldRenderGroupBackground(
                    LibStartupConfig.itemGroups() && !GroupItem.isInvalidCreativeModeTab(selectedTab)
            );
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void onInit(CallbackInfo ci) {
        confluence$check();
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        confluence$check();
    }

    @Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void checkIsGroupItem(SlotWidget widget, int slotId, int buttonNum, ContainerInput input, CallbackInfo ci) {
        if (widget == null || input != ContainerInput.PICKUP) return;
        Slot slot = widget.slot();
        if (ILibAbstractContainerScreen.of(confluence$self()).confluence$shouldRenderGroupBackground()) {
            ItemStack stack = slot.getItem();
            if (stack.is(GroupItem.getInstance())) {
                GroupItem.toggleVisibility(stack);
                ILibCreativeModeTab.of(selectedTab).confluence$buildGroup();
                refreshCurrentTabContents(selectedTab.getDisplayItems());
                ci.cancel();
            }
        }
    }
}
