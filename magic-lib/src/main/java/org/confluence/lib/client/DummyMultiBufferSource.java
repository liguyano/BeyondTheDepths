package org.confluence.lib.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Legacy marker retained for source migration.
 *
 * Minecraft 26.4 no longer exposes MultiBufferSource. The dummy consumer is
 * still available to code paths that only need a no-op VertexConsumer.
 */
public final class DummyMultiBufferSource {
    public static final VertexConsumer INSTANCE = DummyVertexConsumer.INSTANCE;

    private DummyMultiBufferSource() {}

    public static boolean isDummy(VertexConsumer consumer) {
        return consumer == INSTANCE;
    }
}
