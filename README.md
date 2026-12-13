# Nearest Structure Compass (Fabric 1.21.1)

Build: install JDK 21, then in this folder run `gradle wrapper` (or copy gradlew/gradle/ from the
official template at https://fabricmc.net/develop/template/) and then `./gradlew build`.
The jar ends up in build/libs/. Must be installed on server AND client. Requires Fabric API.

Usage
- Craft: compass + eye of ender (shapeless).
- Right click: finds the nearest structure (any type) / shows distance to current target.
- Walk there: within 48 blocks it is marked as visited and the next one is found automatically.
- Sneak + right click: skip current target and find the next.
- Config: config/nearestcompass.json (radius, arrival distance, autoNext, excluded structures).
