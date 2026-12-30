# Ashes of the Domain — Vaults of Knowledge

Research lost technologies, build new industries and commission equipment in Starsector. Open **Research & Production** in the command screen to explore the technology tree, choose a research focus and queue projects.

## Installation

1. Install LazyLib 3.0, AshLib 2.3.1, Building Menu Overhaul 2.2.1 and Ashes of the Domain — Theory of Toolbox 2.0.1 or compatible newer versions.
2. With Starsector closed, extract the release into `mods`. The Vaults of Knowledge folder should contain `mod_info.json` and `jars/Vok.jar`.
3. Enable the mod and its dependencies in the launcher.

## Command and Intel

Command builds the selected section on first use and keeps it available when you switch back. The production browser indexes special project rewards once per view. With a compatible AshLib, the entire Research & Production panel waits until you select it.

Opening Intel skips the colony-wide industry refresh. The production report calculates its icon rows once. With xCORE enabled, month-end reports with at least 64 product types can prepare the display order in the background.

## Research tree

With [xCORE 1.1.0](https://github.com/mordzerat/xCORE) enabled on Starsector 0.98.5a-RC10, a background worker calculates paths between technologies. You can select a card before its lines appear. Reopening an unchanged tree reuses its paths. Research progress, queue changes and rendering remain on the game thread.

xCORE is optional. If jobs are unavailable or the queue is full, the tree calculates its paths locally.

## Development

Use JDK 17. Add the Starsector and mod libraries to the project, including `xCORE.jar` as a compile-only dependency. Keep xCORE classes out of `Vok.jar`.

Compile `tests/ResearchRoutesTest.java` separately against the built classes. Run `data.kaysaar.aotd.vok.ui.research.ResearchRoutesTest` with `-ea` first without xCORE, then with xCORE and the argument `jobs` to simulate paused campaign frames.
