param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$encoding = New-Object System.Text.UTF8Encoding($false)
$count = 0
Get-ChildItem (Join-Path $root 'src\main\java') -Filter '*.java' -Recurse | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old.Replace('net.minecraft.resources.ResourceLocation','net.minecraft.resources.Identifier')
    $new = [regex]::Replace($new,'\bResourceLocation\b','Identifier')
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$encoding)
        $count++
    }
}
Write-Host "Updated identifiers in $count Java files."
$build = Join-Path $root 'build.gradle'
$old = [IO.File]::ReadAllText($build)
if (!$old.Contains('btd-port-diagnostics')) {
    $old += @'

// btd-port-diagnostics
tasks.withType(JavaCompile).configureEach {
    options.compilerArgs.addAll(['-Xmaxerrs', '2000', '-Xdiags:verbose'])
    options.fork = true
    options.forkOptions.jvmArgs += ['-Duser.language=en', '-Duser.country=US']
}
'@
    [IO.File]::WriteAllText($build,$old,$encoding)
}
Write-Host 'Compiler diagnostics expanded. Rendering, animation, particle registration and mixins still require manual migration.'
