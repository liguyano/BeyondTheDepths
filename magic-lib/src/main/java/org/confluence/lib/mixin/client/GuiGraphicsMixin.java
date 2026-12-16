package org.confluence.lib.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {
    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"))
    private void confluence$renderWip(Font font, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if (!stack.isEmpty() && stack.is(LibTags.Items.WIP)) {
            GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) (Object) this;
            graphics.blitSprite(GuiPipeline.TEXTURED, ConfluenceMagicLib.asResource("wip"), x, y, 16, 16);
        }
    }
}
