param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib\api\animation\third_person'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'PlayerAnimationState.java'
$old = [IO.File]::ReadAllText($file)
if ($old.Contains('extends AnimationState<PlayerGeoAnimatable>')) {
    $new = $old.Replace('import software.bernie.geckolib.animation.AnimationState;', @'
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.dataticket.DataTicket;
'@)
    $new = $new.Replace('extends AnimationState<PlayerGeoAnimatable>', 'implements GeoRenderState')
    $new = $new.Replace('super(animatable, 0, 0, 0, false);', 'this.animatable = animatable;')
    $new = [regex]::Replace($new,'(?m)^\s*@Override\s*\r?\n(?=    public (?:float getLimbSwing|boolean isMoving|float getLimbSwingAmount))','')
    $new = $new.Replace('setData(DataTickets.TICK, (double) player.tickCount + partialTick);', @'
addGeckolibData(DataTickets.TICK, (double) player.tickCount + partialTick);
        addGeckolibData(DataTickets.PARTIAL_TICK, partialTick);
        addGeckolibData(DataTickets.IS_MOVING, isMoving);
        addGeckolibData(DataTickets.VELOCITY, velocity);
        addGeckolibData(DataTickets.ANIMATABLE_INSTANCE_ID, (long) player.getId());
        addGeckolibData(DataTickets.ANIMATABLE_MANAGER, animatable.getManager());
        addGeckolibData(DataTickets.POSITION, player.position());
        addGeckolibData(DataTickets.ANIMATABLE_CLASS, animatable.getClass());
'@)
    $new = $new.Replace('public class PlayerAnimationState implements GeoRenderState {', @'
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
'@)
    [IO.File]::WriteAllText($file,$new,$utf8)
}
$file = Join-Path $src 'AddPlayerGeoModelEvent.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('import software.bernie.geckolib.animation.AnimationState;', 'import com.geckolib.animation.state.AnimationTest;')
$new = $new.Replace('handle(AnimationState<PlayerGeoAnimatable> state)', 'handle(AnimationTest<PlayerGeoAnimatable> state)')
$new = $new.Replace('return handle((PlayerAnimationState) state);', 'return state.animatable().state.invoke(this, state);')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
$file = Join-Path $src 'PlayerGeoAnimatable.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('new AnimationController<>(this, CONTROLLER_NAME, state ->', 'new AnimationController<PlayerGeoAnimatable>(CONTROLLER_NAME, state ->')
$new = [regex]::Replace($new,'(?m)^    @Override\r?\n(?=    public double getTick\()', '')
$new = $new.Replace('import net.minecraft.client.renderer.entity.player.PlayerRenderer;', 'import net.minecraft.client.renderer.entity.player.AvatarRenderer;')
$new = $new.Replace('((PlayerRenderer)', '((AvatarRenderer)')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
$file = Join-Path $src 'PlayerGeoModel.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('getModelResource(PlayerGeoAnimatable animatable) {', "getModelResource(com.geckolib.renderer.base.GeoRenderState renderState) {"+[Environment]::NewLine+'        PlayerGeoAnimatable animatable = ((PlayerAnimationState) renderState).getAnimatable();')
$new = $new.Replace('getTextureResource(PlayerGeoAnimatable animatable)', 'getTextureResource(com.geckolib.renderer.base.GeoRenderState renderState)')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
$file = Join-Path $src 'PlayerGeoAnimatable.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('model.getModelResource(this)', 'model.getModelResource(state)')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
Write-Host 'Migrated persistent player state and controller callback adapters.'
Write-Host 'Intermediate patch: snapshot generation, application/cleanup, held-item/cape render paths and ParticleStorm integration are still unresolved.'
Write-Host 'Compile and inspect diagnostics. Do not treat this patch as a runnable animation port.'
