package com.kendidunyan.net;

import com.kendidunyan.KendiDunyan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    private Payloads() {}

    public record Settings(int tool, int radius, int height, int material, int rotation,
                           String structure, boolean undo) implements CustomPacketPayload {
        public static final Type<Settings> TYPE = new Type<>(KendiDunyan.id("settings"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Settings> CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeVarInt(s.tool);
                    buf.writeVarInt(s.radius);
                    buf.writeVarInt(s.height);
                    buf.writeVarInt(s.material);
                    buf.writeVarInt(s.rotation);
                    buf.writeUtf(s.structure);
                    buf.writeBoolean(s.undo);
                },
                buf -> new Settings(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readBoolean()));

        @Override
        public Type<Settings> type() {
            return TYPE;
        }
    }

    public record Structures(List<String> names) implements CustomPacketPayload {
        public static final Type<Structures> TYPE = new Type<>(KendiDunyan.id("structures"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Structures> CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeVarInt(s.names.size());
                    s.names.forEach(buf::writeUtf);
                },
                buf -> {
                    int size = buf.readVarInt();
                    List<String> names = new ArrayList<>();
                    for (int i = 0; i < size; i++) names.add(buf.readUtf());
                    return new Structures(names);
                });

        @Override
        public Type<Structures> type() {
            return TYPE;
        }
    }
}
