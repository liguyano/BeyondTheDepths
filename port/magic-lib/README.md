# Magic Lib 26.4 build probe

Baseline: Magic-team-jvav/Confluence-Magic-Lib commit 08608e916958c94b0afb7cf771eb988b40e19f25, development branch, mod version 1.3.4. This matches the embedded JAR version in Confluence 1.2.15, but exact release commit identity is not established.

Target Minecraft 26.4 / NeoForge 26.4.0.25-beta / Java 25 / ModDevGradle 2.0.150. FML minimum 5, following supplied GeckoLib metadata. No old 1.21.1 binaries should be used as runtime dependencies.

Run prepare.ps1 with the directory containing the supplied GeckoLib JAR. This checks out the pinned baseline, copies the staged build files and official wrapper, and executes compileJava. JEI and ParticleStorm are unresolved and their imports may fail. No Java API or Mixin migration is claimed yet. This is a diagnostic build, not a playable mod.
