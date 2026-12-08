package io.github.wtffidy.skuacraft.client;

import io.github.wtffidy.skuacraft.SkuaCraft;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class SkuaCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(SkuaCraft.SERVER_RACK_ENTITY, SkuaRackRenderer::new);
    }
}
