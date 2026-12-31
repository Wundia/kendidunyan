package com.kendidunyan.mixin;

import com.kendidunyan.KendiDunyan;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin extends Screen {
    @Shadow @Final private WorldCreationUiState uiState;

    private CreateWorldScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void kendidunyan$addButton(CallbackInfo ci) {
        ResourceKey<WorldPreset> key = ResourceKey.create(Registries.WORLD_PRESET, KendiDunyan.id("builder"));
        addRenderableWidget(Button.builder(Component.translatable("generator.kendidunyan.builder"), button -> {
            for (WorldCreationUiState.WorldTypeEntry entry : uiState.getNormalPresetList()) {
                if (entry.preset() != null && entry.preset().is(key)) {
                    uiState.setWorldType(entry);
                    uiState.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    button.setMessage(Component.literal("✔ ").append(
                            Component.translatable("generator.kendidunyan.builder")));
                }
            }
        }).bounds(width / 2 - 105, height - 56, 210, 20).build());
    }
}
