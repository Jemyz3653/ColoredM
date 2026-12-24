## Minecraft 26.4 — 1.3.2+26.4

Colored water uses unified fluid states; equipment textures and renderer registrations use the new client APIs.

Requires Java 25, Fabric Loader 0.20.1+, and Fabric API 0.169.3+26.4 for Minecraft 26.4.

[Download the 26.4 JAR](releases/coloredm-1.3.2+26.4.jar?raw=true).

## Resource-pack compatibility fix (1.3.2)

ColoredM now follows the active pack's complete model and blockstate definitions, including custom texture slots, extra material layers, inherited models, weighted variants and multipart geometry. This fixes uncolored layers in Forager's ladders, crafting tables and lanterns, as well as its ladder inventory model. Potted plants keep their original plant and soil textures. Explicit ColoredM model or texture overrides retain priority. Pack changes are rebuilt on resource reload.

Forager is downloaded separately from [caninegray's official project](https://www.curseforge.com/minecraft/texture-packs/forager); its artwork is not included in ColoredM. Tested with Forager 14.5 through the Fabric client resource manager and pixel checks, plus a dedicated-server startup. A rendered in-game/GPU check is still recommended; this does not promise compatibility with arbitrary shader, OptiFine or EMF extensions.

# ColoredM

ColoredM adds 16 dye colors to blocks and items in Minecraft 26.4 on Fabric. The colors follow the textures in your active resource pack.

## ColoredM 1.2.0

- Right-click an oak door, oak trapdoor, or ordinary sand with dye. The same dyeing works at a crafting table and on already colored variants.
- Both halves of a door change color together. Doors and trapdoors retain their orientation, open state, and redstone behavior. Trapdoors can be waterlogged.
- Colored sand falls like vanilla sand and can be smelted into glass.

The mod also supports flower pots, decorated pots, chests, barrels, crafting tables, ladders, lanterns, sea pickles, item frames, saddles, and water.

## Installing and building

Install Fabric API and the same ColoredM JAR on the client and server. For singleplayer, install them in the client's `mods` folder.

Build with JDK 25 and `./gradlew build` (Windows PowerShell: `.\gradlew.bat build`). The mod JAR is `build/libs/coloredm-1.3.2+26.4.jar`. To regenerate the 1.2.0 resource files, run `python tools/generate_colored_blocks.py` from the project directory.

The source tree was originally reconstructed from the released 1.0.0 and 1.0.1 JARs. Author: Jemyz3653. MIT License.

## AI development credits / Участие ИИ в разработке

The first versions of ColoredM were created with Claude (Anthropic). Newer versions and subsequent updates are developed with ChatGPT (OpenAI).

Первые версии ColoredM были созданы с помощью Claude (Anthropic). Новые версии и последующие обновления разрабатываются с помощью ChatGPT (OpenAI).

## Compatibility regression test

`tools/test_resource_pack.py` compiles the test probe and runs it at Fabric client preLaunch, with the actual mixin transformer and CPU sprite loader. It requires JDK 25, the original Minecraft 26.4 client JAR and runtime libraries, Fabric Loader/API libraries in the classpath, the built mod JAR, and a separately downloaded Forager 14.5 ZIP. Use `python tools/test_resource_pack.py --help` for the six required inputs. The probe is test-only and is never packaged in the mod. Results and the release SHA-256 are recorded in `releases/coloredm-1.3.2+26.4-validation.json`.
