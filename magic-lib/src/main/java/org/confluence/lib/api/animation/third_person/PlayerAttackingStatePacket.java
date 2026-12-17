package org.confluence.lib.api.animation.third_person;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.network.IPacketC2S;

public record PlayerAttackingStatePacket(int playerId) implements IPacketC2S {
    public static final Type<PlayerAttackingStatePacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("cml", "pas_c2s"));
    public static final StreamCodec<ByteBuf, PlayerAttackingStatePacket> STREAM_CODEC = ByteBufCodecs.VAR_INT
            .map(PlayerAttackingStatePacket::new, PlayerAttackingStatePacket::playerId);

    @Override
    public Type<PlayerAttackingStatePacket> type() {
        return TYPE;
    }

    @Override
    public void work(ServerPlayer player) {
        for (ServerPlayer watcher : player.level().getChunkSource().chunkMap.getPlayersWatching(player)) {
            PacketDistributor.sendToPlayer(watcher, new PlayerAttackingStatePacketS2C(player.getId()));
        }
    }

    /// 本地玩家立即进入攻击动画，同时通知服务端转发给其他观察者。
    /// 第一人称现在也由同一套动画驱动手部（见 {@link PlayerGeoFirstPersonHand}），
    /// 所以不能再跳过本地状态。
    public static void sendToServer(net.minecraft.world.entity.player.Player player) {
        ((ILibAbstractClientPlayer) player).confluence$getAnimatable().state.requestAttack();
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PlayerAttackingStatePacket(player.getId()));
    }
}
