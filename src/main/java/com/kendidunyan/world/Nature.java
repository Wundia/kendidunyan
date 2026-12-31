package com.kendidunyan.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class Nature {
    private Nature() {}

    private static final int HALF = 17;

    public static void village(EditSession s, BlockPos ground) {
        for (int dx = -HALF; dx <= HALF; dx++)
            for (int dz = -HALF; dz <= HALF; dz++)
                Terraform.level(s, ground.getX() + dx, ground.getZ() + dz, ground.getY());

        Terraform.road(s, ground.offset(-HALF, 0, 0), ground.offset(HALF, 0, 0), 1, 0);
        Terraform.road(s, ground.offset(0, 0, -HALF), ground.offset(0, 0, HALF), 1, 0);

        BlockPos base = ground.above();
        Prefabs.place(s, "ev", base.offset(0, 0, -12), Rotation.NONE);
        Prefabs.place(s, "ev", base.offset(0, 0, 12), Rotation.CLOCKWISE_180);
        Prefabs.place(s, "ev", base.offset(-12, 0, 0), Rotation.COUNTERCLOCKWISE_90);
        Prefabs.place(s, "ev", base.offset(12, 0, 0), Rotation.CLOCKWISE_90);
        Prefabs.place(s, "ciftlik", base.offset(10, 0, 10), Rotation.NONE);
        Prefabs.place(s, "ciftlik", base.offset(-10, 0, -10), Rotation.NONE);
    }

    public static void forest(EditSession s, BlockPos center, int radius) {
        RandomSource random = s.level.getRandom();
        List<BlockPos> trees = new ArrayList<>();
        Block[] flowers = {Blocks.DANDELION, Blocks.POPPY, Blocks.CORNFLOWER};
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int x = center.getX() + dx, z = center.getZ() + dz;
                BlockPos ground = new BlockPos(x, s.surface(x, z), z);
                BlockPos above = ground.above();
                if (!s.level.getBlockState(ground).is(Blocks.GRASS_BLOCK)
                        || !s.level.getBlockState(above).isAir()) continue;
                int roll = random.nextInt(100);
                if (roll < 4) {
                    if (trees.stream().noneMatch(t -> t.closerThan(above, 4.5))) {
                        tree(s, above, random);
                        trees.add(above);
                    }
                } else if (roll < 20) {
                    s.set(above, Blocks.SHORT_GRASS.defaultBlockState());
                } else if (roll < 25) {
                    s.set(above, flowers[random.nextInt(flowers.length)].defaultBlockState());
                }
            }
        }
    }

    private static void tree(EditSession s, BlockPos base, RandomSource random) {
        boolean birch = random.nextInt(3) == 0;
        BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState leaves = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState()
                .setValue(BlockStateProperties.PERSISTENT, true);
        int height = 4 + random.nextInt(3);
        for (int y = height - 2; y <= height + 1; y++) {
            int r = y < height ? 2 : 1;
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    BlockPos pos = base.offset(x, y, z);
                    if (Math.abs(x) + Math.abs(z) < r * 2 && s.level.getBlockState(pos).isAir()) s.set(pos, leaves);
                }
        }
        for (int y = 0; y < height; y++) s.set(base.above(y), log);
    }
}
