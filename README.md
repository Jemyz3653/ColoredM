## Minecraft 26.4 — 1.3.1+26.4

Colored water uses unified fluid states; equipment textures and renderer registrations use the new client APIs.

Requires Java 25, Fabric Loader 0.20.1+, and Fabric API 0.169.3+26.4 for Minecraft 26.4.

[Download the 26.4 JAR](releases/coloredm-1.3.1+26.4.jar?raw=true).

# ColoredM

ColoredM adds 16 dye colors to blocks and items in Minecraft 26.3 on Fabric. The colors follow the textures in your active resource pack.

## ColoredM 1.2.0

- Right-click an oak door, oak trapdoor, or ordinary sand with dye. The same dyeing works at a crafting table and on already colored variants.
- Both halves of a door change color together. Doors and trapdoors retain their orientation, open state, and redstone behavior. Trapdoors can be waterlogged.
- Colored sand falls like vanilla sand and can be smelted into glass.

The mod also supports flower pots, decorated pots, chests, barrels, crafting tables, ladders, lanterns, sea pickles, item frames, saddles, and water.

## Installing and building

Install Fabric API and the same ColoredM JAR on the client and server. For singleplayer, install them in the client's `mods` folder.

Build with JDK 25 and `./gradlew build` (Windows PowerShell: `.\gradlew.bat build`). The mod JAR is `build/libs/coloredm-1.2.0+26.3.jar`. To regenerate the 1.2.0 resource files, run `python tools/generate_colored_blocks.py` from the project directory.

The source tree was originally reconstructed from the released 1.0.0 and 1.0.1 JARs. Author: Jemyz3653. MIT License.

## AI development credits / Участие ИИ в разработке

The first versions of ColoredM were created with Claude (Anthropic). Newer versions and subsequent updates are developed with ChatGPT (OpenAI).

Первые версии ColoredM были созданы с помощью Claude (Anthropic). Новые версии и последующие обновления разрабатываются с помощью ChatGPT (OpenAI).
