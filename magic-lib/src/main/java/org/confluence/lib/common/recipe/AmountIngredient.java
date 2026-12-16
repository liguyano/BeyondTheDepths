package org.confluence.lib.common.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import org.confluence.lib.ConfluenceMagicLib;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import java.util.stream.Stream;

public record AmountIngredient(@Nullable Ingredient ingredient, int amount) implements ICustomIngredient {
    public static final Ingredient EMPTY = new Ingredient(new AmountIngredient(null, 0));
    public static final MapCodec<AmountIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.optionalFieldOf("ingredient").forGetter(value -> Optional.ofNullable(value.ingredient())),
            ExtraCodecs.POSITIVE_INT.lenientOptionalFieldOf("count", 0).forGetter(AmountIngredient::amount)
    ).apply(instance, (ingredient, count) -> new AmountIngredient(ingredient.orElse(null), count)));
    public static final StreamCodec<RegistryFriendlyByteBuf, AmountIngredient> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    @Override
    public Stream<Holder<Item>> items() {
        return ingredient == null ? Stream.empty() : ingredient.items();
    }

    public Stream<ItemStack> getItems() {
        return amount <= 0 ? Stream.empty() : items().map(item -> new ItemStack(item, amount));
    }

    @Override
    public SlotDisplay display() {
        if (ingredient == null || amount <= 0) return SlotDisplay.Empty.INSTANCE;
        return new SlotDisplay.Composite(items().map(item -> {
            SlotDisplay input = new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(item, amount));
            ItemStackTemplate remainder = item.value().getCraftingRemainder();
            return remainder == null ? input : new SlotDisplay.WithRemainder(input, new SlotDisplay.ItemStackSlotDisplay(remainder));
        }).toList());
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        if (stack == null) return false;
        if (ingredient == null) return stack.isEmpty();
        if (stack.getCount() < amount) {
            return false;
        } else {
            return ingredient.test(stack);
        }
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<AmountIngredient> getType() {
        return ConfluenceMagicLib.AMOUNT_INGREDIENT_TYPE.get();
    }

    public static int getAmount(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof AmountIngredient ai ? ai.amount : 1;
    }

    public static Ingredient of(int amount, Ingredient ingredient) {
        return new AmountIngredient(ingredient, amount).toVanilla();
    }

    public static Ingredient of(int amount, ItemLike... items) {
        return new AmountIngredient(Ingredient.of(items), amount).toVanilla();
    }

    public static Ingredient of(int amount, ItemStack... stacks) {
        return new AmountIngredient(Ingredient.of(Arrays.stream(stacks).map(ItemStack::getItem)), amount).toVanilla();
    }

    public static Ingredient of(int amount, TagKey<Item> tag) {
        return new AmountIngredient(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(tag)), amount).toVanilla();
    }

    public static Ingredient of(ItemStack stack) {
        return new AmountIngredient(Ingredient.of(stack.typeHolder()), stack.getCount()).toVanilla();
    }
}
