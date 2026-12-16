param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$src = Join-Path $root 'src\main\java\org\confluence\lib'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$file = Join-Path $src 'common\fluid\FluidBuilder.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('private final Properties config;', 'private final FluidBuilder.Properties config;').Replace('private ConfiguredFluid(Properties config)', 'private ConfiguredFluid(FluidBuilder.Properties config)')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8); Write-Host 'Fixed inherited Fluid.Properties shadowing.' }
$file = Join-Path $src 'common\recipe\EnvironmentLevelAccess.java'
$old = [IO.File]::ReadAllText($file)
$new = $old.Replace('holder.value().getFluidType()', 'holder.value().getExtendedProperties()')
if ($new -cne $old) { [IO.File]::WriteAllText($file,$new,$utf8); Write-Host 'Migrated environment recipe fluid description lookup.' }
$cp = (Get-Content (Join-Path $root 'port-classpath.txt')) -join ';'
$javap = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javap.exe'))) { Join-Path $env:JAVA_HOME 'bin\javap.exe' } else { (Get-Command javap.exe -ErrorAction Stop).Source }
$index = Get-Content (Join-Path $root 'port-api-classes.txt')
$names = @('RegistryCodecs','Holder','Block','BlockBehaviour','PushReaction','LootItemCondition','LootItemConditions','FMLEnvironment','FMLLoader','NameAndId','MinecraftServer','ServerPlayer','Level','ServerLevel','BiomeManager','StatePropertiesPredicate','NeutralMob','Ingredient','AmountIngredient')
$classes = @($index | Where-Object { $names -contains ($_ -split '\.')[-1] })
$classes += 'net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase','net.minecraft.world.level.block.state.BlockBehaviour$Properties','net.minecraft.advancements.criterion.StatePropertiesPredicate$PropertyMatcher','net.minecraft.advancements.criterion.StatePropertiesPredicate$ExactMatcher','net.minecraft.advancements.criterion.StatePropertiesPredicate$RangedMatcher'
$out = Join-Path $root 'port-api-world.txt'
[IO.File]::WriteAllText($out,'',$utf8)
foreach ($fq in ($classes | Sort-Object -Unique)) {
    [IO.File]::AppendAllText($out,"===== $fq ====="+[Environment]::NewLine,$utf8)
    $prior = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $sig = (& $javap -classpath $cp -p $fq 2>&1 | Out-String)
        [IO.File]::AppendAllText($out,$sig+[Environment]::NewLine,$utf8)
    } finally { $ErrorActionPreference = $prior }
}
Write-Host "Exported world/block/registry APIs: $((Get-Item $out).Length) bytes."
Write-Host 'No block destruction, loot registration or biome lookup behavior changed in this patch.'
