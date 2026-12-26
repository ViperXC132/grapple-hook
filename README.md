# Grappling Hooks

Fabric mod for Minecraft 26.4.1. Needs Fabric API. Install on client and server.

## Controls
| Input | Action |
|---|---|
| Use (right-click) | Fire the hook / let go |
| (attached) | Reels you in |
| Sneak | Lock rope length and swing |
| Jump | Let go with an upward boost |
| Use on a mob 5+ blocks away | Slam it |
| Sneak + use on a mob (or closer than 5) | Yank it to you |

## Mace and spear
- Put the hook in your off-hand and a mace in your main hand: slams land a real mace smash.
- Hooks stay attached while you swap hotbar slots, so grapple, switch to a spear and charge in.
- Holding a mace keeps your fall distance, so missing the smash can hurt.

## Weapons
21 ability weapons. Right-click to use; each tooltip says what it does. All are in the creative tab and have recipes.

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
