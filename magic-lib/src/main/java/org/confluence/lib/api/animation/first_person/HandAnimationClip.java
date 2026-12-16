package org.confluence.lib.api.animation.first_person;

import com.geckolib.cache.animation.Animation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.RawAnimation;

public record HandAnimationClip(String animation, LoopType loopType) {
    public HandAnimationClip {
        if (animation == null || animation.isBlank()) {
            throw new IllegalArgumentException("Animation name cannot be blank");
        }
    }

    public static HandAnimationClip playOnce(String animation) {
        return new HandAnimationClip(animation, LoopType.PLAY_ONCE);
    }

    public static HandAnimationClip loop(String animation) {
        return new HandAnimationClip(animation, LoopType.LOOP);
    }

    public RawAnimation rawAnimation() {
        return RawAnimation.begin().then(animation, loopType);
    }
}
