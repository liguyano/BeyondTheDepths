param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$dir = Join-Path $root 'src\main\java\org\confluence\lib\common\fluid'
$utf8 = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText((Join-Path $dir 'FluidBuilder.java'),@'
package org.confluence.lib.common.fluid;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Hashtable;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class FluidBuilder {
    static final Hashtable<Identifier, FluidBuilder> BUILDERS = new Hashtable<>();
    private final DeferredHolder<Fluid, FlowingFluid> fluid;
    private Consumer<Fluid.Properties> typePropertiesConsumer = properties -> {};
    private Consumer<Properties> basePropertiesConsumer = properties -> {};

    FluidBuilder(Identifier location) {
        this.fluid = DeferredHolder.create(Registries.FLUID, location);
    }

    public FluidBuilder typeProperties(Consumer<Fluid.Properties> consumer) {
        this.typePropertiesConsumer = Objects.requireNonNull(consumer);
        return this;
    }

    public FluidBuilder baseProperties(Consumer<Properties> consumer) {
        this.basePropertiesConsumer = Objects.requireNonNull(consumer);
        return this;
    }

    public FluidTriple build() {
        return new FluidTriple(fluid);
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.FLUID, helper -> BUILDERS.forEach((location, builder) -> {
            Fluid.Properties properties = Fluid.Properties.of();
            builder.typePropertiesConsumer.accept(properties);
            Properties config = new Properties(properties);
            builder.basePropertiesConsumer.accept(config);
            helper.register(location, new ConfiguredFluid(config));
        }));
    }

    public static final class Properties {
        private final Fluid.Properties fluid;
        private Supplier<? extends LiquidBlock> block;
        private int slopeFindDistance = BaseFlowingFluid.DEFAULT_SLOPE_FIND_DISTANCE;
        private int levelDecreasePerBlock = BaseFlowingFluid.DEFAULT_DROP_OFF;
        private int tickRate = BaseFlowingFluid.DEFAULT_TICK_DELAY;
        private boolean canConvertToSource;

        private Properties(Fluid.Properties fluid) { this.fluid = fluid; }

        public Properties block(Supplier<? extends LiquidBlock> block) {
            this.block = Objects.requireNonNull(block);
            return this;
        }
        public Properties bucket(ResourceKey<Item> bucket) {
            fluid.bucketItem(bucket);
            return this;
        }
        public Properties slopeFindDistance(int distance) {
            this.slopeFindDistance = distance;
            return this;
        }
        public Properties levelDecreasePerBlock(int decrease) {
            this.levelDecreasePerBlock = decrease;
            return this;
        }
        public Properties tickRate(int ticks) {
            this.tickRate = ticks;
            return this;
        }
        public Properties explosionResistance(float resistance) {
            fluid.explosionResistance(resistance);
            return this;
        }
        public Properties canConvertToSource(boolean value) {
            this.canConvertToSource = value;
            return this;
        }
    }

    private static final class ConfiguredFluid extends BaseFlowingFluid {
        private final Properties config;

        private ConfiguredFluid(Properties config) {
            super(config.fluid, () -> Objects.requireNonNull(config.block, "Missing liquid block supplier").get());
            this.config = config;
        }

        @Override
        protected boolean canConvertToSource(ServerLevel level) {
            return config.canConvertToSource;
        }

        @Override
        protected int getSlopeFindDistance(LevelReader level) {
            return config.slopeFindDistance;
        }

        @Override
        protected int getDropOff(LevelReader level) {
            return config.levelDecreasePerBlock;
        }

        @Override
        public int getTickDelay(LevelReader level) {
            return config.tickRate;
        }
    }
}
'@,$utf8)
[IO.File]::WriteAllText((Join-Path $dir 'FluidTriple.java'),@'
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
'@,$utf8)
Write-Host 'Migrated fluid builder and unified source/flowing registration.'
Write-Host 'Breaking API: type() now returns ExtendedFluidProperties; bucket() requires a ResourceKey<Item>. Downstream call sites must be migrated.'
Write-Host 'Old flowing_* registry IDs require explicit save migration; this patch does not implement it.'
Write-Host 'Compile and test fluid spread, source conversion, bucket pickup, block rendering and legacy world loading before release.'
