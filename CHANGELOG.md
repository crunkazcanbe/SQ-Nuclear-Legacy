# Changelog

## 0.2.0 - 2026-12-16

**SQ Nuclear Legacy 0.2.0 (PREVIEW)** — upstream 0.99.8 pipe coupling.

- Reactor loop machines are now linked by real pipes, like SQ Nuclear 0.99.8: flow read-outs, "not connected" warnings, steam-jet leaks from damaged lines, and the new **Pipe Filter**.
- The wrench shows a pipe's fluid, amount and flow on the action bar; Ctrl shows the outline of a pipe route.
- Old saves keep their range link until a pipe route exists, so existing plants keep running.
- Credits for LithicDev and zakharfsk added.

PREVIEW — expect bugs, please report them in Issues (attach `logs/latest.log`).

**Credits:** SQ Nuclear by SideQuestChris and contributors (MIT). Unofficial port, not made by the original authors. Made with AI (Claude Opus 5.5), directed by Josie.

## 0.1.1 - 2026-12-09

First public **PREVIEW** of **SQ Nuclear Legacy 0.1.1**: unofficial 1.12.2 port of SQ Nuclear: ores, fuel processing, fission reactors, turbines, radiation.

- **Stage 1, the power chain**: 9 ores (deepslate-style variants down low, sulfur in the Nether), fuel processing, the containment vessel and rod drive, steam generator, separator, turbine, condenser and XL cooling tower, plus cables and generators
- **Stage 2**: radiation, hazmat gear, and a geiger counter
- 481 machine recipes, kit-built machines (place the kit, the machine builds itself)
- Real behaviour: hydrogen needs recombiners, and a reactor without cooling melts down and leaves a crater, just like the original.
- `/nuclearsq probe x y z` shows the connections, tanks and rods of any block.
- Not yet ported: robotics, nanobots, apps, the exo suit, monitors, crates, economy and the future chest.

**Requirements:** Minecraft 1.12.2 (Forge or Cleanroom). **GeckoLib 1.12.2** (3.0.x) 1.12 has no copper: tin stands in unless a mod adds copper.

**PREVIEW — expect bugs.** Please report them in Issues (attach `logs/latest.log`).

**Credits:** **SQ Nuclear** by SideQuestChris, MIT. Ore block textures by superhatosh (MIT). See `LICENSE` and `NOTICE.md`. Made with AI (Claude Opus 5.5), directed by Josie.

