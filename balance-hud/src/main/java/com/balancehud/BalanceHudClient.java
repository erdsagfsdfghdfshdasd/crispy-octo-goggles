package com.balancehud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class BalanceHudClient implements ClientModInitializer {
    public static volatile boolean openNext = false;
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        Config c = Config.get();
        if (c.autoConnect && !c.twitch.isBlank()) TwitchClient.connect(c.twitch);

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of("balancehud", "main"),
                new HudRenderer());

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) ChatHandler.handle(message.getString());
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.balancehud.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("balancehud", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) openNext = true;
            if (openNext && mc.currentScreen == null && mc.player != null) {
                openNext = false;
                mc.setScreen(new BalanceScreen(null));
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            TwitchClient.disconnect();
            Config.get().save();
        });
    }
}
