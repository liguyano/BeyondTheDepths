param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)
$count = 0
Get-ChildItem (Join-Path $root 'src\main\java') -Recurse -Filter '*.java' | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = [regex]::Replace($old,'\bMth\.clamp\s*\(', 'Math.clamp(')
    $new = [regex]::Replace($new,'\bPlayerModel\s*<\s*AbstractClientPlayer\s*>','PlayerModel')
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$utf8)
        $count++
    }
}
Write-Host "Updated $count files."
$cp = (Get-Content (Join-Path $root 'port-classpath.txt') | Where-Object { $_ }) -join ';'
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$names = @('PlayerModel','PlayerRenderer','AvatarRenderer','GeoBone','AnimationController','AnimationTest','AnimationState','AnimationProcessor','PoseStack','Camera','GameRenderer','GuiGraphicsExtractor','RenderType','RenderTypes','SubmitNodeCollector','ItemStackRenderState','ItemModelResolver','FluidType','Fluid','FluidState','RecipeSerializer','Ingredient','Slot','ChunkPos','ServerPlayer','PlayerSkin','Tuple','TriState','Block','BlockBehaviour','ResourceKey','Registry','ParticleProvider','RenderHandEvent','ValueInput','ValueOutput','ItemResource','ResourceHandler','ItemStacksResourceHandler')
$classes = @($index | Where-Object { $names -contains ($_ -split '\.')[-1] })
$out = Join-Path $root 'port-api-signatures.txt'
[IO.File]::WriteAllText($out,'',$utf8)
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
foreach ($class in $classes) {
    Add-Content -LiteralPath $out -Encoding UTF8 -Value ("`n===== " + $class + " =====")
    & $javap -classpath $cp -public $class | Out-File -Append -Encoding UTF8 -FilePath $out
}
Write-Host "API signatures: $out"
Write-Host 'No render, fluid, animation or mixin implementations were removed. Compilation still required.'
