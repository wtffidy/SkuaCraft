package io.github.wtffidy.skuacraft.item;

import io.github.wtffidy.skuacraft.client.PlayerHostLauncher;
import io.github.wtffidy.skuacraft.client.SkuaClientHooks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.UUID;

public final class SkuaConsoleItem extends Item {
    private static final String PROFILE_ID_KEY = "SkuaAccountId";

    public SkuaConsoleItem(Properties properties) {
        super(properties);
    }

    public static String getAccountId(ItemStack stack) {
        return stack.hasTag() && stack.getTag().hasUUID(PROFILE_ID_KEY)
                ? stack.getTag().getUUID(PROFILE_ID_KEY).toString()
                : PlayerHostLauncher.DEFAULT_ACCOUNT_ID;
    }

    public static String getProfileName(ItemStack stack) {
        if (stack.hasCustomHoverName()) {
            String customName = stack.getHoverName().getString().strip();
            if (!customName.isBlank()) {
                return customName;
            }
        }

        String accountId = getAccountId(stack);
        return PlayerHostLauncher.DEFAULT_ACCOUNT_ID.equals(accountId)
                ? "Default Account"
                : "Account " + accountId.substring(0, Math.min(8, accountId.length())).toUpperCase(java.util.Locale.ROOT);
    }

    public static String assignAccountId(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().hasUUID(PROFILE_ID_KEY)) {
            assignNewAccountId(stack);
        }

        return stack.getTag().getUUID(PROFILE_ID_KEY).toString();
    }

    public static String assignNewAccountId(ItemStack stack) {
        UUID accountId = UUID.randomUUID();
        stack.getOrCreateTag().putUUID(PROFILE_ID_KEY, accountId);
        return accountId.toString();
    }

    public static boolean hasOtherConsoleWithAccountId(Player player, ItemStack excludedStack, String accountId) {
        if (player == null || accountId == null || accountId.isBlank()) {
            return false;
        }

        for (ItemStack candidate : player.getInventory().items) {
            if (candidate != excludedStack && hasAccountId(candidate, accountId)) {
                return true;
            }
        }

        ItemStack offhand = player.getOffhandItem();
        return offhand != excludedStack && hasAccountId(offhand, accountId);
    }

    private static boolean hasEarlierConsoleWithAccountId(Player player, ItemStack stack, String accountId) {
        for (ItemStack candidate : player.getInventory().items) {
            if (candidate == stack) {
                return false;
            }

            if (hasAccountId(candidate, accountId)) {
                return true;
            }
        }

        if (stack == player.getOffhandItem()) {
            for (ItemStack candidate : player.getInventory().items) {
                if (hasAccountId(candidate, accountId)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasAccountId(ItemStack stack, String accountId) {
        return !stack.isEmpty()
                && stack.getItem() instanceof SkuaConsoleItem
                && accountId.equals(getAccountId(stack));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof Player player) {
            // The server assigns the persistent profile ID so it survives inventory sync,
            // saves, and moving the controller between a handheld and a rack.
            String accountId = assignAccountId(stack);

            // Creative copies duplicate item NBT. Keep the first physical console's
            // identity and give later copies independent PlayerHost/browser sessions.
            if (hasEarlierConsoleWithAccountId(player, stack, accountId)) {
                assignNewAccountId(stack);
            }
        }

        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String accountId = getAccountId(stack);

        if (level.isClientSide) {
            if (player.isShiftKeyDown()) {
                String profileName = getProfileName(stack);
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> SkuaClientHooks.openProfileEditor(accountId, hand, profileName));
            } else {
                String profileName = getProfileName(stack);
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> SkuaClientHooks.openConsole(accountId, profileName));
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
