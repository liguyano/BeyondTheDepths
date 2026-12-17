package org.confluence.lib.client.event;


import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleResources;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.LibStartupConfig;
import org.confluence.lib.api.animation.third_person.AddPlayerGeoModelEvent;
import org.confluence.lib.api.animation.third_person.PlayerGeoAnimatable;
import org.confluence.lib.api.animation.third_person.PlayerAttackingStatePacketS2C;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.confluence.lib.client.LibKeyBindings;
import org.confluence.lib.client.particle.CrossDustParticle;
import org.confluence.lib.common.item.GroupItem;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = ConfluenceMagicLib.LIB_ID, value = Dist.CLIENT)
public final class LibClientModEvents {
    @SubscribeEvent
    public static void registerClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        if (ConfluenceMagicLib.GECKOLIB_LOADED) {
            event.register(
                    PlayerAttackingStatePacketS2C.TYPE,
                    PlayerAttackingStatePacketS2C::handle
            );
        }
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterEvent event) {
        event.register(ClientRegistries.PARTICLE_PROVIDER, helper -> helper.register(
                ConfluenceMagicLib.CROSS_DUST_PARTICLE.getId(),
                ParticleResources.instantiateSpriteParticleRegistration(ConfluenceMagicLib.CROSS_DUST_PARTICLE.get(), CrossDustParticle.Provider::new)));
    }

    @SubscribeEvent
    public static void fmlClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            if (ConfluenceMagicLib.GECKOLIB_LOADED) {
                ModLoader.postEvent(new AddPlayerGeoModelEvent());
            }
        });
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(AddClientReloadListenersEvent event) {
        if (ConfluenceMagicLib.GECKOLIB_LOADED) {
            event.addListener(ConfluenceMagicLib.asResource("animation_reload"), (state, prepareExecutor, barrier, reloadExecutor) -> barrier.wait(net.minecraft.util.Unit.INSTANCE).thenRunAsync(() -> {
                for (Runnable callback : PlayerGeoAnimatable.reloadCallbacks) {
                    callback.run();
                }
            }, reloadExecutor));
        }
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(LibKeyBindings.FLIP_GRAVITATION.get());
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        if (LibStartupConfig.itemGroups()) {
            Identifier plus = ConfluenceMagicLib.asResource("plus");
            Identifier minus = ConfluenceMagicLib.asResource("minus");
            event.register(GroupItem.getInstance(), (guiGraphics, font, stack, xOffset, yOffset) -> {
                GroupItem.Stacks stacks = stack.get(ConfluenceMagicLib.GROUP_STACKS);
                if (stacks != null) {
                    guiGraphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, stacks.isVisible() ? minus : plus, xOffset + 9, yOffset + 9, 7, 7);
                }

            });
        }
    }
}
