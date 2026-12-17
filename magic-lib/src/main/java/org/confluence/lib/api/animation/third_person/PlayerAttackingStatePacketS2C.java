package org.confluence.lib.api.animation.third_person;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.network.IPacketS2C;

public record PlayerAttackingStatePacketS2C(int playerId) implements IPacketS2C {
    public static final Type<PlayerAttackingStatePacketS2C> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("cml", "pas_s2c"));
    public static final StreamCodec<ByteBuf, PlayerAttackingStatePacketS2C> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(PlayerAttackingStatePacketS2C::new, PlayerAttackingStatePacketS2C::playerId);

    @Override
    public Type<PlayerAttackingStatePacketS2C> type() {
        return TYPE;
    }

    @Override
    public void work(Player player) {
        if (player.level().getEntity(playerId) instanceof AbstractClientPlayer target) {
            ((ILibAbstractClientPlayer) target).confluence$getAnimatable().state.requestAttack();
        }
    }
}
