"""The Heatsink icons, drawn on a 32x32 grid and exported without smoothing.

    python -I docs/art/icons/make_icons.py

One mark for every Heatsink mod, a heatsink (its fins, the chip it cools, its heat), inside a contour of
each mod's own: a screen for Render, which eases the frames, a clock dial for Tick, which eases the
server's tick. The colour follows the mod: cyan for Render, amber for Tick; the palette is Krios's
palette A, the author's other mods. Writes <mod_id>-512.png and <mod_id>-32.png here for the stores, and
the 128 px icon inside each mod's jar.
"""
import math
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
from write_png import write_png

SIZE = 32
FACE = (16, 20, 27)
METAL_SHADOW = (38, 43, 53)
METAL_DARK = (58, 65, 78)
METAL = (90, 97, 112)
FIN_LIGHT = (196, 204, 216)
FIN = (140, 150, 166)
FIN_DARK = (90, 97, 112)
BASE = (110, 118, 134)
# Each accent: bright, glow, dim.
CYAN = ((159, 240, 255), (49, 216, 255), (10, 110, 135))
AMBER = ((255, 214, 120), (255, 176, 58), (201, 117, 46))


class Grid:
    """A 32x32 RGBA canvas, transparent until drawn, indexed px[x, y]."""

    def __init__(self):
        self.rows = [[(0, 0, 0, 0)] * SIZE for _ in range(SIZE)]

    def __setitem__(self, xy, colour):
        x, y = xy
        self.rows[y][x] = (*colour, 255)

    def scaled(self, factor):
        return [[pixel for pixel in row for _ in range(factor)] for row in self.rows for _ in range(factor)]


def mark(px, ox, oy, accent):
    """The family's mark, the same in every mod: four fins on a plate, the chip they cool under it, two
    wisps of heat above, the heat in the mod's colour. 14 x 13 pixels from (ox, oy)."""
    bright, glow, dim = accent
    for x, y in ((4, 1), (5, 0), (9, 1), (10, 0)):
        px[ox + x, oy + y] = glow if y == 0 else dim
    for left, top in ((1, 4), (4, 3), (7, 3), (10, 4)):
        for y in range(top, 9):
            px[ox + left, oy + y] = FIN_LIGHT
            px[ox + left + 1, oy + y] = FIN_DARK if y > top else FIN
        px[ox + left, oy + top] = bright
        px[ox + left + 1, oy + top] = glow
    for x in range(14):
        px[ox + x, oy + 9] = FIN_LIGHT if x < 13 else FIN
        px[ox + x, oy + 10] = METAL_DARK if x in (0, 13) else BASE
    for x in range(3, 11):
        px[ox + x, oy + 11] = bright if x in (4, 5) else glow
        px[ox + x, oy + 12] = dim


def screen(px, accent):
    """Heatsink: Render: a monitor, its screen edged with the mod's colour."""
    _, glow, dim = accent
    # The screen's top one pixel higher than its sides need, so the heat above the mark clears its edge.
    for y in range(2, 23):
        for x in range(2, 30):
            edge = x in (2, 29) or y in (2, 22)
            bezel = x in (3, 28) or y in (3, 21)
            if edge:
                px[x, y] = METAL_SHADOW
            elif bezel:
                px[x, y] = METAL if (x == 3 or y == 3) else METAL_DARK
            elif x in (4, 27) or y in (4, 20):
                px[x, y] = dim
            else:
                px[x, y] = FACE
    for y in range(23, 26):
        for x in range(14, 18):
            px[x, y] = METAL_DARK if x in (14, 17) else METAL
    for x in range(9, 23):
        px[x, 26] = METAL
        px[x, 27] = METAL_SHADOW
    px[25, 19] = glow
    mark(px, 9, 6, accent)


def dial(px, accent):
    """Heatsink: Tick: a clock dial and its twelve marks, in the mod's colour."""
    bright, glow, dim = accent
    centre = 15.5
    for y in range(SIZE):
        for x in range(SIZE):
            radius = math.hypot(x - centre, y - centre)
            if radius <= 15.2:
                px[x, y] = METAL_SHADOW if radius > 14.2 else (dim if radius > 12.6 else FACE)
    for hour in range(12):
        angle = hour * math.pi / 6
        for radius in ((10.6, 11.6) if hour % 3 == 0 else (11.4,)):
            px[round(centre + radius * math.sin(angle)), round(centre - radius * math.cos(angle))] = bright if hour % 3 == 0 else glow
    mark(px, 9, 9, accent)


ICONS = {"heatsink_render": (screen, CYAN), "heatsink_tick": (dial, AMBER)}


def main() -> None:
    for mod_id, (contour, accent) in ICONS.items():
        grid = Grid()
        contour(grid, accent)
        write_png(HERE / f"{mod_id}-32.png", grid.rows)
        write_png(HERE / f"{mod_id}-512.png", grid.scaled(16))
        # The icon inside the jar, which Mod Menu shows.
        inside = REPO / "mods" / mod_id.removeprefix("heatsink_") / "fabric" / "src" / "main" / "resources" / "assets" / mod_id / "icon.png"
        inside.parent.mkdir(parents=True, exist_ok=True)
        write_png(inside, grid.scaled(4))
        print(f"{mod_id}: {HERE / (mod_id + '-512.png')}, {inside.relative_to(REPO)}")


if __name__ == "__main__":
    main()
