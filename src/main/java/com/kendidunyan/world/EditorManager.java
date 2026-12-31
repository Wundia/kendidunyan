package com.kendidunyan.world;

import com.kendidunyan.KendiDunyan;
import com.kendidunyan.net.Payloads;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Oyuncu başına ayarlar ve geri alma geçmişi (sunucu iş parçacığında). */
public final class EditorManager {
    private EditorManager() {}

    private static final int MAX_UNDO = 20;
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        Payloads.Settings settings = new Payloads.Settings(0, 12, 12, 0, 0, "ev", false);
        BlockPos firstPoint;
        ServerLevel firstLevel;
        final Deque<EditSession> history = new ArrayDeque<>();
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static void say(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(text));
    }

    public static void join(ServerPlayer player, MinecraftServer server) {
        ServerPlayNetworking.send(player, new Payloads.Structures(Prefabs.names(server)));
        if (!isBuilderWorld(server)) return;
        ItemStack tool = new ItemStack(KendiDunyan.EDITOR);
        if (!player.getInventory().contains(tool)) {
            player.setGameMode(GameType.CREATIVE);
            player.getInventory().add(tool);
        }
    }

    private static boolean isBuilderWorld(MinecraftServer server) {
        if (!(server.overworld().getChunkSource().getGenerator() instanceof FlatLevelSource flat)) return false;
        var layers = flat.settings().getLayersInfo();
        return layers.size() == 4 && layers.get(1).getHeight() == 59;
    }

    public static void leave(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static void update(ServerPlayer player, Payloads.Settings in) {
        if (!player.hasInfiniteMaterials()) return;
        State state = state(player);
        if (in.undo()) {
            EditSession last = state.history.pollFirst();
            if (last == null) {
                say(player, "Geri alınacak işlem yok");
            } else {
                last.undo();
                say(player, "Geri alındı (" + state.history.size() + " işlem kaldı)");
            }
            return;
        }
        if (in.tool() != state.settings.tool()) state.firstPoint = null;
        state.settings = new Payloads.Settings(in.tool(), Math.clamp(in.radius(), 1, 48),
                Math.clamp(in.height(), 1, 64), in.material(), in.rotation(), in.structure(), false);
    }

    private static BlockPos target(ServerPlayer player) {
        HitResult hit = player.pick(128.0, 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() != HitResult.Type.MISS
                ? block.getBlockPos() : null;
    }

    private static Rotation rotation(int index) {
        return Rotation.values()[Math.floorMod(index, 4)];
    }

    public static void apply(ServerPlayer player) {
        if (!player.hasInfiniteMaterials()) {
            say(player, "Bu araç yalnızca Yaratıcı modda çalışır");
            return;
        }
        BlockPos pos = target(player);
        if (pos == null) {
            say(player, "128 blok içinde bir zemine nişan al");
            return;
        }
        State state = state(player);
        Payloads.Settings cfg = state.settings;
        Tool tool = Tool.of(cfg.tool());
        ServerLevel level = player.level();

        BlockPos first = state.firstLevel == level ? state.firstPoint : null;
        boolean twoPoints = tool == Tool.RIVER || tool == Tool.ROAD;
        if (twoPoints && first == null) {
            state.firstPoint = pos;
            state.firstLevel = level;
            say(player, "Başlangıç seçildi, şimdi bitiş noktasına sağ tıkla");
            return;
        }
        if (twoPoints && !first.closerThan(pos, 200)) {
            say(player, "Noktalar en fazla 200 blok uzak olabilir");
            return;
        }

        EditSession session = new EditSession(level);
        switch (tool) {
            case MOUNTAIN -> Terraform.mountain(session, pos, cfg.radius(), cfg.height());
            case FLATTEN -> Terraform.flatten(session, pos, cfg.radius());
            case RIVER -> {
                Terraform.river(session, first, pos, Math.clamp(cfg.radius() / 4, 1, 8),
                        Math.clamp(cfg.height() / 4, 1, 6));
                state.firstPoint = null;
            }
            case ROAD -> {
                Terraform.road(session, first, pos, Math.min(3, cfg.radius() / 8), cfg.material());
                state.firstPoint = pos; // yol zincirleme devam eder
            }
            case PREFAB -> {
                if (!Prefabs.place(session, cfg.structure(), pos.above(), rotation(cfg.rotation()))) {
                    say(player, "Yapı okunamadı: " + cfg.structure());
                }
            }
            case VILLAGE -> Nature.village(session, pos);
            case FOREST -> Nature.forest(session, pos, cfg.radius());
        }
        if (!session.isEmpty()) {
            state.history.addFirst(session);
            while (state.history.size() > MAX_UNDO) state.history.removeLast();
            say(player, tool.label + " tamamlandı");
        }
    }

    /** Yapı aracı eldeyken nişan alınan yerde parçacık kutusu çizer. */
    public static void preview(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            State state = STATES.get(player.getUUID());
            if (state == null || Tool.of(state.settings.tool()) != Tool.PREFAB
                    || !player.getMainHandItem().is(KendiDunyan.EDITOR)) continue;
            BlockPos pos = target(player);
            if (pos == null) continue;
            BoundingBox box = Prefabs.bounds(server, state.settings.structure(), pos.above(),
                    rotation(state.settings.rotation()));
            if (box != null) outline(player.level(), box);
        }
    }

    private static void outline(ServerLevel level, BoundingBox b) {
        double x1 = b.minX(), y1 = b.minY(), z1 = b.minZ();
        double x2 = b.maxX() + 1, y2 = b.maxY() + 1, z2 = b.maxZ() + 1;
        for (double x = x1; x <= x2; x++)
            for (double y : new double[]{y1, y2})
                for (double z : new double[]{z1, z2}) dot(level, x, y, z);
        for (double y = y1; y <= y2; y++)
            for (double x : new double[]{x1, x2})
                for (double z : new double[]{z1, z2}) dot(level, x, y, z);
        for (double z = z1; z <= z2; z++)
            for (double x : new double[]{x1, x2})
                for (double y : new double[]{y1, y2}) dot(level, x, y, z);
    }

    private static void dot(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
