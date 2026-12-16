package org.confluence.lib.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public class ItemStackHandlerRecipeInput extends ItemStacksResourceHandler implements RecipeInput {
    public final BlockEntity blockEntity;

    public ItemStackHandlerRecipeInput(BlockEntity blockEntity, int size) {
        super(size);
        this.blockEntity = blockEntity;
    }

    public NonNullList<ItemStack> getItems() {
        return stacks;
    }

    public void setItems(NonNullList<ItemStack> items) {
        setStacks(items);
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public int size() {
        return super.size();
    }
}