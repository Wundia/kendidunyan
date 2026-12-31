package com.kendidunyan.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class Terraform {
    private Terraform() {}

    private static final Block[] ROADS = {Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COBBLESTONE};

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    public static void mountain(EditSession s, BlockPos center, int radius, int height) {
        long seed = s.level.getRandom().nextLong();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) / radius;
                if (d > 1) continue;
                int x = center.getX() + dx, z = center.getZ() + dz;
                double slope = Math.pow((Math.cos(d * Math.PI) + 1) / 2, 1.2);
                double rough = 1 + 0.45 * (noise(seed, x / 9.0, z / 9.0) - 0.5)
                        + 0.2 * (noise(seed + 1, x / 4.0, z / 4.0) - 0.5);
                int rise = (int) Math.round(height * slope * rough);
                if (rise <= 0) continue;
                int base = s.surface(x, z);
                for (int i = 0; i <= rise; i++) {
                    Block block = i == rise ? Blocks.GRASS_BLOCK : i >= rise - 3 ? Blocks.DIRT : Blocks.STONE;
                    s.set(x, base + i, z, block.defaultBlockState());
                }
            }
        }
    }

    public static void flatten(EditSession s, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                level(s, center.getX() + dx, center.getZ() + dz, center.getY());
            }
        }
    }

    /** Bir sütunu verilen yüksekliğe getirir ve üstünü boşaltır. */
    static void level(EditSession s, int x, int z, int target) {
        int top = s.surface(x, z);
        for (int y = Math.max(top, target) + 12; y > target; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!s.level.getBlockState(pos).isAir()) s.set(pos, air());
        }
        for (int y = Math.min(top, target) + 1; y < target; y++) s.set(x, y, z, Blocks.DIRT.defaultBlockState());
        s.set(x, target, z, Blocks.GRASS_BLOCK.defaultBlockState());
    }

    public static void river(EditSession s, BlockPos a, BlockPos b, int width, int depth) {
        Map<Long, Double> columns = line(a, b, width, true);
        int waterY = Math.min(a.getY(), b.getY());
        columns.forEach((key, dist) -> {
            int x = (int) (key >> 32), z = key.intValue();
            double edge = dist / (width + 0.5);
            int local = Math.max(1, (int) Math.round(depth * (1 - edge * edge)));
            int top = s.surface(x, z);
            for (int y = Math.max(top, waterY) + 4; y > waterY; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!s.level.getBlockState(pos).isAir()) s.set(pos, air());
            }
            s.set(x, waterY - local, z, (dist < width * 0.5 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState());
            s.set(x, waterY - local - 1, z, Blocks.STONE.defaultBlockState());
            for (int y = waterY - local + 1; y <= waterY; y++) s.set(x, y, z, Blocks.WATER.defaultBlockState());
        });
    }

    public static void road(EditSession s, BlockPos a, BlockPos b, int width, int material) {
        BlockState state = ROADS[Math.floorMod(material, ROADS.length)].defaultBlockState();
        line(a, b, Math.max(0, width), false).keySet().forEach(key -> {
            int x = (int) (key >> 32), z = key.intValue();
            int y = s.surface(x, z);
            if (!s.level.getFluidState(new BlockPos(x, y, z)).isEmpty()) return;
            BlockPos above = new BlockPos(x, y + 1, z);
            if (!s.level.getBlockState(above).isAir()) s.set(above, air());
            s.set(x, y, z, state);
        });
    }

    /** Sütun -> merkez çizgisine en kısa uzaklık. */
    private static Map<Long, Double> line(BlockPos a, BlockPos b, int width, boolean meander) {
        Map<Long, Double> result = new HashMap<>();
        double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
        double length = Math.max(1, Math.sqrt(dx * dx + dz * dz));
        int steps = (int) Math.ceil(length * 2);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double bend = meander ? Math.sin(t * Math.PI) * Math.sin(t * length / 8) * 3 : 0;
            double cx = a.getX() + dx * t - dz / length * bend;
            double cz = a.getZ() + dz * t + dx / length * bend;
            for (int ox = -width; ox <= width; ox++) {
                for (int oz = -width; oz <= width; oz++) {
                    double dist = Math.sqrt(ox * ox + oz * oz);
                    if (dist > width + 0.3) continue;
                    int x = (int) Math.round(cx) + ox, z = (int) Math.round(cz) + oz;
                    result.merge(((long) x << 32) | (z & 0xffffffffL), dist, Math::min);
                }
            }
        }
        return result;
    }

    private static double noise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double tx = x - x0, tz = z - z0;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double top = hash(seed, x0, z0) * (1 - tx) + hash(seed, x0 + 1, z0) * tx;
        double bottom = hash(seed, x0, z0 + 1) * (1 - tx) + hash(seed, x0 + 1, z0 + 1) * tx;
        return top * (1 - tz) + bottom * tz;
    }

    private static double hash(long seed, int x, int z) {
        long h = seed + x * 341873128712L + z * 132897987541L;
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h & 0xffffff) / (double) 0xffffff;
    }
}
