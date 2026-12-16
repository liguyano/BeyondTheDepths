package org.confluence.lib.api.animation.third_person;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;

public class PlayerAnimationState implements GeoRenderState {
    private final PlayerGeoAnimatable animatable;
    private final java.util.Map<DataTicket<?>, Object> frameData = new java.util.HashMap<>();
    private AnimationTest<PlayerGeoAnimatable> activeTest;

    public PlayerGeoAnimatable getAnimatable() { return animatable; }

    @Override
    public java.util.Map<DataTicket<?>, Object> getDataMap() { return frameData; }

    @Override
    public double getAnimatableAge() { return animatable.player.tickCount + partialTick; }

    public <D> void setData(DataTicket<D> ticket, D value) { addGeckolibData(ticket, value); }
    public <D> D getData(DataTicket<D> ticket) { return getGeckolibData(ticket); }

    PlayState invoke(AddPlayerGeoModelEvent.PlayerAnimationStateHandler handler, AnimationTest<PlayerGeoAnimatable> test) {
        AnimationTest<PlayerGeoAnimatable> previous = activeTest;
        activeTest = test;
        try {
            return handler.handle(this);
        } finally {
            activeTest = previous;
        }
    }

    private AnimationTest<PlayerGeoAnimatable> activeTest() {
        return java.util.Objects.requireNonNull(activeTest, "Animation controller callback is not active");
    }

    public AnimationController<PlayerGeoAnimatable> getController() { return activeTest().controller(); }
    public void setAnimation(RawAnimation animation) { activeTest().setAnimation(animation); }
    public PlayState setAndContinue(RawAnimation animation) { return activeTest().setAndContinue(animation); }
    public boolean isCurrentAnimation(RawAnimation animation) { return activeTest().isCurrentAnimation(animation); }
    public boolean isCurrentAnimationStage(String name) { return activeTest().isCurrentAnimationStage(name); }
    public void setControllerSpeed(float speed) { activeTest().setControllerSpeed(speed); }
    /// 攻击请求超过该 tick 数仍未被消费就丢弃，避免玩家未被渲染（被剔除/第一人称）时延迟播放
    private static final int ATTACK_REQUEST_TIMEOUT = 5;

    private float limbSwing;
    private float limbSwingAmount;
    private boolean isMoving;
    private float partialTick;

    /// 攻击动作序列是否正在播放，由 {@link AddPlayerGeoModelEvent.PlayerAnimationStateHandler} 维护
    public boolean isAttacking;

    /// 是否收到了一次待播放的攻击请求
    private boolean attackRequested;
    private int attackRequestTick;

    public ModelPropertiesCallback headCallback = PlayerAnimationState::allStack;
    public ModelPropertiesCallback torsoCallback = PlayerAnimationState::scaleStack;
    public ModelPropertiesCallback rightArmCallback = PlayerAnimationState::scaleStack;
    public ModelPropertiesCallback leftArmCallback = PlayerAnimationState::scaleStack;
    public ModelPropertiesCallback rightLegCallback = this::legStack;
    public ModelPropertiesCallback leftLegCallback = this::legStack;
    public ModelPropertiesCallback capeCallback = PlayerAnimationState::allStack;
    public ModelPropertiesCallback bodyCallback = PlayerAnimationState::allStack;

    public static void allStack(ModelPart part, GeoBone bone) {
        ModelPropertiesCallback.pos(part, bone, true);
        ModelPropertiesCallback.rot(part, bone, true);
        ModelPropertiesCallback.scale(part, bone, true);
    }

    public static void scaleStack(ModelPart part, GeoBone bone) {
        ModelPropertiesCallback.pos(part, bone, false);
        ModelPropertiesCallback.rot(part, bone, false);
        ModelPropertiesCallback.scale(part, bone, true);
    }

    public void legStack(ModelPart part, GeoBone bone) {
        ModelPropertiesCallback.pos(part, bone, true);
        ModelPropertiesCallback.scale(part, bone, true);
        if (!isMoving()) {
            ModelPropertiesCallback.rot(part, bone, false);
        }
    }

    public PlayerAnimationState(PlayerGeoAnimatable animatable) {
        this.animatable = animatable;
    }

    /// 请求播放一次攻击动画，由 {@link AddPlayerGeoModelEvent.PlayerAnimationStateHandler} 在渲染时消费
    public void requestAttack() {
        this.attackRequested = true;
        this.attackRequestTick = getAnimatable().player.tickCount;
    }

