package org.confluence.lib.api.animation.third_person;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.animation.state.BoneSnapshot;

/** Read the current frame, never mutate shared baked geometry. */
public final class PlayerBoneTransforms {
    private PlayerBoneTransforms() {}

    public static BoneSnapshot snapshot(GeoBone bone) {
        BoneSnapshot frame = bone.frameSnapshot;
        if (frame == null) {
            throw new IllegalStateException("Animation snapshot not applied for bone " + bone.name());
        }
        return frame;
    }
}