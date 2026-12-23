# Better Carting

**A new beginning.** A client-side Fabric mod for TNT minecart carting, with bow and crossbow.

**Minecraft 1.21.11, 26.1, 26.2, 26.3, 26.4** · Fabric · Client-side · v1.0.0

Check a server's rules before using it there.

## Features

- **Bow carting**: shoot while looking down, and a rail and TNT minecart are placed where the arrow will land
- **Auto Release**: releases the bow for you after a set number of ticks
- **Crossbow carting**: with a loaded crossbow, right-click or press the crossbow key to place rail, TNT minecart and fire, then shoot
- **Smooth aim** with adjustable speed and smoothing
- **Interruption**: look away or switch hotbar slot to cancel (both off by default)
- **Config screen** (Mod Menu) and clickable `/bettercarting` status

Your hotbar needs a rail and a TNT minecart. Crossbow carting also needs flint and steel.

## Keybinds

| Action | Default |
| --- | --- |
| Toggle Better Carting | G |
| Crossbow cart | H |

## Commands

`/bettercarting` (alias `/bc`)

| Command | What it does |
| --- | --- |
| `status` | Clickable status screen |
| `menu` | Opens the config screen |
| `toggle`, `messages` | Mod on/off, status messages on/off |
| `bow`, `autorelease`, `crossbow` | Feature on/off |
| `aiminterrupt`, `hotbarinterrupt` | Interruption on/off |
| `bowdelay`, `crossdelay`, `delay <0-5>` | Place delay in ticks |
| `releaseticks <4-20>` | Bow release time |
| `aimspeed <10-100>` | Aim speed |
| `smoothing <0.05-1>` | Aim smoothing |

## Versions

Each Minecraft version has its own folder here and its own branch: `1.0.0-1.21.11`, `1.0.0-26.1`, `1.0.0-26.2`, `1.0.0-26.3`, `1.0.0-26.4`.

## Requirements

Fabric Loader, Fabric API and Cloth Config for your Minecraft version. Mod Menu is optional.

## Building

Open the folder or branch for your version, then run the following (or `build.bat` on `main` to build them all):

```
gradlew build
```
