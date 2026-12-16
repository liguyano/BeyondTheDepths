param([Parameter(Mandatory=$true)][string]$JarDirectory)
$ErrorActionPreference = 'Stop'
$jar = Join-Path (Resolve-Path $JarDirectory).Path 'geckolib-neoforge-26.4-5.6-alpha-1.jar'
if (!(Test-Path $jar)) { throw "Missing $jar" }
$target = Join-Path (Get-Location).Path 'magic-lib-26.4-work'
$mdk = Join-Path (Get-Location).Path 'mdk-26.4-wrapper'
if ((Test-Path $target) -or (Test-Path $mdk)) { throw 'Working directory already exists; refusing to overwrite' }
function Check-Exit { if ($LASTEXITCODE -ne 0) { throw "Command failed: $LASTEXITCODE" } }
git clone https://github.com/Magic-team-jvav/Confluence-Magic-Lib.git $target
Check-Exit
git -C $target checkout 08608e916958c94b0afb7cf771eb988b40e19f25
Check-Exit
git -C $target switch -c port/26.4
Check-Exit
git clone --depth 1 https://github.com/NeoForgeMDKs/MDK-26.4-ModDevGradle.git $mdk
Check-Exit
Copy-Item (Join-Path $PSScriptRoot 'build.gradle') $target
Copy-Item (Join-Path $PSScriptRoot 'gradle.properties') $target
Copy-Item (Join-Path $mdk 'gradlew*') $target -Force
Copy-Item (Join-Path $mdk 'gradle') $target -Recurse -Force
Copy-Item (Join-Path $mdk 'settings.gradle') $target -Force
New-Item -ItemType Directory -Path (Join-Path $target 'libs') -Force | Out-Null
Copy-Item $jar (Join-Path $target 'libs')
Push-Location $target
try {
  & .\gradlew.bat compileJava --console=plain 2>&1 | Tee-Object -FilePath compile-26.4.log
  $code = $LASTEXITCODE
  if ($code -ne 0) { throw "Compile failed ($code). See $target\compile-26.4.log" }
} finally { Pop-Location }
