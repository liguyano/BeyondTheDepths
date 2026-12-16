package org.confluence.lib.api.animation.third_person;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.util.MutableHashedLinkedMap;
import org.confluence.lib.api.animation.first_person.use_third_person_animation.FirstPersonHandConfig;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.object.PlayState;

import java.util.function.Function;

public class AddPlayerGeoModelEvent extends Event implements IModBusEvent {
    private static final MutableHashedLinkedMap<Identifier, Function<Player, @Nullable Group>> groups = new MutableHashedLinkedMap<>();

    @ApiStatus.Internal
    public AddPlayerGeoModelEvent() {}

    public void add(Identifier id, Function<Player, @Nullable Group> handler) {
        groups.put(id, handler);
    }

    public void addFirst(Identifier id, Function<Player, @Nullable Group> handler) {
        groups.putFirst(id, handler);
    }

    public void addBefore(Identifier before, Identifier id, Function<Player, @Nullable Group> handler) {
        groups.putBefore(before, id, handler);
    }

    public void addAfter(Identifier after, Identifier id, Function<Player, @Nullable Group> handler) {
        groups.putAfter(after, id, handler);
    }

    @ApiStatus.Internal
    public static MutableHashedLinkedMap<Identifier, Function<Player, @Nullable Group>> getGroups() {
        return groups;
    }

    /// 一套玩家第三人称动画。{@code firstPerson} 非空时，同一套烘焙骨骼也会用于第一人称手部渲染。
    public record Group(
            Identifier model,
            Identifier animation,
            PlayerAnimationStateHandler handler,
            @Nullable FirstPersonHandConfig firstPerson
    ) {
        public Group(Identifier model, Identifier animation, PlayerAnimationStateHandler handler) {
            this(model, animation, handler, null);
        }
    }

    /// 攻击动画的约定：每帧先用 {@link PlayerAnimationState#consumeAttackRequest()} 检查是否有攻击请求，
    /// 返回 true 时开始播放攻击动作，并在动作播放完毕后把 {@link PlayerAnimationState#isAttacking} 置回 false。
    @FunctionalInterface
    public interface PlayerAnimationStateHandler extends AnimationController.AnimationStateHandler<PlayerGeoAnimatable> {
        PlayState handle(PlayerAnimationState state);

        @Override
        default PlayState handle(AnimationTest<PlayerGeoAnimatable> state) {
            return state.animatable().state.invoke(this, state);
        }
    }
}
