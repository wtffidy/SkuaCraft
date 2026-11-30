package io.github.wtffidy.skuacraft.client;

import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import net.minecraft.client.Minecraft;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SkuaPlayerBrowserSession {
    private static final int BACKGROUND_WIDTH = 480;
    private static final int BACKGROUND_HEIGHT = 276;
    private static final Map<String, BrowserSession> BROWSERS = new HashMap<>();
    private static final Map<String, String> PROFILE_NAMES = new HashMap<>();
    private static final Map<String, String> GAME_USERNAMES = new HashMap<>();

    private SkuaPlayerBrowserSession() {
    }

    /**
     * Creates or keeps alive the browser that actually executes AQW for an account.
     * Background browsers remain loaded but do not own keyboard focus.
     */
    public static void ensureBackground(String accountId, String pageUrl) {
        if (accountId == null || accountId.isBlank() || pageUrl == null || pageUrl.isBlank()) {
            return;
        }

        if (!Rinku.isInitialized()) {
            Rinku.scheduleForInit(success -> {
                if (success) {
                    Minecraft.getInstance().execute(() -> ensureBackground(accountId, pageUrl));
                }
            });
            return;
        }

        Runnable createBrowser = () -> {
            synchronized (SkuaPlayerBrowserSession.class) {
                BrowserSession session = BROWSERS.get(accountId);
                if (session != null && pageUrl.equals(session.pageUrl())) {
                    session.browser().setFocus(false);
                    session.browser().resize(BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
                    return;
                }

                if (session != null) {
                    session.browser().close();
                }

                RinkuBrowser browser = SkuaBrowserContextScope.createBrowser(
                        accountId, pageUrl, false, BACKGROUND_WIDTH, BACKGROUND_HEIGHT
                );
                browser.useBrowserControls(false);
                browser.setFocus(false);
                BROWSERS.put(accountId, new BrowserSession(pageUrl, browser));
            }
        };

        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
            createBrowser.run();
        } else {
            Minecraft.getInstance().execute(createBrowser);
        }
    }

    public static synchronized RinkuBrowser openOrReuse(String accountId, String requestedPageUrl, int width, int height) {
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("The Skua account profile ID is empty.");
        }
        if (requestedPageUrl == null || requestedPageUrl.isBlank()) {
            throw new IllegalArgumentException("The Skua player URL is empty.");
        }

        releaseFocusExcept(accountId);

        BrowserSession session = BROWSERS.get(accountId);
        if (session != null && requestedPageUrl.equals(session.pageUrl())) {
            session.browser().resize(Math.max(1, width), Math.max(1, height));
            session.browser().setFocus(true);
            return session.browser();
        }

        if (session != null) {
            session.browser().close();
        }

        RinkuBrowser browser = SkuaBrowserContextScope.createBrowser(
                accountId, requestedPageUrl, false, width, height
        );
        browser.useBrowserControls(false);
        browser.resize(Math.max(1, width), Math.max(1, height));
        browser.setFocus(true);
        BROWSERS.put(accountId, new BrowserSession(requestedPageUrl, browser));
        return browser;
    }

    public static synchronized RinkuBrowser getBrowser(String accountId) {
        BrowserSession session = BROWSERS.get(accountId);
        return session == null ? null : session.browser();
    }

    public static synchronized void setProfileName(String accountId, String profileName) {
        if (accountId == null || accountId.isBlank() || profileName == null || profileName.isBlank()) {
            return;
        }

        PROFILE_NAMES.put(accountId, profileName.strip());
    }

    public static synchronized void setGameUsername(String accountId, String username) {
        if (accountId == null || accountId.isBlank() || username == null || username.isBlank()) {
            return;
        }

        GAME_USERNAMES.put(accountId, username.strip());
    }

    public static synchronized String getProfileName(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return "Default Account";
        }

        String gameUsername = GAME_USERNAMES.get(accountId);
        if (gameUsername != null && !gameUsername.isBlank()) {
            return gameUsername;
        }

        if (PlayerHostLauncher.DEFAULT_ACCOUNT_ID.equals(accountId)) {
            return "Default Account";
        }

        String profileName = PROFILE_NAMES.get(accountId);
        if (profileName != null && !profileName.isBlank()) {
            return profileName;
        }

        return "Account " + accountId.substring(0, Math.min(8, accountId.length()))
                .toUpperCase(java.util.Locale.ROOT);
    }

    public static synchronized List<String> getAccountIds() {
        return BROWSERS.keySet().stream().sorted(Comparator.naturalOrder()).toList();
    }

    public static synchronized void releaseFocus(String accountId) {
        BrowserSession session = BROWSERS.get(accountId);
        if (session != null) {
            session.browser().setFocus(false);
            session.browser().resize(BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        }
    }

    public static synchronized void releaseFocusExcept(String accountId) {
        for (Map.Entry<String, BrowserSession> entry : BROWSERS.entrySet()) {
            boolean focused = entry.getKey().equals(accountId);
            entry.getValue().browser().setFocus(focused);
            if (!focused) {
                entry.getValue().browser().resize(BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
            }
        }
    }

    public static synchronized void close(String accountId) {
        BrowserSession session = BROWSERS.remove(accountId);
        if (session != null) {
            session.browser().close();
        }
    }

    public static synchronized void closeAll() {
        for (BrowserSession session : BROWSERS.values()) {
            session.browser().close();
        }
        BROWSERS.clear();
    }

    private record BrowserSession(String pageUrl, RinkuBrowser browser) {
    }
}
