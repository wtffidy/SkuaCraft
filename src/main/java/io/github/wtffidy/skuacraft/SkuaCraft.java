package io.github.wtffidy.skuacraft;

import io.github.wtffidy.skuacraft.block.SkuaRackBlock;
import io.github.wtffidy.skuacraft.block.entity.SkuaRackBlockEntity;
import io.github.wtffidy.skuacraft.config.SkuaCraftConfig;
import io.github.wtffidy.skuacraft.item.SkuaConsoleItem;
import io.github.wtffidy.skuacraft.network.FabricNetwork;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class SkuaCraft implements ModInitializer {
    public static final String MOD_ID = "skuacraft";

    public static final Block SERVER_RACK_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK, id("server_rack"),
            new SkuaRackBlock(BlockBehaviour.Properties.of().strength(3.5F, 6.0F).sound(SoundType.METAL))
    );
    public static final BlockEntityType<SkuaRackBlockEntity> SERVER_RACK_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("server_rack"),
            BlockEntityType.Builder.of(SkuaRackBlockEntity::new, SERVER_RACK_BLOCK).build(null)
    );
    public static final Item SERVER_RACK = Registry.register(
            BuiltInRegistries.ITEM, id("server_rack"),
            new BlockItem(SERVER_RACK_BLOCK, new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );
    public static final Item SKUA_CONSOLE = Registry.register(
            BuiltInRegistries.ITEM, id("skua_console"),
            new SkuaConsoleItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );
    public static final CreativeModeTab SKUA_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, id("skuacraft"),
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.skuacraft"))
                    .icon(() -> new ItemStack(SKUA_CONSOLE))
                    .displayItems((parameters, output) -> {
                        output.accept(SKUA_CONSOLE);
                        output.accept(SERVER_RACK);
                    }).build()
    );

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SkuaCraftConfig.load();
        FabricNetwork.register();
    }
}
