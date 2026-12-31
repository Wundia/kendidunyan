package com.kendidunyan.world;

public enum Tool {
    MOUNTAIN("Dağ / Tepe"), RIVER("Nehir"), FLATTEN("Düzleştir"), ROAD("Yol"),
    PREFAB("Hazır Yapı"), VILLAGE("Köy"), FOREST("Orman");

    public final String label;

    Tool(String label) {
        this.label = label;
    }

    public static Tool of(int index) {
        return values()[Math.floorMod(index, values().length)];
    }
}
