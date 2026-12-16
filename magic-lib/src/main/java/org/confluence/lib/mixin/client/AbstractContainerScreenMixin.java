package org.confluence.lib.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.TriState;
import org.confluence.lib.mixed.ILibAbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ILibAbstractContainerScreen {
    @Unique
    private boolean confluence$shouldRenderGroupBackground;

    @Override
    public void confluence$setShouldRenderGroupBackground(boolean should) {
        this.confluence$shouldRenderGroupBackground = should;
    }

    @Override
    public boolean confluence$shouldRenderGroupBackground() {
        return confluence$shouldRenderGroupBackground;
    }

    /**
     * 26.4 renders container slots through extractSlots. Draw the group
     * background before vanilla extracts the individual slot contents.
     */
    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void confluence$renderGroupBackgrounds(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!confluence$shouldRenderGroupBackground) {
            return;
        }

        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>)(Object)this;
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
                ILibAbstractContainerScreen.renderGroupBackground(
                        graphics,
                        stack,
                        screen.getLeftPos() + slot.x,
                        screen.getTopPos() + slot.y,
                        slot
                );
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        TriState triState = confluence$onMouseClicked(mouseX, mouseY, button);
        if (!triState.isDefault()) cir.setReturnValue(triState.isTrue());
    }
}
