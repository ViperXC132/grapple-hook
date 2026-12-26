# Grappling Hooks

Fabric mod for Minecraft 26.4.1. Needs Fabric API. Install on client and server.

## Controls
| Input | Action |
|---|---|
| Use (right-click) | Fire the hook / let go |
| (attached) | Reels you in |
| Sneak | Lock rope length and swing |
| Jump | Let go with an upward boost |

## Tiers
| Hook | Range | Durability | Recipe |
|---|---|---|---|
| Iron | 24 | 250 | 3 iron ingots, string, stick |
| Diamond | 40 | 900 | 3 diamonds, iron hook, string |
| Netherite | 56 | 1600 | Smithing upgrade of the diamond hook |

## Build
Java 25, then `./gradlew build` (Windows: `gradlew.bat build`). The jar lands in `build/libs/`.

## Dedicated servers
Set `allow-flight=true` in `server.properties`, or hanging on a rope can get players kicked for flying.

Balance numbers are in `item/HookTier.java`.
