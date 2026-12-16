param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)
$cp = ((Get-Content (Join-Path $root 'port-classpath.txt')) | Where-Object { $_ }) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$layer = & $javap -classpath $cp -public 'net.minecraft.client.particle.SingleQuadParticle$Layer' | Out-String
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect particle layer' }
$matchesLayer = [regex]::Matches($layer,'public static final [^\r\n;]+ (?:[A-Z_]*TRANSLUCENT[A-Z_]*);')
$names = @($matchesLayer | ForEach-Object { [regex]::Match($_.Value,'([A-Z_]+);$').Groups[1].Value })
$selected = if ($names -contains 'TRANSLUCENT') { 'TRANSLUCENT' } elseif ($names -contains 'PARTICLE_SHEET_TRANSLUCENT') { 'PARTICLE_SHEET_TRANSLUCENT' } elseif ($names.Count -eq 1) { $names[0] } else { $null }
if (!$selected) { Write-Host $layer; throw 'Translucent layer ambiguous; no source changed' }
$file = Join-Path $root 'src\main\java\org\confluence\lib\client\particle\CrossDustParticle.java'
$old = [IO.File]::ReadAllText($file)
if ($old.Contains('extends TextureSheetParticle')) {
    $new = $old.Replace('import com.mojang.blaze3d.vertex.VertexConsumer;', 'import net.minecraft.client.renderer.state.level.QuadParticleRenderState;')
    $new = $new.Replace('extends TextureSheetParticle','extends SingleQuadParticle')
    $new = $new.Replace('super(level, x, y, z);','super(level, x, y, z, sprites.get(options.large ? 3 : 1, 4));')
    $new = $new.Replace('void render(VertexConsumer buffer, Camera renderInfo, float partialTicks)','void extract(QuadParticleRenderState buffer, Camera renderInfo, float partialTicks)')
    $new = $new.Replace('super.render(buffer, renderInfo, partialTicks);','super.extract(buffer, renderInfo, partialTicks);')
    $new = $new.Replace('getLightColor(', 'getLightCoords(')
    $new = $new.Replace('public ParticleRenderType getRenderType()','protected Layer getLayer()')
    $new = $new.Replace('return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;', "return Layer.$selected;")
    $new = $new.Replace('Mth.DEG_TO_RAD','((float) (Math.PI / 180.0))')
    [IO.File]::WriteAllText($file,$new,$utf8)
    Write-Host "Migrated CrossDustParticle using Layer.$selected"
}
Write-Host 'Two quad extractions preserve both sprite and color layers. Particle registration remains a separate migration.'
Write-Host 'Compile and runtime verification required.'