    /// 消费一次待播放的攻击请求，没有请求时返回 false
    public boolean consumeAttackRequest() {
        if (!attackRequested) return false;
        attackRequested = false;
        return true;
    }

    /// 清空攻击状态。切换武器（动画组）后，上一次的动画进度与未消费的请求都不应残留
    public void resetAttack() {
        this.isAttacking = false;
        this.attackRequested = false;
    }

    public void update(float partialTick) {
        this.partialTick = partialTick;
        this.isMoving = false;
        AbstractClientPlayer player = getAnimatable().player;
        if (attackRequested && player.tickCount - attackRequestTick > ATTACK_REQUEST_TIMEOUT) {
            attackRequested = false;
        }
        Vec3 velocity = player.getDeltaMovement();
        if ((Math.abs(velocity.x) + Math.abs(velocity.z)) * 0.5 > 0) {
            boolean shouldSit = player.isPassenger() && player.getVehicle() != null;
            if (!shouldSit && player.isAlive()) {
                this.limbSwingAmount = Math.min(1, player.walkAnimation.speed(partialTick));
                this.limbSwing = player.walkAnimation.position(partialTick);
                if (player.isBaby()) {
                    this.limbSwing *= 3f;
                }
                if (limbSwingAmount != 0) {
                    this.isMoving = true;
                }
            }
        }
        addGeckolibData(DataTickets.TICK, (double) player.tickCount + partialTick);
        addGeckolibData(DataTickets.PARTIAL_TICK, partialTick);
        addGeckolibData(DataTickets.IS_MOVING, isMoving);
        addGeckolibData(DataTickets.VELOCITY, velocity);
        addGeckolibData(DataTickets.ANIMATABLE_INSTANCE_ID, (long) player.getId());
        addGeckolibData(DataTickets.ANIMATABLE_MANAGER, animatable.getManager());
        addGeckolibData(DataTickets.POSITION, player.position());
        addGeckolibData(DataTickets.ANIMATABLE_CLASS, animatable.getClass());
    }

    @Override
    public float getPartialTick() {
        return partialTick;
    }
    public boolean isMoving() {
        return isMoving;
    }
    public float getLimbSwing() {
        return limbSwing;
    }
    public float getLimbSwingAmount() {
        return limbSwingAmount;
    }

    @FunctionalInterface
    public interface ModelPropertiesCallback {
        void update(ModelPart part, GeoBone bone);

        static void pos(ModelPart part, GeoBone bone, boolean stack) {
            if (stack) {
                part.x += PlayerBoneTransforms.snapshot(bone).getTranslateX();
                part.y -= PlayerBoneTransforms.snapshot(bone).getTranslateY();
                part.z += PlayerBoneTransforms.snapshot(bone).getTranslateZ();
            } else {
                PartPose ip = part.getInitialPose();
                part.x = ip.x() + PlayerBoneTransforms.snapshot(bone).getTranslateX();
                part.y = ip.y() - PlayerBoneTransforms.snapshot(bone).getTranslateY();
                part.z = ip.z() + PlayerBoneTransforms.snapshot(bone).getTranslateZ();
            }
        }

        static void rot(ModelPart part, GeoBone bone, boolean stack) {
            if (stack) {
                part.xRot -= PlayerBoneTransforms.snapshot(bone).getRotX();
                part.yRot -= PlayerBoneTransforms.snapshot(bone).getRotY();
                part.zRot += PlayerBoneTransforms.snapshot(bone).getRotZ();
            } else {
                PartPose ip = part.getInitialPose();
                part.xRot = ip.xRot() - PlayerBoneTransforms.snapshot(bone).getRotX();
                part.yRot = ip.yRot() - PlayerBoneTransforms.snapshot(bone).getRotY();
                part.zRot = ip.zRot() + PlayerBoneTransforms.snapshot(bone).getRotZ();
            }
        }

        static void scale(ModelPart part, GeoBone bone, boolean stack) {
            if (stack) {
                part.xScale *= PlayerBoneTransforms.snapshot(bone).getScaleX();
                part.yScale *= PlayerBoneTransforms.snapshot(bone).getScaleY();
                part.zScale *= PlayerBoneTransforms.snapshot(bone).getScaleZ();
            } else {
                part.xScale = PlayerBoneTransforms.snapshot(bone).getScaleX();
                part.yScale = PlayerBoneTransforms.snapshot(bone).getScaleY();
                part.zScale = PlayerBoneTransforms.snapshot(bone).getScaleZ();
            }
        }
    }
}
