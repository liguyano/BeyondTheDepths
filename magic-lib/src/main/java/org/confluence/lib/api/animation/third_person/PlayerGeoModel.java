package org.confluence.lib.api.animation.third_person;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.model.GeoModel;

public class PlayerGeoModel extends GeoModel<PlayerGeoAnimatable> {
    private boolean updated;
    private final java.util.List<com.geckolib.animation.state.BoneSnapshot> frame = new java.util.ArrayList<>();
    private com.geckolib.renderer.base.BoneSnapshots snapshots;

    public void updateFrame(PlayerGeoAnimatable animatable, PlayerAnimationState state, PlayerModel model, float partialTick) {
        frame.clear();
        snapshots = com.geckolib.renderer.base.BoneSnapshots.createForModel(getBakedModel(getModelResource(state)), frame);
        state.update(partialTick);
        AnimationProcessor.extractControllerStates(animatable, state, this);
        var controllers = state.getGeckolibData(com.geckolib.constant.DataTickets.ANIMATION_CONTROLLER_STATES);
        if (controllers != null) {
            for (var controller : controllers) {
                AnimationProcessor.createBoneSnapshots(controller, snapshots);
            }
        }
        for (String name : new String[]{"head","torso","right_arm","left_arm","right_leg","left_leg","right_item","left_item","cape","body"}) {
            snapshots.get(name);
        }
        withFrame(() -> update(state, model));
    }

    private void withFrame(Runnable action) {
        try {
            for (var snapshot : frame) snapshot.apply();
            action.run();
        } finally {
            for (var snapshot : frame) snapshot.cleanup();
        }
    }

    private GeoBone frameBone(String name) {
        return snapshots.get(name).map(com.geckolib.animation.state.BoneSnapshot::getBone).orElse(null);
    }

    public void applyFrameItemBone(PoseStack poseStack, GeoBone bone) {
        withFrame(() -> applyItemBone(poseStack, bone));
    }
    private @Nullable GeoBone rightItem;
    private @Nullable GeoBone leftItem;

    @Override
    public Identifier getModelResource(com.geckolib.renderer.base.GeoRenderState renderState) {
        PlayerGeoAnimatable animatable = ((PlayerAnimationState) renderState).getAnimatable();
        if (animatable.currentGroup == null) {
            throw new UnsupportedOperationException();
        }
        return animatable.currentGroup.model();
    }

    @Override
    public Identifier getTextureResource(com.geckolib.renderer.base.GeoRenderState renderState) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Identifier getAnimationResource(PlayerGeoAnimatable animatable) {
        if (animatable.currentGroup == null) {
            throw new UnsupportedOperationException();
        }
        return animatable.currentGroup.animation();
    }

    public @Nullable GeoBone getItem(HumanoidArm arm) {
        return arm == HumanoidArm.RIGHT ? rightItem : leftItem;
    }

    public void reset(PlayerModel vanillaModel) {
        if (updated) {
            this.leftItem = null;
            this.rightItem = null;
            vanillaModel.head.resetPose();
            vanillaModel.hat.resetPose();
            vanillaModel.body.resetPose();
            vanillaModel.jacket.resetPose();
            vanillaModel.rightArm.resetPose();
            vanillaModel.rightSleeve.resetPose();
            vanillaModel.leftArm.resetPose();
            vanillaModel.leftSleeve.resetPose();
            vanillaModel.rightLeg.resetPose();
            vanillaModel.rightPants.resetPose();
            vanillaModel.leftLeg.resetPose();
            vanillaModel.leftPants.resetPose();
            this.updated = false;
        }
    }

