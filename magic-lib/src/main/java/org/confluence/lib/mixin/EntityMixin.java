package org.confluence.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.mixed.ILibEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin implements ILibEntity {
    @Shadow
    public abstract EntityDimensions getDimensions(Pose pose);

    @Shadow
    public abstract Pose getPose();

    @Shadow
    protected abstract BlockPos getOnPos(float yOffset);

    @Shadow
    public double fallDistance;
    @Shadow
    public boolean verticalCollisionBelow;
    @Shadow
    public boolean verticalCollision;
    @Unique
    private boolean confluence$isShouldRot = false;
    @Unique
    private float confluence$dimensionHeight = 0.0F;

    @Override
    public void confluence$setShouldRot(boolean bool) {
        this.confluence$isShouldRot = bool;
    }

    @Override
    public boolean confluence$isShouldRot() {
        return confluence$isShouldRot;
    }

    @Override
    public float confluence$getDimensionHeight() {
        return confluence$dimensionHeight;
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void cacheDimensionHeight(CallbackInfo ci) {
        this.confluence$dimensionHeight = confluence$isShouldRot ? getDimensions(getPose()).height() : 0.0F;
    }

    @ModifyReturnValue(method = "getOnPosLegacy", at = @At("RETURN"))
    private BlockPos getOnPosAbove(BlockPos original) {
        if (confluence$isShouldRot) {
            return getOnPos(-(confluence$dimensionHeight + 0.2F));
        }
        return original;
    }

    @WrapOperation(method = "checkSupportingBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB getBoundingBox(Entity instance, Operation<AABB> original) {
        AABB aabb = original.call(instance);
        if (confluence$isShouldRot) {
            return new AABB(aabb.minX, aabb.maxY + Mth.EPSILON, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ);
        }
        return aabb;
    }

    @WrapMethod(method = "updateFallDistanceAndCheckFallDamage")
    private void confluence$reverseFallDistance(double movementY, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos, Operation<Void> original) {
        if (confluence$isShouldRot) {
            if (!onGround && movementY <= 0.0) this.fallDistance = 0.0;
            original.call(-movementY, onGround, state, pos);
        } else {
            original.call(movementY, onGround, state, pos);
        }
    }

    @ModifyArg(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"), index = 2)
    private double modifyParticlePosY(double y) {
        if (confluence$isShouldRot) {
            return y - 0.2 + confluence$dimensionHeight;
        }
        return y;
    }

    @ModifyArg(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"), index = 5)
    private double modifyParticleSpeedY(double y) {
        return confluence$isShouldRot ? -y : y;
    }

    @Inject(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;verticalCollisionBelow:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void flip(MoverType type, Vec3 pos, CallbackInfo ci) {
        if (ILibEntity.of(confluence$self()).confluence$isShouldRot()) {
            this.verticalCollisionBelow = verticalCollision && pos.y > 0.0;
        }
    }
}
