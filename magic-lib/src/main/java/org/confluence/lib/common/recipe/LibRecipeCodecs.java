package org.confluence.lib.common.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class LibRecipeCodecs {
    private LibRecipeCodecs() {}

    public static final Codec<Ingredient> NONEMPTY_INGREDIENT =
            Ingredient.CODEC.flatXmap(LibRecipeCodecs::checkIngredient, LibRecipeCodecs::checkIngredient);

    public static final Codec<ItemStack> NONEMPTY_RESULT =
            ItemStack.CODEC.flatXmap(LibRecipeCodecs::checkResult, LibRecipeCodecs::checkResult);

    private static DataResult<Ingredient> checkIngredient(Ingredient ingredient) {
        return ingredient.isEmpty() ? DataResult.error(() -> "Empty recipe ingredient") : DataResult.success(ingredient);
    }

    private static DataResult<ItemStack> checkResult(ItemStack stack) {
        return stack.isEmpty() || stack.getCount() > stack.getMaxStackSize()
                ? DataResult.error(() -> "Invalid recipe result stack")
                : DataResult.success(stack);
    }
}