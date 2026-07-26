# Compact Flap CC

NeoForge 1.21.1 addon that exposes a Create Compact Flap Bearing as a
CC:Tweaked peripheral.

## Requirements

- NeoForge 21.1.219 or newer for Minecraft 1.21.1
- Create 6.0.9 or newer
- Create Compact Flap 1.0.4 or newer (including its own dependencies)
- CC:Tweaked 1.120.0 or newer

## Lua API

The peripheral type is `compact_flap_bearing`.

| Method | Result |
| --- | --- |
| `getAngle()` | Last signed ComputerCraft target |
| `setAngle(degrees)` | Directly targets `-180..180` degrees; no redstone required |
| `isComputerControlled()` | Whether the direct CC target overrides redstone |
| `useRedstone()` | Disables the CC override and restores normal redstone control |
| `getRedstoneAngle()` | Configured redstone angle limit |
| `setRedstoneAngle(degrees)` | Sets the redstone limit and returns its clamped value (`1..180`) |
| `getCurrentAngle()` | Current signed physical angle |
| `isRunning()` | Whether the bearing is assembled |
| `assemble()` | Requests assembly on the next server tick |

```lua
local flap = peripheral.find("compact_flap_bearing")
assert(flap, "Compact Flap Bearing not found")

print("Configured:", flap.getAngle())
print("Current:", flap.getCurrentAngle())
print("Stored:", flap.setAngle(-40))
```

`setAngle` directly controls the signed target and requests assembly on the
next server tick. Redstone is not needed while this override is active.

```lua
flap.setAngle(40)   -- target +40 degrees
flap.setAngle(-40)  -- target -40 degrees
flap.setAngle(0)    -- close
flap.useRedstone()  -- restore Compact Flap's original redstone behaviour
```

## Building

Install JDK 21 and Gradle. Put only the Compact Flap mod in `libs/`:

- `compactflap-neoforge-1.21.1-1.0.4.1.jar`

Create, Ponder, Flywheel, Registrate, and the CC:Tweaked API/runtime are
resolved from their official Maven repositories.

For a different location, set an absolute or project-relative path in
`gradle.properties`:

```properties
compactflap_jar=/path/to/compactflap-neoforge-1.21.1-1.0.4.1.jar
```

Run:

```text
gradle build
```

The resulting mod is written to `build/libs/`.
