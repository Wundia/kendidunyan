package com.kendidunyan.client;

import com.kendidunyan.net.Payloads;
import com.kendidunyan.world.Tool;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EditorScreen extends Screen {
    private static final String[] MATERIALS = {"Toprak patika", "Çakıl", "Kaldırım taşı"};
    private static int tool = 0, radius = 12, height = 12, material = 0, rotation = 0, structure = 0;

    public EditorScreen() {
        super(Component.literal("Dünya Düzenleyici"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 155, right = width / 2 + 5;
        for (Tool t : Tool.values()) {
            int i = t.ordinal();
            String label = (i == tool ? "» " : "") + t.label;
            button(label, i % 2 == 0 ? left : right, 24 + i / 2 * 22, 150, () -> tool = i);
        }
        int y = 116;
        button("Yarıçap: " + radius, left, y, 150, () -> radius = radius >= 48 ? 4 : radius + 4);
        button("Yükseklik: " + height, right, y, 150, () -> height = height >= 64 ? 4 : height + 4);
        button("Yol: " + MATERIALS[material], left, y + 22, 150, () -> material = (material + 1) % MATERIALS.length);
        button("Dönüş: " + rotation * 90 + "°", right, y + 22, 150, () -> rotation = (rotation + 1) % 4);
        button("Yapı: " + structureName(), left, y + 44, 310,
                () -> structure = (structure + 1) % KendiDunyanClient.structures.size());
        addRenderableWidget(Button.builder(Component.literal("Geri Al"), b -> send(true))
                .bounds(left, y + 68, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Tamam"), b -> onClose())
                .bounds(right, y + 68, 150, 20).build());
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            send(false);
            rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    private static String structureName() {
        structure = Math.floorMod(structure, KendiDunyanClient.structures.size());
        return KendiDunyanClient.structures.get(structure);
    }

    private static void send(boolean undo) {
        ClientPlayNetworking.send(new Payloads.Settings(tool, radius, height, material, rotation,
                structureName(), undo));
    }

    @Override
    public void onClose() {
        send(false);
        super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
