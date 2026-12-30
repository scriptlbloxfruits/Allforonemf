package net.autohit;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/**
 * The auto-hit logic. Runs 20 times per second on the client.
 *
 * It only attacks when all of these are true:
 *  - the player is in single player (with "Single player" switched on), or the
 *    connected server address is in the allowed list
 *  - AutoHit is switched on with R
 *  - no screen is open (inventory, chat, settings, ...)
 *  - the crosshair is on a living entity that is ticked in the target list
 *  - the attack cooldown bar is at or above the cooldown gate
 *
 * On every other server the mod does nothing at all.
 */
public final class AutoHitController {
    private static boolean allowedHere = false;

    private AutoHitController() {}

    public static boolean isAllowedHere() {
        return allowedHere;
    }

    public static void updateContext(MinecraftClient client) {
        AutoHitConfig config = AutoHitConfig.get();

        if (client.player == null || client.world == null) {
            allowedHere = false;
            return;
        }

        if (client.isInSingleplayer()) {
            allowedHere = config.allowSingleplayer;
            return;
        }

        ServerInfo info = client.getCurrentServerEntry();
        allowedHere = info != null && ServerAllowlist.isAllowed(config, info.address);
    }

    public static void tick(MinecraftClient client) {
        updateContext(client);

        AutoHitConfig config = AutoHitConfig.get();
        if (!config.enabled || !allowedHere) {
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            return;
        }
        if (player.isSpectator() || client.currentScreen != null) {
            return;
        }
        if (config.weaponOnly && !isWeapon(player.getMainHandStack())) {
            return;
        }

        LivingEntity target = findTarget(client, config);
        if (target == null) {
            return;
        }

        float progress = player.getAttackCooldownProgress(0.5F);
        if (progress + 0.001F < config.cooldownGate / 100.0F) {
            return;
        }

        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
    }

    private static LivingEntity findTarget(MinecraftClient client, AutoHitConfig config) {
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) {
            return null;
        }

        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity target)) {
            return null;
        }
        if (target == client.player) {
            return null;
        }
        if (!target.isAlive() || target.isRemoved() || target.isSpectator() || target.isInvulnerable()) {
            return null;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || !player.canSee(target)) {
            return null;
        }

        double reach = player.getEntityInteractionRange() + 1.0;
        if (player.squaredDistanceTo(target) > reach * reach) {
            return null;
        }

        String typeId = Registries.ENTITY_TYPE.getId(target.getType()).toString();
        return config.isTargetEnabled(typeId) ? target : null;
    }

    private static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) {
            return true;
        }
        return stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem;
    }
}
