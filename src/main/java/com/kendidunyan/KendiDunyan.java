package com.kendidunyan;

import com.kendidunyan.net.Payloads;
import com.kendidunyan.world.EditorManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class KendiDunyan implements ModInitializer {
    public static final String ID = "kendidunyan";
    public static Item EDITOR;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("world_editor"));
        EDITOR = Registry.register(BuiltInRegistries.ITEM, key,
                new WorldEditorItem(new Item.Properties().setId(key).stacksTo(1)));

        PayloadTypeRegistry.serverboundPlay().register(Payloads.Settings.TYPE, Payloads.Settings.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Structures.TYPE, Payloads.Structures.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Settings.TYPE, (payload, context) ->
                context.server().execute(() -> EditorManager.update(context.player(), payload)));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                EditorManager.join(handler.getPlayer(), server));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                EditorManager.leave(handler.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(EditorManager::preview);
    }
}
