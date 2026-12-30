package net.autohit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Entry point.
 * R toggles AutoHit (only on allowed servers and in single player).
 * Right Shift opens the settings screen. Both are normal Minecraft key
 * bindings, so a physical keyboard works, and can be changed in Options > Controls.
 */
public class AutoHitMod implements ClientModInitializer {
    public static final String MOD_ID = "autohit";

    private static KeyBinding toggleKey;
    private static KeyBinding settingsKey;

    @Override
    public void onInitializeClient() {
        AutoHitConfig.get();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autohit.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autohit.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(AutoHitMod::onTick);
        AutoHitHud.register();
    }

    private static void onTick(MinecraftClient client) {
        AutoHitConfig config = AutoHitConfig.get();

        while (toggleKey.wasPressed()) {
            if (client.player == null) {
                continue;
            }
            if (!AutoHitController.isAllowedHere()) {
                client.player.sendMessage(Text.translatable("autohit.message.blocked"), true);
                continue;
            }
            config.enabled = !config.enabled;
            config.save();
            client.player.sendMessage(Text.translatable(config.enabled ? "autohit.message.on" : "autohit.message.off"), true);
        }

        while (settingsKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new AutoHitSettingsScreen(null));
            }
        }

        AutoHitController.tick(client);
    }
}
