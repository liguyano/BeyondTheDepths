package org.confluence.lib.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.util.Lazy;


public final class LibKeyBindings {
    public static final Lazy<KeyMapping> FLIP_GRAVITATION = Lazy.of(() -> new KeyMapping(
            "key.confluence_magic_lib.flip_gravitation",
            KeyConflictContext.IN_GAME,
            InputConstants.getKey("key.keyboard.up"),
            category()
    ));

    private static KeyMapping.Category category() {
        return KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("confluence_magic_lib", "gameplay"));
    }
}
