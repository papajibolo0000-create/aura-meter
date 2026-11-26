# Aura Meter (Fabric, Minecraft 26.3)

Build: install JDK 25 + Gradle 9.6.0, then run `gradle build` -> jar in `build/libs/aura-meter-1.0.0.jar`.
Or push to GitHub: the Actions workflow builds the jar for you (Artifacts section).

Install: Fabric Loader 0.20.1+, Fabric API 0.166.2+26.3, Java 25. Put the jar in `mods/`.
Config: `config/aurameter.properties` (corner, particles, popups).
Commands: /aura get | set <n> | add <n> | reset  (set/add/reset need OP)
