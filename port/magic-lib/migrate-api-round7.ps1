param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$cp = ((Get-Content (Join-Path $root 'port-classpath.txt')) | Where-Object { $_ }) -join ';'
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$names = @('Camera','GameRenderer','ServerPlayer','RenderTypes','RenderType','ARGB','VertexConsumer','AvatarRenderer','AvatarRenderState','GeoBone','BoneSnapshot','AnimationTest','AnimationController','AnimatableManager','GeoModel','AnimationProcessor','GeoRenderState','RenderPassInfo','GuiGraphicsExtractor','AbstractContainerScreen','Screen','Slot','Container','ItemStacksResourceHandler','ResourceHandler','ItemResource','Fluid','FluidState','RecipeSerializer','Ingredient','AddClientReloadListenersEvent','ParticleProvider','Particle','NativeImage','Lightmap','SubmitNodeCollector','ItemStackRenderState','ItemModelResolver','PoseStack','Block','BlockBehaviour','ValueInput','ValueOutput','PlayerSkin','RegistryCodecs')
$api = @{}
$report = New-Object System.Text.StringBuilder
foreach ($fq in $index) {
    $name = ($fq -split '\.')[-1]
    if ($names -notcontains $name) { continue }
    $sig = (& $javap -classpath $cp -public $fq 2>&1 | Out-String)
    if ($LASTEXITCODE -ne 0) { Write-Warning "javap failed for $fq"; continue }
    $api[$fq] = $sig
    [void]$report.AppendLine("===== $fq =====")
    [void]$report.AppendLine($sig)
}
[IO.File]::WriteAllText((Join-Path $root 'port-api-signatures.txt'),$report.ToString(),$utf8)
$render = 'net.minecraft.client.renderer.rendertype.RenderTypes'
$argb = 'net.minecraft.util.ARGB'
$methods = @('entityTranslucentCull','entitySolid','entityTranslucent','lines','debugQuads','gui')
$count = 0
Get-ChildItem $src -Filter '*.java' -Recurse | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old
    if ($api.ContainsKey($render) -and $new.Contains('import net.minecraft.client.renderer.rendertype.RenderType;')) {
        foreach ($method in $methods) {
            if ($api[$render] -match ('\bstatic\b[^\r\n]*\b' + $method + '\(')) {
                $new = $new.Replace("RenderType.$method(", "RenderTypes.$method(")
            }
        }
        if ($new -ne $old -and !$new.Contains("import $render;")) {
            $new = $new.Replace('import net.minecraft.client.renderer.rendertype.RenderType;', "import net.minecraft.client.renderer.rendertype.RenderType;"+[Environment]::NewLine+"import $render;")
        }
    }
    if ($api.ContainsKey($argb) -and $api[$argb] -match '\bstatic int color\(int, int, int, int\)' -and $_.Name -eq 'LibClientUtils.java') {
        $new = $new.Replace('import net.minecraft.util.FastColor;', 'import net.minecraft.util.ARGB;').Replace('FastColor.ARGB32.color(', 'ARGB.color(')
    }
    $camera = @($api.Keys | Where-Object { $_ -match '^net\.minecraft\.client\..*\.Camera$' -or $_ -eq 'net.minecraft.client.Camera' })
    if ($camera.Count -eq 1 -and $api[$camera[0]] -match 'net\.minecraft\.world\.phys\.Vec3 position\(\)') {
        $new = $new.Replace('camera.getPosition()', 'camera.position()').Replace('getCamera().getPosition()', 'getCamera().position()')
    }
    $server = 'net.minecraft.server.level.ServerPlayer'
    if ($api.ContainsKey($server) -and $api[$server] -match 'net\.minecraft\.server\.level\.ServerLevel level\(\)') {
        if ($_.Name -eq 'HandAnimationApi.java') { $new = $new.Replace('serverPlayer.serverLevel()', 'serverPlayer.level()') }
        if ($_.Name -eq 'PlayerAttackingStatePacket.java') { $new = $new.Replace('player.serverLevel()', 'player.level()') }
    }
    if ($new -cne $old) { [IO.File]::WriteAllText($_.FullName,$new,$utf8); $count++ }
}
Write-Host "Updated $count files; exported $($api.Count) API signatures."
Write-Host 'Unmatched methods were left unchanged. Review compile output and runtime behavior.'
