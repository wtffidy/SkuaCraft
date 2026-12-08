package io.github.wtffidy.skuacraft.client;

import net.minecraft.client.Minecraft;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SkuaClientHooks {
    private SkuaClientHooks() {
    }

    public static void openConsole() {
        openConsole(PlayerHostLauncher.DEFAULT_ACCOUNT_ID);
    }

    public static void openConsole(String accountId) {
        openConsole(accountId, "Default Account");
    }

    public static void openConsole(String accountId, String profileName) {
        SkuaPlayerBrowserSession.setProfileName(accountId, profileName);
        Minecraft.getInstance().setScreen(new SkuaPlayerScreen(accountId, profileName));
    }

    public static void openProfileEditor(String accountId, net.minecraft.world.InteractionHand hand, String profileName) {
        SkuaPlayerBrowserSession.setProfileName(accountId, profileName);
        Minecraft.getInstance().setScreen(new SkuaProfileScreen(accountId, hand, profileName));
    }
}
