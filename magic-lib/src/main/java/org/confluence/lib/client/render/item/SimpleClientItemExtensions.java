package org.confluence.lib.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * Small 26.4-compatible IClientItemExtensions implementation.
 *
 * Custom item rendering is no longer provided by IClientItemExtensions in
 * Minecraft 26.4; item visuals must be implemented by the client item-model
 * pipeline. This class therefore retains hand transforms and arm poses only.
 */
public class SimpleClientItemExtensions implements IClientItemExtensions {
    protected HandTransformPredicate handTransformPredicate = IClientItemExtensions.super::applyCustomHandTransform;
    protected ArmPoseGetter armPoseGetter = IClientItemExtensions.super::getArmPose;

    public SimpleClientItemExtensions handTransform(boolean force) {
        this.handTransformPredicate = (poseStack, playerState, arm, itemInHand, partialTick, equipProcess, swingProcess) -> force;
        return this;
    }

    public SimpleClientItemExtensions handTransform(HandTransformPredicate predicate) {
        this.handTransformPredicate = predicate;
        return this;
    }

    public SimpleClientItemExtensions armPose(HumanoidModel.ArmPose armPose) {
        this.armPoseGetter = (living, hand, itemStack) -> armPose;
        return this;
    }

    public SimpleClientItemExtensions armPose(ArmPoseGetter getter) {
        this.armPoseGetter = getter;
        return this;
    }

    @Override
    public boolean applyCustomHandTransform(PoseStack poseStack, PlayerRenderState playerRenderState, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess) {
        return handTransformPredicate.force(poseStack, playerRenderState, arm, itemInHand, partialTick, equipProcess, swingProcess);
    }

    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
        return armPoseGetter.get(entityLiving, hand, itemStack);
    }

    @FunctionalInterface
    public interface HandTransformPredicate {
        boolean force(PoseStack poseStack, PlayerRenderState playerRenderState, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess);
    }

    @FunctionalInterface
    public interface ArmPoseGetter {
        @Nullable HumanoidModel.ArmPose get(LivingEntity living, InteractionHand hand, ItemStack itemStack);
    }
}
