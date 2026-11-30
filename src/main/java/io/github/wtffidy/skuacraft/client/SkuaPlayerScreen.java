package io.github.wtffidy.skuacraft.client;

import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import io.github.wtffidy.skuacraft.item.SkuaConsoleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public final class SkuaPlayerScreen extends Screen {
    private static final int BACKGROUND = 0xFF080D14;
    private static final int SHELL = 0xFF131D29;
    private static final int SCREEN_EDGE = 0xFF324658;
    private static final int SCREEN_FILL = 0xFF020508;
    private static final int TEAL = 0xFF57E6C1;
    private static final int TEAL_DARK = 0xFF1B766F;
    private static final int VIOLET = 0xFFB18AF5;
    private static final int TEXT = 0xFFE8F1F4;
    private static final int MUTED = 0xFF91A5B4;
    private static final int RED = 0xFFFF777D;

    private final SkuaToolsPanel toolsPanel = new SkuaToolsPanel();
    private final Set<String> inventoryAccountsStarted = new HashSet<>();
    private final Set<String> accountStatusRequests = new HashSet<>();
    private String accountId;
    private String profileName;
    private RinkuBrowser browser;
    private RinkuBrowser sizedBrowser;
    private String pageUrl = "";
    private String status = "Starting Skua player...";
    private boolean rinkuReady;
    private boolean hostReady;
    private boolean closing;

    private int browserX;
    private int browserY;
    private int browserWidth;
    private int browserHeight;
    private int requestedBrowserPixelWidth;
    private int requestedBrowserPixelHeight;

    public SkuaPlayerScreen() {
        this(PlayerHostLauncher.DEFAULT_ACCOUNT_ID, "Default Account");
    }

    public SkuaPlayerScreen(String accountId) {
        this(accountId, defaultProfileName(accountId));
    }

    public SkuaPlayerScreen(String accountId, String profileName) {
        super(Component.literal("Skua Player"));
        this.accountId = accountId == null || accountId.isBlank()
                ? PlayerHostLauncher.DEFAULT_ACCOUNT_ID
                : accountId;
        this.profileName = profileName == null || profileName.isBlank()
                ? defaultProfileName(this.accountId)
                : profileName.strip();
    }

    private static String defaultProfileName(String accountId) {
        if (accountId == null || accountId.isBlank()
                || PlayerHostLauncher.DEFAULT_ACCOUNT_ID.equals(accountId)) {
            return "Default Account";
        }

        return "Skua Account";
    }

    @Override
    protected void init() {
        super.init();
        layoutBrowser();

        browser = SkuaPlayerBrowserSession.getBrowser(accountId);
        if (browser != null) {
            rinkuReady = true;
        } else {
            rinkuReady = Rinku.isInitialized();
            if (!rinkuReady) {
                status = "WAITING FOR RINKU BROWSER ENGINE";
                Rinku.scheduleForInit(successful -> Minecraft.getInstance().execute(() -> {
                    if (closing) {
                        return;
                    }

                    rinkuReady = successful;
                    if (!successful) {
                        status = "RINKU FAILED TO INITIALIZE  /  CHECK MINECRAFT LOG";
                        return;
                    }

                    status = hostReady ? "PLAYER CORE READY  /  OPENING GAME" : "RINKU READY  /  STARTING PLAYER CORE";
                    tryOpenPlayer();
                }));
            }
        }

        PlayerHostLauncher.ensureRunning(accountId, result -> {
            if (closing) {
                return;
            }

            hostReady = result.success();
            if (!hostReady) {
                PlayerControlClient.disconnect();
                status = result.message();
                return;
            }

            PlayerControlClient.connect(result.controlUrl(), result.controlToken());
            toolsPanel.refresh();
            pageUrl = result.pageUrl();
            status = rinkuReady ? "PLAYER CORE READY  /  OPENING GAME" : "PLAYER CORE READY  /  WAITING FOR RINKU";
            tryOpenPlayer();
        });

        discoverInventoryAccounts();

        if (browser != null) {
            browser.setFocus(true);
            resizeBrowser();
            status = "SKUA PLAYER ONLINE  /  RETURNING TO LIVE GAME";
        }
    }

    private void layoutBrowser() {
        // AQW's native stage is 958x550. Keep its aspect ratio and leave a small
        // border around the player so it never overwhelms the Minecraft screen.
        int availableWidth = Math.max(1, width - 36);
        int availableHeight = Math.max(1, height - 102);
        double scale = Math.min(
                0.90,
                Math.min(availableWidth * 0.90 / 958.0, availableHeight * 0.90 / 550.0)
        );

        browserWidth = Math.max(1, (int) Math.floor(958.0 * scale));
        browserHeight = Math.max(1, (int) Math.floor(550.0 * scale));
        browserX = (width - browserWidth) / 2;
        browserY = 72 + Math.max(0, (availableHeight - browserHeight) / 2);
    }

    private int getBrowserPixelWidth() {
        double scale = minecraft.getWindow().getGuiScale();
        return Math.max(1, (int) Math.round(browserWidth * scale));
    }

    private int getBrowserPixelHeight() {
        double scale = minecraft.getWindow().getGuiScale();
        return Math.max(1, (int) Math.round(browserHeight * scale));
    }

    private void resizeBrowser() {
        if (browser == null || browserWidth <= 0 || browserHeight <= 0) {
            return;
        }

        // Each Skua tab owns a different RinkuBrowser. The last dimensions belong
        // to the previous browser, not the newly selected one. Background sessions
        // are also deliberately reduced to 480x276, so force a full-size resize
        // whenever the browser reference changes.
        if (browser != sizedBrowser) {
            requestedBrowserPixelWidth = 0;
            requestedBrowserPixelHeight = 0;
        }

        int pixelWidth = getBrowserPixelWidth();
        int pixelHeight = getBrowserPixelHeight();
        if (pixelWidth == requestedBrowserPixelWidth && pixelHeight == requestedBrowserPixelHeight) {
            sizedBrowser = browser;
            return;
        }

        browser.resize(pixelWidth, pixelHeight);
        requestedBrowserPixelWidth = pixelWidth;
        requestedBrowserPixelHeight = pixelHeight;
        sizedBrowser = browser;
    }

    private void tryOpenPlayer() {
        if (closing || browser != null || !hostReady || !rinkuReady || pageUrl.isBlank()) {
            return;
        }

        try {
            int pixelWidth = getBrowserPixelWidth();
            int pixelHeight = getBrowserPixelHeight();
            browser = SkuaPlayerBrowserSession.openOrReuse(accountId, pageUrl, pixelWidth, pixelHeight);
            requestedBrowserPixelWidth = pixelWidth;
            requestedBrowserPixelHeight = pixelHeight;
            status = "SKUA PLAYER ONLINE  /  LOADING ADVENTUREQUEST WORLDS";
        } catch (RuntimeException exception) {
            status = "BROWSER ERROR  /  " + exception.getMessage();
        }
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        layoutBrowser();
        resizeBrowser();
    }

    @Override
    public void tick() {
        super.tick();

        // Minecraft can change its GUI scale when the window is maximized or moved
        // between displays. Keep the off-screen browser in sync with the live viewport.
        layoutBrowser();
        resizeBrowser();

        if (minecraft.player != null && minecraft.player.tickCount % 20 == 0) {
            discoverInventoryAccounts();
        }
        if (minecraft.player != null && minecraft.player.tickCount % 40 == 0) {
            refreshAccountNames();
        }

        if (browser != null && browser.isTextureReady()
                && status.startsWith("SKUA PLAYER ONLINE")) {
            status = "SKUA PLAYER ONLINE  /  LIVE GAME VIEW";
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, BACKGROUND);

        graphics.fill(8, 8, width - 8, height - 8, SHELL);
        graphics.fill(12, 12, width - 12, 38, 0xFF0E1722);
        graphics.fill(12, 38, width - 12, 39, SCREEN_EDGE);
        graphics.fill(browserX - 3, browserY - 3,
                browserX + browserWidth + 3, browserY + browserHeight + 3, SCREEN_EDGE);
        graphics.fill(browserX, browserY,
                browserX + browserWidth, browserY + browserHeight, SCREEN_FILL);

        graphics.drawString(font, "SKUA SYSTEMS", 21, 20, TEAL, false);
        graphics.drawString(font, clip(profileName, Math.max(40, width - 350)), 145, 20, TEXT, false);
        graphics.drawString(font, hostReady ? "PLAYER READY" : "PLAYER STARTING",
                width - 170, 20, hostReady ? TEAL : MUTED, false);
        graphics.fill(12, 40, width - 12, 66, 0xFF0D1722);
        renderAccountTabs(graphics);
        graphics.fill(width - 83, 12, width - 12, 34, toolsPanel.isOpen() ? TEAL_DARK : 0xFF233447);
        graphics.drawCenteredString(font, toolsPanel.isOpen() ? "HIDE TOOLS" : "TOOLS  F6",
                width - 47, 20, TEXT);

        if (browser != null && browser.isTextureReady()) {
            ResourceLocation texture = browser.getTextureIdentifier();
            if (texture != null) {
                int textureWidth = browser.getRenderer().getTextureWidth();
                int textureHeight = browser.getRenderer().getTextureHeight();
                graphics.blit(
                        texture,
                        browserX,
                        browserY,
                        browserWidth,
                        browserHeight,
                        0.0F,
                        0.0F,
                        textureWidth,
                        textureHeight,
                        textureWidth,
                        textureHeight
                );
            }
        } else {
            renderPlayerStatus(graphics);
        }

        graphics.fill(12, height - 35, width - 12, height - 34, SCREEN_EDGE);
        graphics.drawString(font, clip(status, width - 125), 21, height - 25,
                status.contains("ERROR") || status.contains("FAILED") || status.contains("missing") ? RED : MUTED, false);
        graphics.drawString(font, "ESC  HIDE", width - 88, height - 25, VIOLET, false);

        toolsPanel.render(graphics, font, width, height, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Finds additional handheld profiles in the player's inventory and starts
     * their hidden game browsers so they are ready when the player switches tabs.
     */
    private void discoverInventoryAccounts() {
        if (minecraft.player == null) {
            return;
        }

        for (ItemStack stack : minecraft.player.getInventory().items) {
            discoverInventoryAccount(stack);
        }

        discoverInventoryAccount(minecraft.player.getOffhandItem());
    }

    private void discoverInventoryAccount(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof SkuaConsoleItem)) {
            return;
        }

        String discoveredAccountId = SkuaConsoleItem.getAccountId(stack);
        if (discoveredAccountId.equals(PlayerHostLauncher.DEFAULT_ACCOUNT_ID)
                || discoveredAccountId.equals(accountId)
                || !inventoryAccountsStarted.add(discoveredAccountId)) {
            return;
        }

        String discoveredProfileName = SkuaConsoleItem.getProfileName(stack);
        SkuaPlayerBrowserSession.setProfileName(discoveredAccountId, discoveredProfileName);
        PlayerHostLauncher.ensureRunningInBackground(discoveredAccountId, result -> {
            if (!result.success()) {
                minecraft.gui.setOverlayMessage(
                        Component.literal("Skua account " + discoveredProfileName + ": " + result.message()),
                        false
                );
            }
        });
    }

    /**
     * Polls each independent PlayerHost session for its live AQW username.
     * This uses the session's own control URL and token rather than switching
     * the active tools connection while another account is displayed.
     */
    private void refreshAccountNames() {
        if (closing) {
            return;
        }

        for (String runningAccountId : PlayerHostLauncher.getRunningAccountIds()) {
            PlayerHostLauncher.LaunchResult session = PlayerHostLauncher.getSession(runningAccountId);
            if (session == null || !accountStatusRequests.add(runningAccountId)) {
                continue;
            }

            PlayerControlClient.getStatus(session.controlUrl(), session.controlToken(), response -> {
                accountStatusRequests.remove(runningAccountId);
                if (closing || response == null || !response.isJsonObject()) {
                    return;
                }

                try {
                    com.google.gson.JsonObject accountStatus = response.getAsJsonObject();
                    boolean loggedIn = accountStatus.has("logged_in")
                            && accountStatus.get("logged_in").getAsBoolean();
                    String username = accountStatus.has("username")
                            && !accountStatus.get("username").isJsonNull()
                            ? accountStatus.get("username").getAsString()
                            : "";

                    if (loggedIn && !username.isBlank()) {
                        SkuaPlayerBrowserSession.setGameUsername(runningAccountId, username);
                        if (runningAccountId.equals(accountId)) {
                            profileName = username;
                        }
                    }
                } catch (RuntimeException ignored) {
                    // A transient status response must not interrupt account switching.
                }
            });
        }
    }

    private List<String> getAccountTabIds() {
        java.util.LinkedHashSet<String> accountIds = new java.util.LinkedHashSet<>();
        accountIds.addAll(PlayerHostLauncher.getRunningAccountIds());
        accountIds.addAll(SkuaPlayerBrowserSession.getAccountIds());
        accountIds.add(accountId);
        return accountIds.stream().sorted().toList();
    }

    private void renderAccountTabs(GuiGraphics graphics) {
        int x = 20;
        for (String id : getAccountTabIds()) {
            String label = getAccountTabLabel(id);
            int tabWidth = getAccountTabWidth(label);
            if (x + tabWidth > width - 95) {
                break;
            }

            graphics.fill(x, 43, x + tabWidth, 63, id.equals(accountId) ? TEAL_DARK : 0xFF233447);
            graphics.drawCenteredString(font, label, x + tabWidth / 2, 49,
                    id.equals(accountId) ? TEXT : MUTED);
            x += tabWidth + 5;
        }

        graphics.drawString(font, "CTRL+TAB  SWITCH", Math.max(20, width - 145), 49, MUTED, false);
    }

    private String getAccountTabLabel(String id) {
        return clip(SkuaPlayerBrowserSession.getProfileName(id).toUpperCase(java.util.Locale.ROOT), 108);
    }

    private int getAccountTabWidth(String label) {
        return Math.max(54, Math.min(128, font.width(label) + 16));
    }

    private String accountAt(double mouseX, double mouseY) {
        if (mouseY < 40 || mouseY > 66) {
            return null;
        }

        int x = 20;
        for (String id : getAccountTabIds()) {
            String label = getAccountTabLabel(id);
            int tabWidth = getAccountTabWidth(label);
            if (x + tabWidth > width - 95) {
                break;
            }
            if (mouseX >= x && mouseX <= x + tabWidth) {
                return id;
            }
            x += tabWidth + 5;
        }

        return null;
    }

    private void cycleAccount(boolean backwards) {
        List<String> accountIds = getAccountTabIds();
        if (accountIds.size() < 2) {
            status = "NO OTHER SKUA ACCOUNTS LOADED";
            return;
        }

        int currentIndex = accountIds.indexOf(accountId);
        int direction = backwards ? -1 : 1;
        int nextIndex = Math.floorMod(currentIndex + direction, accountIds.size());
        selectAccount(accountIds.get(nextIndex));
    }

    private void selectAccount(String nextAccountId) {
        if (nextAccountId == null || nextAccountId.equals(accountId)) {
            return;
        }

        SkuaPlayerBrowserSession.releaseFocus(accountId);
        PlayerControlClient.disconnect();
        accountId = nextAccountId;
        profileName = SkuaPlayerBrowserSession.getProfileName(accountId);
        browser = SkuaPlayerBrowserSession.getBrowser(accountId);
        if (browser != null) {
            // Re-focus and resize immediately instead of waiting for the host
            // status callback. This keeps clicks responsive during a tab switch.
            browser.setFocus(true);
            resizeBrowser();
        }
        hostReady = false;
        status = "SWITCHING TO " + profileName.toUpperCase(java.util.Locale.ROOT);
        startSelectedAccount();
    }

    private void startSelectedAccount() {
        String requestedAccountId = accountId;
        PlayerHostLauncher.ensureRunning(requestedAccountId, result -> {
            if (closing || !requestedAccountId.equals(accountId)) {
                return;
            }

            hostReady = result.success();
            if (!hostReady) {
                PlayerControlClient.disconnect();
                status = result.message();
                return;
            }

            PlayerControlClient.connect(result.controlUrl(), result.controlToken());
            toolsPanel.refresh();
            pageUrl = result.pageUrl();
            browser = SkuaPlayerBrowserSession.getBrowser(accountId);
            status = rinkuReady ? "PLAYER CORE READY  /  OPENING GAME" : "PLAYER CORE READY  /  WAITING FOR RINKU";
            if (browser != null) {
                browser.setFocus(true);
                resizeBrowser();
                status = "SKUA PLAYER ONLINE  /  RETURNING TO LIVE GAME";
            } else {
                tryOpenPlayer();
            }
        });
    }

    private void renderPlayerStatus(GuiGraphics graphics) {
        String title = hostReady ? "PREPARING THE GAME VIEW" : "PLAYER CORE NOT READY";
        graphics.drawCenteredString(font, title, width / 2, browserY + browserHeight / 2 - 20,
                hostReady ? TEAL : RED);
        graphics.drawCenteredString(font, clip(status, browserWidth - 40),
                width / 2, browserY + browserHeight / 2, TEXT);
        graphics.drawCenteredString(font, "THE GAME WILL APPEAR HERE  /  NO DESKTOP WINDOW REQUIRED",
                width / 2, browserY + browserHeight / 2 + 22, MUTED);
    }

    private String clip(String value, int maxWidth) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String clipped = value;
        while (clipped.length() > 1 && font.width(clipped) > maxWidth) {
            clipped = clipped.substring(0, clipped.length() - 1);
        }

        return clipped.equals(value) ? value : clipped + "...";
    }

    private boolean isInsideBrowser(double mouseX, double mouseY) {
        return mouseX >= browserX && mouseX <= browserX + browserWidth
                && mouseY >= browserY && mouseY <= browserY + browserHeight;
    }

    private int browserMouseX(double mouseX) {
        if (browserWidth <= 0 || requestedBrowserPixelWidth <= 0) {
            return 0;
        }

        return (int) ((mouseX - browserX) * requestedBrowserPixelWidth / browserWidth);
    }

    private int browserMouseY(double mouseY) {
        if (browserHeight <= 0 || requestedBrowserPixelHeight <= 0) {
            return 0;
        }

        return (int) ((mouseY - browserY) * requestedBrowserPixelHeight / browserHeight);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseY >= 12 && mouseY <= 34 && mouseX >= width - 83 && mouseX <= width - 12) {
            toolsPanel.toggle(width, height);
            return true;
        }

        String clickedAccount = accountAt(mouseX, mouseY);
        if (button == 0 && clickedAccount != null) {
            selectAccount(clickedAccount);
            return true;
        }

        if (toolsPanel.mouseClicked(mouseX, mouseY, button, width, height)) {
            return true;
        }

        if (browser == null || !browser.isTextureReady() || !isInsideBrowser(mouseX, mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        browser.sendMousePress(browserMouseX(mouseX), browserMouseY(mouseY), button);
        browser.setFocus(true);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (toolsPanel.isPointerOver(mouseX, mouseY, width, height)
                || mouseY >= 40 && mouseY <= 66
                || mouseY >= 12 && mouseY <= 34 && mouseX >= width - 83 && mouseX <= width - 12) {
            return true;
        }

        if (browser != null) {
            browser.sendMouseRelease(browserMouseX(mouseX), browserMouseY(mouseY), button);
            browser.setFocus(true);
            return true;
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (toolsPanel.isPointerOver(mouseX, mouseY, width, height)
                || mouseY >= 12 && mouseY <= 34 && mouseX >= width - 83 && mouseX <= width - 12) {
            super.mouseMoved(mouseX, mouseY);
            return;
        }

        if (browser != null && isInsideBrowser(mouseX, mouseY)) {
            browser.sendMouseMove(browserMouseX(mouseX), browserMouseY(mouseY));
        }

        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (toolsPanel.isPointerOver(mouseX, mouseY, width, height)) {
            return true;
        }

        if (browser != null) {
            browser.sendMouseMove(browserMouseX(mouseX), browserMouseY(mouseY));
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (toolsPanel.mouseScrolled(mouseX, mouseY, delta, width, height)) {
            return true;
        }

        if (browser != null && isInsideBrowser(mouseX, mouseY)) {
            browser.sendMouseWheel(browserMouseX(mouseX), browserMouseY(mouseY), delta, 0);
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        if (keyCode == GLFW.GLFW_KEY_F6) {
            toolsPanel.toggle(width, height);
            return true;
        }

        boolean controlDown = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 || Screen.hasControlDown();
        boolean shiftDown = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 || Screen.hasShiftDown();
        if (keyCode == GLFW.GLFW_KEY_TAB && controlDown) {
            cycleAccount(shiftDown);
            return true;
        }

        if (toolsPanel.isOpen()) {
            toolsPanel.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }

        if (browser != null) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_TAB
                && ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 || Screen.hasControlDown())) {
            return true;
        }

        if (toolsPanel.isOpen()) {
            return true;
        }

        if (browser != null) {
            browser.sendKeyRelease(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }

        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (toolsPanel.isOpen()) {
            toolsPanel.charTyped(codePoint, modifiers);
            return true;
        }

        if (browser != null && codePoint != 0) {
            browser.sendKeyTyped(codePoint, modifiers);
            browser.setFocus(true);
            return true;
        }

        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        closing = true;
        SkuaPlayerBrowserSession.releaseFocus(accountId);
        super.onClose();
    }
}
