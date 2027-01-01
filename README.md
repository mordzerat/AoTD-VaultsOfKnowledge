# Ashes of the Domain — Vaults of Knowledge

**Unofficial fork** maintained by [mordzerat](https://github.com/mordzerat/AoTD-VaultsOfKnowledge). Original mod by [Kaysaar](https://github.com/Kaysaar/AoTD-VaultsOfKnowledge).

Research lost technologies, unlock industries and manage production. Open Research & Production in Command to choose a focus or queue a project.

[Download 6.0.3](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/tag/v6.0.3) · [SHA-256](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/download/v6.0.3/SHA256SUMS.txt) · Starsector 0.98.5a-RC10

## Installation

1. Close Starsector and move any previous copy of Vaults of Knowledge out of `mods`.
2. Extract [Ashes.of.The.Domain-.Vaults.of.Knowledge.zip](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/download/v6.0.3/Ashes.of.The.Domain-.Vaults.of.Knowledge.zip) into `mods`. Check that `mod_info.json` and `jars/Vok.jar` are inside the same mod folder.
3. Install [LazyLib 3.0+](https://github.com/LazyWizard/lazylib/releases), [AshLib 2.3.4](https://github.com/mordzerat/Kaysaar-AshLib/releases/tag/v2.3.4), [Building Menu Overhaul 2.2.3](https://github.com/mordzerat/Building-Menu-Overhaul/releases/tag/v2.2.3), [Theory of Toolbox 2.0.4](https://github.com/mordzerat/AoTD-ToolboxTheory/releases/tag/v2.0.4). Enable the mod and its dependencies in the launcher.

To use additional CPU cores, enable [xCORE](https://github.com/mordzerat/xCORE/releases/latest) 2.2.6 or newer (requires Java 28). Calculations run locally when xCORE is unavailable.

## Features

### Research & Production

Open **Command → Research & Production** to choose a technology or queue a production run. Each section loads the first time you select it. The production browser indexes special project rewards once per view.

When you open Command, xCORE can group research by era, position the cards and calculate the lines between them before you select Research. You can use the cards while the lines load. Vaults reuses recent layouts and checks the research data and screen size before displaying them. The list of active orders loads on first use.

### Intel reports

At month end, xCORE can sort deliveries and calculate costs and icon counts for each production report. After loading a save, Vaults prepares the last report again. Opening Command or Intel skips a full market scan. The game thread handles UI controls, colony changes and research progress.

The download leaves campaign music playing unless an optional menu soundtrack is installed.

## Verification

Run `python tools/verify.py` with Python 3.9 or later to check the manifest, version links and runtime JAR. To check a release, download the ZIP and `SHA256SUMS.txt` into the same folder and pass the ZIP path as the final argument.

## Development

The release was compiled with Mikohime’s JDK 28 beta, build 29, targeting Java 17.

Add Starsector, the mod dependencies and `xCORE.jar` to the compile classpath. Keep xCORE classes out of the mod JAR.

Compile the standalone programs in `tests` separately. Run them with assertions enabled (`-ea`) both with and without xCORE. Pass `jobs` to `ResearchRoutesTest` to simulate paused campaign frames. The optional Hands of Demiurge integration requires its API at compile time.

Work on `main` in [this fork](https://github.com/mordzerat/AoTD-VaultsOfKnowledge). Keep upstream read-only. Never submit pull requests to the original AoTD repositories or companion libraries.
