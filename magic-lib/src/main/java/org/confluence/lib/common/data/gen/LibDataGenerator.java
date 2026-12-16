package org.confluence.lib.common.data.gen;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibDamageTypes;

@EventBusSubscriber(modid = ConfluenceMagicLib.LIB_ID)
public final class LibDataGenerator {
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.add(Registries.DAMAGE_TYPE, LibDamageTypes::bootstrap);
    }

    @SubscribeEvent
    public static void gatherClient(GatherDataEvent.Client event) {
        event.addProvider(output -> new LibLanguageProvider(output, true));
        event.addProvider(output -> new LibLanguageProvider(output, false));
    }

    @SubscribeEvent
    public static void gatherServer(GatherDataEvent.Server event) {
        event.addProvider(LibEntityTypeTagsProvider::new);
        event.addProvider(LibDamageTypeTagsProvider::new);
        event.addProvider(LibItemTagsProvider::new);
    }
}