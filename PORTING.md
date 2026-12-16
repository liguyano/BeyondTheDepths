# Confluence: Otherworld — unofficial 26.3 port

Upstream: https://github.com/Magic-team-jvav/confluence
Baseline inspected: d250ef890beb0ab860a5684dfd3d55e7eb23cb09 (NeoForge 1.21.1; not verified as release 1.2.15).
Target: Minecraft 26.3, NeoForge 26.3.0.119, Java 25.
Upstream LGPL-3.0; preserve notices and check asset/dependency licenses.

## Bootstrap
Clone upstream recursively, preserve history, and create a migration branch. See bootstrap-confluence.ps1. Do not overwrite the existing prototype.

## Migration order
1. Resolve Gradle, Java and mappings; remove machine-specific proxy settings.
2. Port Confluence-Magic-Lib, TerraCurio and TerraFurniture submodules, then identify compatible versions or port required external libraries (GeckoLib, Curios, ParticleStorm, ThreeDimensionParticle, OpalLight, DataTip, TheTrackers).
3. Port common registries, item components, blocks, loot, recipes and networking.
4. Port entities, bosses, client rendering, particles, GUI and mixins.
5. Port world generation and optional integrations; validate dedicated server and client, run data generation and test in a new world.

Status: planning/bootstrap only; upstream code has not been ported or compiled. Do not publish a jar as compatible yet.
