# Ashes of the Domain — Vaults of Knowledge

Research lost technologies, build new industries and commission equipment in Starsector. Open **Research & Production** in the command screen to explore the technology tree, choose a research focus and queue projects.

## Installation

This update requires **Vaults of Knowledge 6.0.1** for Starsector 0.98.5a-RC10. It replaces `jars/Vok.jar` and keeps your existing assets and settings.

1. Close Starsector. If needed, install [the full mod by Kaysaar](https://github.com/Kaysaar/AoTD-VaultsOfKnowledge/releases/tag/6.0.1) and its dependencies, [LazyLib 3.0+](https://github.com/LazyWizard/lazylib/releases), [AshLib 2.3.1](https://github.com/Kaysaar/Kaysaar-AshLib/releases/tag/2.3.1), [Building Menu Overhaul 2.2.1](https://github.com/Kaysaar/Building-Menu-Overhaul/releases/tag/2.2.1) and [Theory of Toolbox 2.0.2](https://github.com/Kaysaar/AoTD-ToolboxTheory/releases/tag/2.0.2).
2. Back up `jars/Vok.jar` outside the mod folder.
3. Extract [AoTD-VaultsOfKnowledge-6.0.1-xcore.1.zip](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/releases/download/v6.0.1-xcore.1/AoTD-VaultsOfKnowledge-6.0.1-xcore.1.zip) into the folder containing this mod’s `mod_info.json`. Allow the existing JAR to be replaced.
4. Enable the mod and its dependencies in the launcher. Enable [xCORE 1.1.0](https://github.com/mordzerat/xCORE/releases/tag/v1.1.0) for background work.

If xCORE is disabled or busy, calculations run locally. To undo the update, close Starsector and put the original JAR back.

Use the [AshLib update](https://github.com/mordzerat/Kaysaar-AshLib/releases/tag/v2.3.1-xcore.1) to delay loading hidden Command tabs until you select them.

## Research & Production

Open **Command → Research & Production** to choose a technology or queue a production run. Each section loads the first time you select it. The production browser indexes special project rewards once per view.

With xCORE, a worker calculates the lines between research cards. You can select a card while the lines load. Reopening an unchanged tree reuses the layout. The game thread handles research progress, queue changes and drawing.

## Intel reports

Opening Intel skips the colony-wide industry refresh. Production reports reuse their icon rows. At month end, xCORE can sort reports with 64 or more product types in advance.

## Development

The [release source](https://github.com/mordzerat/AoTD-VaultsOfKnowledge/tree/v6.0.1-xcore.1) targets Java 17. The update was built and tested with Mikohime’s JDK 28 beta, build 29. Add `xCORE.jar` to the compile classpath alongside Starsector and the mod dependencies. Keep xCORE classes out of `Vok.jar`. The release tag uses the connector layout shipped with 6.0.1. The master branch follows the current research tree.

Compile the programs in `tests` separately. Run them with assertions enabled (`-ea`), first without xCORE and then with it. Pass `jobs` to `ResearchRoutesTest` to simulate paused campaign frames.
