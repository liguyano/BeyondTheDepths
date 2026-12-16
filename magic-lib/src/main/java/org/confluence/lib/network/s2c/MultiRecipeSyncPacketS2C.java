package org.confluence.lib.network.s2c;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.network.IPacketS2C;

import java.util.List;

public record MultiRecipeSyncPacketS2C(List<RecipeHolder<?>> recipes) implements IPacketS2C {
    public static final Type<MultiRecipeSyncPacketS2C> TYPE = new Type<>(ConfluenceMagicLib.asResource("multi_recipes_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MultiRecipeSyncPacketS2C> STREAM_CODEC = RecipeHolder.STREAM_CODEC.apply(ByteBufCodecs.list())
            .map(MultiRecipeSyncPacketS2C::new, MultiRecipeSyncPacketS2C::recipes);

    @Override
    public void work(Player player) {
        if (player.containerMenu instanceof Setter setter) {
            setter.setRecipes(recipes);
        }
    }

    @Override
    public Type<MultiRecipeSyncPacketS2C> type() {
        return TYPE;
    }

    public interface Setter {
        void setRecipes(List<? extends RecipeHolder<?>> recipes);
    }
}
