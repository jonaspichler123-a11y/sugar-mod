package de.sugar.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SugarClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("sugarclient");
    public static Config config;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sugarclient", "main"));
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sugarclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SugarScreen());
            }
            if (client.player != null && ++ticks % 40 == 0) Members.scan();
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || ClanChat.accept(message.getString()));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) ->
                ClanChat.accept(message.getString()));

        HudElementRegistry.addLast(Identifier.of("sugarclient", "hud"), (ctx, tick) -> Hud.render(ctx));
    }
}
