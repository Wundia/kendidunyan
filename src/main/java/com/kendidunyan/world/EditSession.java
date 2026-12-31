package com.kendidunyan.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Tek bir işlemin değiştirdiği blokları saklar. */
public class EditSession {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public final ServerLevel level;
    private final Map<BlockPos, BlockState> original = new LinkedHashMap<>();

    public EditSession(ServerLevel level) {
        this.level = level;
    }

    public void remember(BlockPos pos) {
        if (!level.isOutsideBuildHeight(pos)) {
            original.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        }
    }

    public void set(BlockPos pos, BlockState state) {
        if (level.isOutsideBuildHeight(pos)) return;
        remember(pos);
        level.setBlock(pos, state, FLAGS);
    }

    public void set(int x, int y, int z, BlockState state) {
        set(new BlockPos(x, y, z), state);
    }

    /** En üstteki zemin bloğunun Y değeri (yapraklar hariç). */
    public int surface(int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    public boolean isEmpty() {
        return original.isEmpty();
    }

    public void undo() {
        List<Map.Entry<BlockPos, BlockState>> entries = new ArrayList<>(original.entrySet());
        for (int i = entries.size() - 1; i >= 0; i--) {
            level.setBlock(entries.get(i).getKey(), entries.get(i).getValue(), FLAGS);
        }
    }
}
