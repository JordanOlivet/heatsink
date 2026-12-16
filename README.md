# Heatsink

Performance mods for Minecraft 1.21.1 on Fabric: each one takes off the game work that other mods repeat for nothing, found by profiling a real modpack.

- **Heatsink: Render** (`heatsink_render`, client): the render thread's share.
- **Heatsink: Tick** (`heatsink_tick`, client and server): the server tick's share, and the code of other mods both sides run.

On Modrinth and CurseForge from their 0.1.0. Each patch names the mod and the versions it was tested with, applies only where the targeted code still fits, and is measured before and after in the Wildcrest modpack.

License: LGPL-3.0-only (`LICENSE`, `COPYING`).
