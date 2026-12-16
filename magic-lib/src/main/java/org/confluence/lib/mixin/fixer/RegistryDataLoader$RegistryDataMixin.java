package org.confluence.lib.mixin.fixer;

import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import com.mojang.serialization.Lifecycle;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.registries.BaseMappedRegistry;
import org.confluence.lib.api.event.NameFixRegisterEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Minecraft 26.4 / NeoForge port:
 * RegistryData no longer owns a create() method. NeoForge creates the
 * registry in RegistryLoadTask's constructor from RegistryData's
 * registryBuilderConsumer, so aliases are applied after that registry
 * has been created and before registry loading starts.
 */
@Mixin(RegistryLoadTask.class)
public abstract class RegistryDataLoader$RegistryDataMixin<T> {
    @Shadow
    @Final
    protected RegistryDataLoader.RegistryData<T> data;

    @Shadow
    @Final
    WritableRegistry<T> registry;

    @SuppressWarnings("UnstableApiUsage")
    @Inject(method = "<init>", at = @At("TAIL"))
    private void confluence$applyRegistryAliases(
            RegistryDataLoader.RegistryData<T> data,
            Lifecycle lifecycle,
            Map<ResourceKey<?>, Exception> loadingErrors,
            CallbackInfo ci
    ) {
        if (registry instanceof BaseMappedRegistry<?> mappedRegistry) {
            Map<Identifier, Identifier> aliases = ModLoader.postEventWithReturn(
                    new NameFixRegisterEvent.Data(this.data.key())
            ).getAlias();

            for (Map.Entry<Identifier, Identifier> entry : aliases.entrySet()) {
                mappedRegistry.addAlias(entry.getKey(), entry.getValue());
            }
        }
    }
}
