package io.github.wtffidy.skuacraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import net.minecraft.client.Minecraft;

/**
 * Creates Skua browsers through Rinku's supported browser factory.
 *
 * Keep CEF request-context ownership and browser pooling inside Rinku. Creating
 * custom native request contexts here bypassed parts of Rinku's normal lifecycle
 * and caused instability in the embedded Chromium runtime.
 */
public final class SkuaBrowserContextScope {
    private SkuaBrowserContextScope() {
    }

    public static RinkuBrowser createBrowser(String accountId, String pageUrl, boolean transparent, int width, int height) {
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("The Skua account profile ID is empty.");
        }
        if (pageUrl == null || pageUrl.isBlank()) {
            throw new IllegalArgumentException("The Skua browser URL is empty.");
        }

        if (!RenderSystem.isOnRenderThread()) {
            return Minecraft.getInstance().submit(
                    () -> createBrowser(accountId, pageUrl, transparent, width, height)
            ).join();
        }

        return Rinku.createBrowser(
                pageUrl,
                transparent,
                Math.max(1, width),
                Math.max(1, height)
        );
    }
}
