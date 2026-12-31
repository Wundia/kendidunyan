package com.kendidunyan;

import com.kendidunyan.world.EditorManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class WorldEditorItem extends Item {
    public WorldEditorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            EditorManager.apply(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }
}
