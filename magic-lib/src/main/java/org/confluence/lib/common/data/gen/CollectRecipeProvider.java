package org.confluence.lib.common.data.gen;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Combines recipe bootstrap providers and their extra JSON outputs.
 * Register the recipe bootstrap before running the companion appender provider.
 */
public class CollectRecipeProvider extends RecipeProvider {
    private final List<AbstractRecipeProvider> subProviders;
    private final String name;

    public CollectRecipeProvider(String name, PackOutput output,
                                 BootstrapContext<Recipe<?>> recipes,
                                 BootstrapContext<Advancement> advancements,
                                 Factory... factories) {
        super(recipes, advancements);
        this.name = name;
        this.subProviders = Arrays.stream(factories)
                .map(factory -> factory.create(output, recipes, advancements)).toList();
    }

    @Override
    protected final void buildRecipes() {
        for (AbstractRecipeProvider provider : subProviders) {
            provider.bootstrapRecipes();
        }
    }

    protected CompletableFuture<?> run(CachedOutput output, HolderLookup.Provider registries) {
        return CompletableFuture.allOf(subProviders.stream()
                .map(subProvider -> subProvider.run(output, registries))
                .toArray(CompletableFuture[]::new));
    }

    public DataProvider appenders(CompletableFuture<HolderLookup.Provider> registries) {
        return new DataProvider() {
            @Override
            public CompletableFuture<?> run(CachedOutput cache) {
                return registries.thenCompose(lookup -> CollectRecipeProvider.this.run(cache, lookup));
            }

            @Override
            public String getName() {
                return name + " (extra recipe JSON)";
            }
        };
    }

    public String getName() {
        return name;
    }

    @FunctionalInterface
    public interface Factory {
        AbstractRecipeProvider create(PackOutput output, BootstrapContext<Recipe<?>> recipes,
                                      BootstrapContext<Advancement> advancements);
    }
}
