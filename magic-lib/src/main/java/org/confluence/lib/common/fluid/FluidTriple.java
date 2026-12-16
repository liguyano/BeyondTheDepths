package org.confluence.lib.common.fluid;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.ExtendedFluidProperties;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 26.4 uses one registered fluid with source and flowing states. */
public record FluidTriple(DeferredHolder<Fluid, FlowingFluid> fluid) {
    public DeferredHolder<Fluid, FlowingFluid> flowing() {
        return fluid;
    }

    public ExtendedFluidProperties type() {
        return fluid.value().getExtendedProperties();
    }

    public static FluidBuilder builder(Identifier location) {
        FluidBuilder builder = new FluidBuilder(location);
        FluidBuilder.BUILDERS.put(location, builder);
        return builder;
    }
}