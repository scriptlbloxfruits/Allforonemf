package net.autohit;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Draws the small ON / OFF indicator in the top-left corner of the screen. */
public final class AutoHitHud {
    private AutoHitHud() {}

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.of(AutoHitMod.MOD_ID, "indicator"),
                (context, tickCounter) -> render(context));
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) {
            return;
        }

        AutoHitController.updateContext(client);
        AutoHitConfig config = AutoHitConfig.get();

        String text;
        int color;
        if (!AutoHitController.isAllowedHere()) {
            text = "AUTOHIT  OFF - server not allowed";
            color = 0xFFFF6B6B;
        } else if (config.enabled) {
            text = "AUTOHIT  ON";
            color = 0xFFB6F36B;
        } else {
            text = "AUTOHIT  OFF";
            color = 0xFFB0B0B0;
        }

        int x = 6;
        int y = 6;
        int width = client.textRenderer.getWidth(text);
        context.fill(x - 3, y - 3, x + width + 3, y + 10, 0x99000000);
        context.drawText(client.textRenderer, text, x, y, color, true);
    }
}
