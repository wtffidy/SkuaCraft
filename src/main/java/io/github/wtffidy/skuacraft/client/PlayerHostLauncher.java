package io.github.wtffidy.skuacraft.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Compatibility facade for the original single-account launcher.
 * New callers should supply the account profile ID explicitly.
 */
public final class PlayerHostLauncher {
    public static final String DEFAULT_ACCOUNT_ID = "default";
    private static final Map<String, LaunchResult> SESSIONS = new ConcurrentHashMap<>();

    private PlayerHostLauncher() {
    }

    public static void ensureRunning(Consumer<LaunchResult> callback) {
        ensureRunning(DEFAULT_ACCOUNT_ID, callback);
    }

    public static void ensureRunning(String accountId, Consumer<LaunchResult> callback) {
        PlayerHostManager.ensureRunning(accountId, result -> {
            LaunchResult launchResult = new LaunchResult(
                    result.success(),
                    result.pageUrl(),
                    result.controlUrl(),
                    result.controlToken(),
                    result.message()
            );

            if (launchResult.success()) {
                SESSIONS.put(accountId, launchResult);
            } else {
                SESSIONS.remove(accountId);
            }

            if (callback != null) {
                callback.accept(launchResult);
            }
        });
    }

    public static LaunchResult getSession(String accountId) {
        return accountId == null || accountId.isBlank() ? null : SESSIONS.get(accountId);
    }

    /**
     * Starts the host and the hidden browser required for AQW to keep executing.
     * The browser is created without taking input focus or replacing the visible screen.
     */
    public static void ensureRunningInBackground(String accountId, Consumer<LaunchResult> callback) {
        ensureRunning(accountId, result -> {
            if (result.success()) {
                SkuaPlayerBrowserSession.ensureBackground(accountId, result.pageUrl());
            }

            if (callback != null) {
                callback.accept(result);
            }
        });
    }

    public static List<String> getRunningAccountIds() {
        return PlayerHostManager.getRunningAccountIds();
    }

    public static void stop(String accountId) {
        SESSIONS.remove(accountId);
        SkuaPlayerBrowserSession.close(accountId);
        PlayerHostManager.stop(accountId);
    }

    public static void stop() {
        SESSIONS.clear();
        SkuaPlayerBrowserSession.closeAll();
        PlayerHostManager.stopAll();
    }

    public record LaunchResult(boolean success, String pageUrl, String controlUrl, String controlToken, String message) {
    }
}
