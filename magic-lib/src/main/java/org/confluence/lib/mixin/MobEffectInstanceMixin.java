package org.confluence.lib.mixin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.datafixers.util.Pair;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.effect.MobEffectInstance;
import org.confluence.lib.mixed.ILibMobEffectInstance;
import org.confluence.lib.util.LibUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin implements ILibMobEffectInstance {
    @Shadow @Final @Mutable
    private static Codec<MobEffectInstance> CODEC;

    @Unique
    private boolean confluence$enabled = true;

    @Override
    public void confluence$setEnabled(boolean enabled) {
        this.confluence$enabled = enabled;
    }

    @Override
    public boolean confluence$isEnabled() {
        return confluence$enabled;
    }

    /**
     * Minecraft 26.4 replaced MobEffectInstance#save/load with CODEC.
     * Wrap the codec so the Confluence enabled flag survives entity save/load.
     */
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void confluence$extendCodec(CallbackInfo ci) {
        Codec<MobEffectInstance> original = CODEC;
        Encoder<MobEffectInstance> encoder = new Encoder<>() {
            @Override
            public <T> DataResult<T> encode(MobEffectInstance input, DynamicOps<T> ops, T prefix) {
                return original.encode(input, ops, prefix).flatMap(encoded ->
                        ops.mergeToMap(
                                encoded,
                                ops.createString("confluence:is_enabled"),
                                ops.createBoolean(ILibMobEffectInstance.of(input).confluence$isEnabled())
                        )
                );
            }
        };
        Decoder<MobEffectInstance> decoder = new Decoder<>() {
            @Override
            public <T> DataResult<Pair<MobEffectInstance, T>> decode(DynamicOps<T> ops, T input) {
                boolean enabled = ops.get(input, "confluence:is_enabled")
                        .flatMap(ops::getBooleanValue)
                        .result()
                        .orElse(true);
                return original.decode(ops, input).map(pair -> pair.mapFirst(effect -> {
                    ILibMobEffectInstance.of(effect).confluence$setEnabled(enabled);
                    return effect;
                }));
            }
        };
        CODEC = Codec.of(encoder, decoder);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/effect/MobEffectInstance;)V", at = @At("TAIL"))
    private void confluence$copyEnabled(MobEffectInstance copy, CallbackInfo ci) {
        confluence$setEnabled(ILibMobEffectInstance.of(copy).confluence$isEnabled());
    }

    @ModifyExpressionValue(method = "tickServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffect;shouldApplyEffectTickThisTick(II)Z"))
    private boolean confluence$skipDisabledEffectTick(boolean original) {
        if (!confluence$enabled) {
            return false;
        }
        return original;
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void confluence$merge(MobEffectInstance other, CallbackInfoReturnable<Boolean> cir) {
        if (!ILibMobEffectInstance.of(other).confluence$isEnabled()) {
            confluence$setEnabled(false);
        } else if (!confluence$isEnabled() && !LibUtils.isSwitchableEffect(other)) {
            confluence$setEnabled(true);
        }
    }
}
