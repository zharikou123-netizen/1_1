# Visuals Mod (Fabric, Minecraft 26.3)

HUD: top bar (name, FPS, server, ping), target HUD with HP bar, potion list with timers. Client-side only.

## Build
1. Install JDK 25.
2. `./gradlew build` (or `gradle build` if no wrapper) in this folder.
3. Jar: `build/libs/visuals-mod-1.0.0.jar` (not the `-sources` one).
4. Put the jar in `.minecraft/mods` together with Fabric API 0.161.0+26.3 and Fabric Loader 0.19.5.
