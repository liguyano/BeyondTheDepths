param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'client\screen\EitherAmountContainerScreen4x.java'
$old = [IO.File]::ReadAllText($file)
$new = $old
if ($new.Contains('protected void renderLabels(')) {
    $new = $new.Replace('import org.joml.Matrix3x2fStack;', "import org.joml.Matrix3x2fStack;"+[Environment]::NewLine+'import net.minecraft.client.gui.GuiPipeline;'+[Environment]::NewLine+'import net.minecraft.client.input.MouseButtonEvent;')
    $new = $new.Replace('protected void renderLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY)', 'protected void extractLabels(GuiGraphicsExtractor guiGraphics)')
    $new = $new.Replace('public void render(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick)', 'public void extractContents(GuiGraphicsExtractor guiGraphics)')
    $new = [regex]::Replace($new,'super\.render\(guiGraphics, mouseX, mouseY, partialTick\);\s*renderTooltip\(guiGraphics, mouseX, mouseY\);\s*menu\.resultSlot\.isActive = true;', "menu.resultSlot.isActive = true;"+[Environment]::NewLine+'        extractBackgroundTexture(guiGraphics);'+[Environment]::NewLine+'        super.extractContents(guiGraphics);')
    $new = [regex]::Replace($new,'@Override\s+protected void renderBg\(GuiGraphicsExtractor guiGraphics, float partialTick, int mouseX, int mouseY\)', 'protected void extractBackgroundTexture(GuiGraphicsExtractor guiGraphics)')
    $new = [regex]::Replace($new,'guiGraphics\.blit\(background, ([^;\r\n]+)\);','guiGraphics.blit(GuiPipeline.TEXTURED, background, $1, 256, 256);')
    $new = $new.Replace('public boolean mouseClicked(double mouseX, double mouseY, int button) {', "public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {"+[Environment]::NewLine+'        double mouseX = event.x(), mouseY = event.y();')
    $new = $new.Replace('return super.mouseClicked(mouseX, mouseY, button);','return super.mouseClicked(event, doubleClick);')
    $new = $new.Replace('public boolean mouseReleased(double mouseX, double mouseY, int button)', 'public boolean mouseReleased(MouseButtonEvent event)')
    $new = $new.Replace('return super.mouseReleased(mouseX, mouseY, button);','return super.mouseReleased(event);')
    $new = $new.Replace('SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)', 'SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)')
    [IO.File]::WriteAllText($file,$new,$utf8)
    Write-Host 'Migrated container extraction and input.'
}
$file = Join-Path $src 'util\LibGuiUtils.java'
$old = [IO.File]::ReadAllText($file)
$new = $old
if (!$new.Contains('import net.minecraft.client.gui.GuiPipeline;')) {
    $new = $new.Replace('import net.minecraft.client.gui.GuiGraphicsExtractor;', 'import net.minecraft.client.gui.GuiGraphicsExtractor;'+[Environment]::NewLine+'import net.minecraft.client.gui.GuiPipeline;')
}
$new = $new.Replace('fill(guiGraphics, RenderType.gui(), minX, minY, maxX, maxY, z, color);', @'
if (minX == maxX || minY == maxY) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(Math.min(minX, maxX), Math.min(minY, maxY));
            pose.scale(Math.abs(maxX - minX), Math.abs(maxY - minY));
            guiGraphics.fill(0, 0, 1, 1, color);
        } finally {
            pose.popMatrix();
        }
'@)
$new = $new.Replace('fillGradient(guiGraphics, RenderType.gui(), x1, y1, x2, y2, colorFrom, colorTo, z);', @'
if (x1 == x2 || y1 == y2) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x1, y1);
            pose.scale(x2 - x1, y2 - y1);
            guiGraphics.fillGradient(0, 0, 1, 1, colorFrom, colorTo);
        } finally {
            pose.popMatrix();
        }
'@)
# Preserve explicit vertex consumer path by converting the actual GUI affine transform.
$new = $new.Replace('var matrix4f = guiGraphics.pose().last().pose();','var matrix4f = new org.joml.Matrix4f().set(guiGraphics.pose());')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8); Write-Host 'Migrated basic fill/gradient; custom pipelines still pending.' }
Write-Host 'Partial GUI port. Legacy numeric Z is not mapped to strata yet; verify draw order and tooltip behavior. Custom render types and sprite extraction remain pending.'
