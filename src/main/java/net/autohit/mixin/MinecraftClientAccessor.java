package net.autohit.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes Minecraft's own left-click action (doAttack) so the mod can run
 * the same code a real left click runs, instead of attacking by hand.
 */
@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Invoker("doAttack")
    boolean autohit$doAttack();
}
