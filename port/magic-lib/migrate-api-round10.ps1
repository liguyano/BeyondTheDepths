param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'common\recipe\SimpleRecipeSerializer.java'
$old = [IO.File]::ReadAllText($file)
if ($old.Contains('implements RecipeSerializer<T>')) {
    $new = $old.Replace(' implements RecipeSerializer<T>', '')
    $new = [regex]::Replace($new,'(?m)^[ \t]*@Override[ \t]*\r?\n','')
    $new = $new.Replace('private MapCodec<T> codec;', 'private RecipeSerializer<T> serializer;' + [Environment]::NewLine + '    private MapCodec<T> codec;')
    $new = $new.TrimEnd()
    $new = $new.Substring(0,$new.Length-1) + @'

    public final synchronized RecipeSerializer<T> serializer() {
        if (serializer == null) {
            serializer = new RecipeSerializer<>(codec(), streamCodec());
        }
        return serializer;
    }
}
'@
    [IO.File]::WriteAllText($file,$new,$utf8)
    Write-Host 'Ported SimpleRecipeSerializer; downstream registrations must call serializer().'
}
$count = 0
Get-ChildItem $src -Filter '*.java' -Recurse | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old
    if ($_.Name -eq 'VisualEffects.java' -or $_.Name -eq 'PlayerGeoFirstPersonHand.java') {
        $new = $new.Replace('.getMainCamera()', '.mainCamera()')
    }
    if ($_.Name -eq 'PlayerGeoFirstPersonHand.java') {
        $new = [regex]::Replace($new,'poseStack\.mulPose\(new org\.joml\.Matrix4f\(\)\.rotation\((.*)\)\);','poseStack.rotate($1);')
    }
    if ($_.Name -eq 'PlayerGeoModel.java') {
        $new = $new.Replace('AnimationProcessor<PlayerGeoAnimatable>', 'AnimationProcessor')
        $new = [regex]::Replace($new,'poseStack\.mulPose\((Axis\.[XYZ][PN]\.rotation(?:Degrees)?\(.*\))\);','poseStack.rotate($1);')
    }
    if ($_.Name -eq 'EitherAmountContainerScreen4x.java') {
        $new = $new.Replace('import com.mojang.blaze3d.vertex.PoseStack;', 'import org.joml.Matrix3x2fStack;')
        $new = $new.Replace('PoseStack pose = guiGraphics.pose();','Matrix3x2fStack pose = guiGraphics.pose();')
        $new = $new.Replace('pose.pushPose();','pose.pushMatrix();').Replace('pose.popPose();','pose.popMatrix();')
        $new = $new.Replace('pose.translate(titleLabelX, titleLabelY, 0);','pose.translate(titleLabelX, titleLabelY);')
        $new = $new.Replace('pose.scale(titleScale, titleScale, titleScale);','pose.scale(titleScale, titleScale);')
        $new = $new.Replace('guiGraphics.drawString(', 'guiGraphics.text(')
    }
    if ($_.Name -eq 'CrossDustParticle.java') {
        $new = $new.Replace('double xSpeed, double ySpeed, double zSpeed) {','double xSpeed, double ySpeed, double zSpeed, net.minecraft.util.RandomSource random) {')
    }
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$utf8)
        $count++
        Write-Host "Updated $($_.Name)"
    }
}
Write-Host "Updated $count additional files."
# Export protected methods and inner classes needed for the next functional ports.
$cp = ((Get-Content (Join-Path $root 'port-classpath.txt')) | Where-Object { $_ }) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$names = @('SingleQuadParticle','Particle','ParticleRenderType','SpriteSet','ParticleProvider','ParticleEngine','GuiPipeline','GuiGraphicsExtractor','GuiGraphicsExtractorExtension','GuiRenderState','AbstractContainerScreen','Screen','MouseButtonEvent','Slot','GuiSpriteScaling','TextureAtlasSprite','GeoBone','BoneSnapshot','BoneSnapshots','GeoModel','AnimationProcessor','AnimationTest','AnimationController','GeoRenderState','AvatarRenderer','LivingEntityRenderer','EntityRenderDispatcher','PlayerSkin','RenderHandEvent','FirstPersonHandsAndItemsRenderer','SubmitNodeCollector','TextureSetup','AddClientReloadListenersEvent','DataTickets','AnimatableManager','GeoAnimatable')
$classes = @($index | Where-Object { $names -contains ($_ -split '\.')[-1] })
$classes += 'com.geckolib.animation.AnimationController$AnimationStateHandler'
$out = Join-Path $root 'port-api-protected.txt'
$report = New-Object System.Text.StringBuilder
foreach ($fq in ($classes | Sort-Object -Unique)) {
    [void]$report.AppendLine("===== $fq =====")
    $sig = (& $javap -classpath $cp -protected $fq 2>&1 | Out-String)
    [void]$report.AppendLine($sig)
}
[IO.File]::WriteAllText($out,$report.ToString(),$utf8)
Write-Host "Exported $out"
Write-Host 'Partial migration only: particle rendering, screen lifecycle and animation state still require porting.'
