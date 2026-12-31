package com.kendidunyan.world;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class Prefabs {
    private Prefabs() {}

    public static final List<String> BUILTIN = List.of("ev", "kule", "kopru", "ciftlik");

    public static List<String> names(MinecraftServer server) {
        List<String> names = new ArrayList<>(BUILTIN);
        server.getResourceManager()
                .listResources("structures", id -> id.getPath().endsWith(".nbt"))
                .keySet().stream().map(Identifier::toString).sorted().forEach(names::add);
        return names;
    }

    /** Önizleme kutusu; dosya okunamazsa null. */
    public static BoundingBox bounds(MinecraftServer server, String name, BlockPos base, Rotation rotation) {
        if (BUILTIN.contains(name)) {
            Vec3i half = switch (name) {
                case "ev" -> new Vec3i(3, 6, 3);
                case "kule" -> new Vec3i(3, 13, 3);
                case "kopru" -> new Vec3i(2, 3, 7);
                default -> new Vec3i(4, 1, 4);
            };
            BlockPos a = new BlockPos(-half.getX(), 0, -half.getZ()).rotate(rotation).offset(base);
            BlockPos b = new BlockPos(half.getX(), half.getY(), half.getZ()).rotate(rotation).offset(base);
            return BoundingBox.fromCorners(a, b);
        }
        StructureTemplate template = load(server, name);
        if (template == null) return null;
        StructurePlaceSettings settings = settings(template, rotation);
        return template.getBoundingBox(settings, base.subtract(settings.getRotationPivot()));
    }

    /** base: yapının taban merkezi (zeminin bir üstü). */
    public static boolean place(EditSession s, String name, BlockPos base, Rotation rotation) {
        switch (name) {
            case "ev" -> house(s, base, rotation);
            case "kule" -> tower(s, base, rotation);
            case "kopru" -> bridge(s, base, rotation);
            case "ciftlik" -> farm(s, base, rotation);
            default -> {
                StructureTemplate template = load(s.level.getServer(), name);
                if (template == null) return false;
                StructurePlaceSettings settings = settings(template, rotation);
                BlockPos origin = base.subtract(settings.getRotationPivot());
                BoundingBox box = template.getBoundingBox(settings, origin);
                for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(),
                        box.maxX(), box.maxY(), box.maxZ())) {
                    s.remember(pos);
                }
                return template.placeInWorld(s.level, origin, origin, settings, s.level.getRandom(),
                        Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    private static StructurePlaceSettings settings(StructureTemplate template, Rotation rotation) {
        Vec3i size = template.getSize();
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setRotationPivot(new BlockPos(size.getX() / 2, 0, size.getZ() / 2));
    }

    private static StructureTemplate load(MinecraftServer server, String name) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) return null;
        var resource = server.getResourceManager().getResource(id);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open()) {
            CompoundTag tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            var constructor = StructureTemplate.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            StructureTemplate template = constructor.newInstance();
            template.load(server.registryAccess().lookupOrThrow(Registries.BLOCK), tag);
            return template;
        } catch (IOException | ReflectiveOperationException e) {
            return null;
        }
    }

    private static void put(EditSession s, BlockPos base, Rotation r, int x, int y, int z, BlockState state) {
        s.set(new BlockPos(x, y, z).rotate(r).offset(base), state.rotate(r));
    }

    private static void box(EditSession s, BlockPos base, Rotation r, int x1, int y1, int z1,
                            int x2, int y2, int z2, Block block) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) put(s, base, r, x, y, z, block.defaultBlockState());
    }

    private static void house(EditSession s, BlockPos base, Rotation r) {
        box(s, base, r, -3, -1, -3, 3, -1, 3, Blocks.COBBLESTONE);
        box(s, base, r, -3, 0, -3, 3, 3, 3, Blocks.OAK_PLANKS);
        box(s, base, r, -2, 0, -2, 2, 3, 2, Blocks.AIR);
        for (int x : new int[]{-3, 3})
            for (int z : new int[]{-3, 3}) box(s, base, r, x, 0, z, x, 3, z, Blocks.OAK_LOG);
        for (int i = 0; i < 3; i++) box(s, base, r, -3 + i, 4 + i, -3 + i, 3 - i, 4 + i, 3 - i, Blocks.SPRUCE_PLANKS);
        put(s, base, r, -3, 1, 0, Blocks.GLASS.defaultBlockState());
        put(s, base, r, 3, 1, 0, Blocks.GLASS.defaultBlockState());
        put(s, base, r, 0, 1, -3, Blocks.GLASS.defaultBlockState());
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        put(s, base, r, 0, 0, 3, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(s, base, r, 0, 1, 3, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        put(s, base, r, -2, 0, -2, Blocks.TORCH.defaultBlockState());
    }

    private static void tower(EditSession s, BlockPos base, Rotation r) {
        box(s, base, r, -2, -1, -2, 2, -1, 2, Blocks.COBBLESTONE);
        box(s, base, r, -2, 0, -2, 2, 11, 2, Blocks.STONE_BRICKS);
        box(s, base, r, -1, 0, -1, 1, 11, 1, Blocks.AIR);
        box(s, base, r, -3, 12, -3, 3, 12, 3, Blocks.STONE_BRICKS);
        for (int x = -3; x <= 3; x += 2)
            for (int z = -3; z <= 3; z += 2)
                if (Math.abs(x) == 3 || Math.abs(z) == 3) put(s, base, r, x, 13, z, Blocks.STONE_BRICKS.defaultBlockState());
        box(s, base, r, 0, 0, 2, 0, 1, 2, Blocks.AIR);
        BlockState ladder = Blocks.LADDER.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        for (int y = 0; y <= 12; y++) put(s, base, r, 0, y, -1, ladder);
    }

    private static void bridge(EditSession s, BlockPos base, Rotation r) {
        BlockState fence = Blocks.OAK_FENCE.defaultBlockState()
                .setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true);
        for (int z = -7; z <= 7; z++) {
            int y = Math.abs(z) <= 2 ? 2 : Math.abs(z) <= 4 ? 1 : 0;
            box(s, base, r, -2, y, z, 2, y, z, Blocks.OAK_PLANKS);
            put(s, base, r, -2, y + 1, z, fence);
            put(s, base, r, 2, y + 1, z, fence);
        }
    }

    private static void farm(EditSession s, BlockPos base, Rotation r) {
        box(s, base, r, -4, -1, -4, 4, -1, 4, Blocks.OAK_LOG);
        BlockState soil = Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7);
        BlockState wheat = Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x == 0) {
                    put(s, base, r, x, -1, z, Blocks.WATER.defaultBlockState());
                } else {
                    put(s, base, r, x, -1, z, soil);
                    put(s, base, r, x, 0, z, wheat);
                }
            }
        }
    }
}
