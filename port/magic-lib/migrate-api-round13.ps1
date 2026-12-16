param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'util\LibGuiUtils.java'
$old = [IO.File]::ReadAllText($file)
$new = [regex]::Replace($old,'(?s)        RenderSystem\.setShaderTexture\(0, atlasLocation\);.*?BufferUploader\.drawWithShader\(bufferBuilder\.buildOrThrow\(\)\);',@'
        if (x1 == x2 || y1 == y2) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x1, y1);
            pose.scale(x2 - x1, y2 - y1);
            guiGraphics.blit(atlasLocation, 0, 0, 1, 1, minU, maxU, minV, maxV);
        } finally {
            pose.popMatrix();
        }
'@)
# Explicit affine embedding for the overload that accepts a vertex consumer.
$new = $new.Replace('new org.joml.Matrix4f().set(guiGraphics.pose())','guiPoseMatrix(guiGraphics)')
if (!$new.Contains('private static org.joml.Matrix4f guiPoseMatrix(')) {
    $new = $new.TrimEnd()
    $new = $new.Substring(0,$new.Length-1) + @'

    private static org.joml.Matrix4f guiPoseMatrix(GuiGraphicsExtractor graphics) {
        var p = graphics.pose();
        return new org.joml.Matrix4f()
                .m00(p.m00()).m01(p.m01())
                .m10(p.m10()).m11(p.m11())
                .m30(p.m20()).m31(p.m21());
    }
}
'@
}
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
$file = Join-Path $src 'mixed\ILibAbstractContainerScreen.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('instance.blitSprite(TAB_ITEMS,','instance.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, TAB_ITEMS,')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8) }
Write-Host 'Updated atlas extraction and grouped inventory sprite calls.'
Write-Host 'Legacy Z ordering, sprite manager access, custom RenderType and translucency require further work. No custom rendering methods removed.'
