package com.kendidunyan.client;

import com.kendidunyan.KendiDunyan;
import com.kendidunyan.net.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class KendiDunyanClient implements ClientModInitializer {
    static List<String> structures = List.of("ev");

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(KendiDunyan.id("main"));
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.kendidunyan.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Structures.TYPE,
                (payload, context) -> structures = payload.names());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    client.gui.setScreen(new EditorScreen());
                }
            }
        });
    }
}
