param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$tuple = Join-Path $src 'org\confluence\lib\util\Tuple.java'
if (!(Test-Path $tuple)) {
[IO.File]::WriteAllText($tuple,@'
package org.confluence.lib.util;

/** Mutable pair preserving the legacy Tuple accessor contract. */
public final class Tuple<A, B> {
    private A a;
    private B b;

    public Tuple(A a, B b) {
        this.a = a;
        this.b = b;
    }

    public A getA() { return a; }
    public B getB() { return b; }
    public void setA(A a) { this.a = a; }
    public void setB(B b) { this.b = b; }
}
'@,$utf8)
}
$count = 0
Get-ChildItem $src -Recurse -Filter '*.java' | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old.Replace('import net.minecraft.util.Tuple;', 'import org.confluence.lib.util.Tuple;')
    if ($_.Name -eq 'PlayerGeoFirstPersonHand.java') {
        $new = $new.Replace('poseStack.mulPose(camera.rotation().conjugate(new Quaternionf()));','poseStack.mulPose(new org.joml.Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf())));')
        $new = $new.Replace('poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));','poseStack.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(180.0F - bodyRot)));')
        $new = $new.Replace('poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));','poseStack.mulPose(new org.joml.Matrix4f().rotation(Axis.XP.rotationDegrees(-90.0F)));')
        $new = $new.Replace('poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));','poseStack.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(180.0F)));')
    }
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$utf8)
        $count++
    }
}
Write-Host "Updated $count source files."
Write-Host 'Tuple public API now uses the library namespace; downstream mods must update imports as well.'
Write-Host 'Quaternion conversions preserve rotation mathematically; rendering and normal matrices require runtime validation.'
