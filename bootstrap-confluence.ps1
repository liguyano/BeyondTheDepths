$ErrorActionPreference = 'Stop'
$target = Join-Path (Split-Path -Parent $PSScriptRoot) 'confluence-26.3'
if (Test-Path $target) { throw "Target already exists: $target" }
git clone --branch neoforge/1.21.1 --recurse-submodules https://github.com/Magic-team-jvav/confluence.git $target
if ($LASTEXITCODE -ne 0) { throw 'Clone failed' }
Set-Location $target
git checkout d250ef890beb0ab860a5684dfd3d55e7eb23cb09
if ($LASTEXITCODE -ne 0) { throw 'Baseline checkout failed' }
git switch -c port/26.3
if ($LASTEXITCODE -ne 0) { throw 'Branch creation failed' }
git submodule update --init --recursive
if ($LASTEXITCODE -ne 0) { throw 'Submodule checkout failed' }
Write-Host 'Upstream baseline ready; migration not yet applied.'
