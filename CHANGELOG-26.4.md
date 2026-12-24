# 1.3.2+26.4 — Resource-pack compatibility

- Follow active resource-pack model and blockstate graphs instead of assuming vanilla texture-slot names.
- Recolor auxiliary layers such as Forager's ladder_1 and crafting_table_side_1; retain pack geometry, UVs, variants, rotations and display transforms.
- Use the resource pack's ladder inventory model.
- Keep potted plants and soil unchanged; honor explicit ColoredM add-on model and texture overrides.
- Rebuild compatibility resources on reload, reusing existing dyed sprites to avoid duplicate atlas textures.
- Fix the Gradle output filename's duplicated Minecraft version suffix.

Validation: Forager 14.5 model/resource graph, all 16 colors for three actual pack textures, alpha/dimension preservation, add-on priority, reload without Forager, Fabric client mixin application and dedicated-server startup. No rendered GPU session was available. Forager artwork is not bundled.

# ColoredM 1.3.1+26.4

Colored water uses unified fluid states; equipment textures and renderer registrations use the new client APIs.

Minecraft 26.4 / Fabric, Java 25. Dedicated server compatibility checked with the ported set.

SHA-256: `e14ab9831fca0ed843e0b626f4693190056eb06c49c0c3ab1d3da4343ee1760a`
