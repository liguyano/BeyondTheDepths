param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$helper = Join-Path $src 'api\animation\third_person\PlayerBoneTransforms.java'
[IO.File]::WriteAllText($helper,@'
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
'@,$utf8)
$count = 0
Get-ChildItem (Join-Path $src 'api\animation') -Recurse -Filter '*.java' | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old
    if ($_.Name -in @('PlayerGeoModel.java','PlayerAnimationState.java','CameraAnimation.java')) {
        $new = [regex]::Replace($new,'\b(bone|parent)\.get(Pivot[XYZ]|Parent)\(\)',{
            param($m)
            $s = $m.Groups[2].Value
            return $m.Groups[1].Value + '.' + $s.Substring(0,1).ToLowerInvariant() + $s.Substring(1) + '()'
        })
        $new = [regex]::Replace($new,'\b(bone|cameraBone)\.get(Pos|Rot|Scale)([XYZ])\(\)',{
            param($m)
            $kind = $m.Groups[2].Value
            if ($kind -eq 'Pos') { $kind = 'Translate' }
            return 'PlayerBoneTransforms.snapshot(' + $m.Groups[1].Value + ').get' + $kind + $m.Groups[3].Value + '()'
        })
        if ($_.Name -eq 'CameraAnimation.java' -and !$new.Contains('import org.confluence.lib.api.animation.third_person.PlayerBoneTransforms;')) {
            $new = $new.Replace('import com.geckolib.cache.model.GeoBone;', 'import com.geckolib.cache.model.GeoBone;'+[Environment]::NewLine+'import org.confluence.lib.api.animation.third_person.PlayerBoneTransforms;')
        }
    }
    if ($new -cne $old) { [IO.File]::WriteAllText($_.FullName,$new,$utf8); $count++ }
}
Write-Host "Updated $count animation sources and added snapshot accessor."
Write-Host 'IMPORTANT: this is an intermediate patch, not a runnable animation implementation. The controller must generate and apply snapshots before callbacks, then clean them up. No default identity snapshot is substituted.'
