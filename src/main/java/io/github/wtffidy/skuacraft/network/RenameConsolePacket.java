package io.github.wtffidy.skuacraft.network;

import io.github.wtffidy.skuacraft.item.SkuaConsoleItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;

public record RenameConsolePacket(InteractionHand hand, String profileName) {
    private static final int MAX_PROFILE_NAME_LENGTH = 24;

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(hand);
        buffer.writeUtf(profileName, MAX_PROFILE_NAME_LENGTH);
    }

    public static RenameConsolePacket decode(FriendlyByteBuf buffer) {
        return new RenameConsolePacket(buffer.readEnum(InteractionHand.class), buffer.readUtf(MAX_PROFILE_NAME_LENGTH));
    }

    public void handle(ServerPlayer player) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SkuaConsoleItem)) {
            return;
        }

        String name = sanitize(profileName);
        if (name.isBlank()) {
            return;
        }

        stack.setHoverName(Component.literal(name));
        player.displayClientMessage(Component.literal("Skua profile renamed to " + name + "."), true);
    }

    private static String sanitize(String value) {
        if (value == null) return "";
        String sanitized = value.replaceAll("[\\p{Cc}]", "").strip();
        int count = sanitized.codePointCount(0, sanitized.length());
        return count > MAX_PROFILE_NAME_LENGTH
                ? sanitized.substring(0, sanitized.offsetByCodePoints(0, MAX_PROFILE_NAME_LENGTH))
                : sanitized;
    }
}
