param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'api\animation\third_person\PlayerGeoAnimatable.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('            model.getBakedModel(model.getModelResource(state)); // update processor
            state.update(partialTick);
            model.handleAnimations(this, player.getId(), state, partialTick);
            model.update(state, getVanillaModel());'.Replace("\n",[Environment]::NewLine), '            model.updateFrame(this, state, getVanillaModel(), partialTick);')
# Match either newline convention.
$new = [regex]::Replace($new,'model\.getBakedModel\(model\.getModelResource\(state\)\);[^\r\n]*\s+state\.update\(partialTick\);\s+model\.handleAnimations\(this, player\.getId\(\), state, partialTick\);\s+model\.update\(state, getVanillaModel\(\)\);','model.updateFrame(this, state, getVanillaModel(), partialTick);')
$new = $new.Replace('this.vanillaModel = ((AvatarRenderer)', 'this.vanillaModel = (PlayerModel) ((AvatarRenderer)')
[IO.File]::WriteAllText($file,$new,$utf8)
$file = Join-Path $src 'api\animation\third_person\PlayerGeoModel.java'
$old = [IO.File]::ReadAllText($file)
$new = $old
if (!$new.Contains('void updateFrame(')) {
$new = $new.Replace('    private boolean updated;',@'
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
'@)
$new = $new.Replace('        AnimationProcessor processor = getAnimationProcessor();','')
$new = $new.Replace('processor.getBone(', 'frameBone(')
[IO.File]::WriteAllText($file,$new,$utf8)
}
$file = Join-Path $src 'api\animation\first_person\use_third_person_animation\PlayerGeoFirstPersonHand.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('PlayerGeoModel.applyItemBone(poseStack, itemBone);','animatable.model.applyFrameItemBone(poseStack, itemBone);')
[IO.File]::WriteAllText($file,$new,$utf8)
$file = Join-Path $src 'mixin\integration\animation\ItemInHandLayerMixin.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('PlayerGeoModel.applyItemBone(poseStack, item);','player.confluence$getAnimatable().model.applyFrameItemBone(poseStack, item);')
[IO.File]::WriteAllText($file,$new,$utf8)
Write-Host 'Animation controller extraction and scoped snapshot application patched.'
Write-Host 'Cape model migration, render-state mixins, ParticleStorm and actual snapshot lifecycle tests remain outstanding.'
