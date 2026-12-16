# Magic Lib 26.4 build probe

Based on the exact submodule revision 1e595fec2fedfb4b8fbd102107db0dd41e13ac05 referenced by upstream Confluence d250ef890beb0ab860a5684dfd3d55e7eb23cb09. This is Magic Lib 1.3.1 source, not confirmed identical to the supplied release JAR.

Clone Magic Lib separately and check out that revision; copy the two staged Gradle files into its root (keep the original checkout in git). Place geckolib-neoforge-26.4-5.6-alpha-1.jar in its libs directory. Use a Gradle 9.2.1 wrapper from the official 26.4 MDK and JDK 25. Run `gradlew.bat compileJava --console=plain`.

The staged files update ModDevGradle, Java, Minecraft and NeoForge, remove old Parchment settings, update data run configuration, and defer JEI and ParticleStorm dependency resolution. JEI and ParticleStorm imports may fail until compatible APIs are supplied or ported. No Java source or mixin has been migrated yet. The environment cannot resolve GitHub via shell and has Java 21, so no compilation has been executed. This is not a playable port.
