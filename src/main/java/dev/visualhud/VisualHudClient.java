
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VisualHudClient implements ClientModInitializer {
    public static final Logger LOGGER =
            LoggerFactory.getLogger("Visual HUD");

    private static KeyBinding openMenu;

    @Override
    public void onInitializeClient() {
        Config.load();
        Draw.updateTheme();

        openMenu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.visualhud.menu",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_RIGHT_SHIFT,
                        "key.categories.visualhud"
                )
        );

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            TargetTracker.tick(mc);

            while (openMenu.wasPressed()) {
                if (mc.currentScreen == null) {
                    mc.setScreen(new ConfigScreen(null));
                }
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();

            if (mc.player == null || mc.options.hudHidden) {
                return;
            }

            HealthHud.render(ctx, mc);
            TargetHud.render(ctx, mc);
            InventoryHud.render(ctx, mc);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(WorldVisuals::render);

        AttackEntityCallback.EVENT.register(
                (player, world, hand, entity, hitResult) -> {
                    if (world.isClient
                            && player == MinecraftClient.getInstance().player) {
                        TargetTracker.hitId = entity.getId();
                        TargetTracker.hitTimeMs = System.currentTimeMillis();
                    }

                    return ActionResult.PASS;
                }
        );
    }
}
