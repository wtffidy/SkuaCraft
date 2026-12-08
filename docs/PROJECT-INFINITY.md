# Fabric-only target

SkuaCraft is now **Fabric-only**. The previous Project Infinity 0.1 target is retired.

Project Infinity 0.1 release 0.0.52.1 is a Forge-based pack. A Fabric mod cannot load in that Forge instance, and SkuaCraft will no longer ship a Forge build or compatibility layer.

| Setting | New target |
| --- | --- |
| Minecraft | 1.20.1 |
| Mod loader | Fabric |
| Fabric Loader | 0.16.14 |
| Java | 17 |
| Browser dependency | Rinku 3.0.4 for Fabric 1.20.1 |

## Compatibility policy

- Install SkuaCraft in a Fabric 1.20.1 instance with Fabric API and the matching Fabric build of Rinku.
- Do not install the old Forge Rinku jar in a Fabric instance.
- Avoid optional dependencies on other pack mods. SkuaCraft should not care whether AE2, Mekanism, Botania or another technology/magic mod is installed.
- Keep client-only code out of common initialization paths.
- Modded servers that enforce synchronized registries must also have SkuaCraft installed.

This target is not compatible with Project Infinity 0.1 or any Forge-only modpack. Use a Fabric-based pack or a clean Fabric 1.20.1 instance instead.
