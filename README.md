# Ashes of the Domain — Vaults of Knowledge

Research lost technologies, unlock industries and manage production. Open Research & Production in Command to choose a focus or queue a project.

[Download 6.0.2](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/tag/v6.0.2) · Starsector 0.98.5a-RC10 · Original mod by [Kaysaar](https://github.com/Kaysaar/AoTD-VaultsOfKnowledge)

## Installation

1. Close Starsector and move any previous copy of Vaults of Knowledge out of `mods`.
2. Extract [Ashes.of.The.Domain-.Vaults.of.Knowledge.zip](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/download/v6.0.2/Ashes.of.The.Domain-.Vaults.of.Knowledge.zip) into `mods`. Check that `mod_info.json` and `jars/Vok.jar` are inside the same mod folder.
3. Install [LazyLib 3.0+](https://github.com/LazyWizard/lazylib/releases), [AshLib 2.3.2](https://github.com/mordzerat/Kaysaar-AshLib/releases/tag/v2.3.2), [Building Menu Overhaul 2.2.2](https://github.com/mordzerat/Building-Menu-Overhaul/releases/tag/v2.2.2), [Theory of Toolbox 2.0.3](https://github.com/mordzerat/AoTD-ToolboxTheory/releases/tag/v2.0.3). Enable the mod and its dependencies in the launcher.

Enable [xCORE 1.1.0](https://github.com/mordzerat/xCORE/releases/tag/v1.1.0) to use additional CPU cores. Calculations run locally when xCORE is unavailable.

Install the [AshLib update](https://github.com/mordzerat/Kaysaar-AshLib/releases/tag/v2.3.2) to load Command tabs on first selection.

## Research & Production

Open **Command → Research & Production** to choose a technology or queue a production run. Each section loads the first time you select it. The production browser indexes special project rewards once per view.

With xCORE, a worker calculates the lines between research cards. You can select a card while the lines load. Reopening an unchanged tree reuses the layout. The game thread handles research progress, queue changes and drawing.

## Intel reports

Opening Intel skips the colony-wide industry refresh. Production reports reuse their icon rows. At month end, xCORE can sort reports with 64 or more product types in advance.

The download leaves campaign music playing unless an optional menu soundtrack is installed.

## Development

The release was compiled with Mikohime’s JDK 28 beta, build 29, targeting Java 17. Add Starsector, the mod dependencies and `xCORE.jar` to the compile classpath. Keep xCORE classes out of the mod JAR. Compile the standalone programs in `tests` separately. Run them with assertions enabled (`-ea`) both with and without xCORE. Pass `jobs` to `ResearchRoutesTest` to simulate paused campaign frames. The optional Hands of Demiurge integration requires its API at compile time.