    // todo 鞘翅 (elytra)
    public void update(PlayerAnimationState state, PlayerModel model) {

        GeoBone head = frameBone("head");
        if (head != null) {
            state.headCallback.update(model.head, head);
            state.headCallback.update(model.hat, head);
        }
        GeoBone torso = frameBone("torso");
        if (torso != null) {
            state.torsoCallback.update(model.body, torso);
            state.torsoCallback.update(model.jacket, torso);
        }
        GeoBone rightArm = frameBone("right_arm");
        if (rightArm != null) {
            state.rightArmCallback.update(model.rightArm, rightArm);
            state.rightArmCallback.update(model.rightSleeve, rightArm);
        }
        GeoBone leftArm = frameBone("left_arm");
        if (leftArm != null) {
            state.leftArmCallback.update(model.leftArm, leftArm);
            state.leftArmCallback.update(model.leftSleeve, leftArm);
        }
        GeoBone rightLeg = frameBone("right_leg");
        if (rightLeg != null) {
            state.rightLegCallback.update(model.rightLeg, rightLeg);
            state.rightLegCallback.update(model.rightPants, rightLeg);
        }
        GeoBone leftLeg = frameBone("left_leg");
        if (leftLeg != null) {
            state.leftLegCallback.update(model.leftLeg, leftLeg);
            state.leftLegCallback.update(model.leftPants, leftLeg);
        }
        // right item / left item
        // 物品骨骼无法直接作用到原版 ModelPart 上，这里仅暂存，
        // 由 PlayerModel#translateToHand 的 mixin 在渲染手持物品时叠加其位姿
        this.rightItem = frameBone("right_item");
        this.leftItem = frameBone("left_item");
        // Minecraft 26.4 moved the cape into a separate PlayerCapeModel.
        // It is no longer part of PlayerModel; cape animation must be applied
        // from the dedicated cape render layer in a follow-up migration.
        // elytra
        GeoBone body = frameBone("body");
        if (body != null) {
            state.bodyCallback.update(model.head, body);
            state.bodyCallback.update(model.hat, body);
            state.bodyCallback.update(model.body, body);
            state.bodyCallback.update(model.jacket, body);
            state.bodyCallback.update(model.rightArm, body);
            state.bodyCallback.update(model.rightSleeve, body);
            state.bodyCallback.update(model.leftArm, body);
            state.bodyCallback.update(model.leftSleeve, body);
            state.bodyCallback.update(model.rightLeg, body);
            state.bodyCallback.update(model.rightPants, body);
            state.bodyCallback.update(model.leftLeg, body);
            state.bodyCallback.update(model.leftPants, body);
        }
        this.updated = true;
    }

    public static void applyItemBone(PoseStack poseStack, GeoBone bone) {
        GeoBone parent = bone.parent();
        float pivotX;
        float pivotY;
        float pivotZ;
        if (parent == null) {
            pivotX = 0;
            pivotY = 0;
            pivotZ = 0;
        } else {
            pivotX = parent.pivotX() - bone.pivotX();
            pivotY = -(bone.pivotY() - parent.pivotY());
            pivotZ = bone.pivotZ() - parent.pivotZ();
        }

        poseStack.translate(PlayerBoneTransforms.snapshot(bone).getTranslateX() / 16.0F, -PlayerBoneTransforms.snapshot(bone).getTranslateY() / 16.0F, PlayerBoneTransforms.snapshot(bone).getTranslateZ() / 16.0F);
        poseStack.translate(pivotX / 16.0F, pivotY / 16.0F, pivotZ / 16.0F);
        if (PlayerBoneTransforms.snapshot(bone).getRotX() != 0.0F) {
            poseStack.rotate(Axis.XP.rotation(-PlayerBoneTransforms.snapshot(bone).getRotX()));
        }
        if (PlayerBoneTransforms.snapshot(bone).getRotY() != 0.0F) {
            poseStack.rotate(Axis.YP.rotation(-PlayerBoneTransforms.snapshot(bone).getRotY()));
        }
        if (PlayerBoneTransforms.snapshot(bone).getRotZ() != 0.0F) {
            poseStack.rotate(Axis.ZP.rotation(PlayerBoneTransforms.snapshot(bone).getRotZ()));
        }
        poseStack.scale(PlayerBoneTransforms.snapshot(bone).getScaleX(), PlayerBoneTransforms.snapshot(bone).getScaleY(), PlayerBoneTransforms.snapshot(bone).getScaleZ());
        poseStack.translate(-pivotX / 16.0F, -pivotY / 16.0F, -pivotZ / 16.0F);
    }
}
