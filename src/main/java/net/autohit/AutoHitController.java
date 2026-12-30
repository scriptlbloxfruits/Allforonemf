package net.autohit;

import net.autohit.mixin.MinecraftClientAccessor;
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
import net.minecraft.util.Util;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Random;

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

    private static final Random RANDOM = new Random();
    private static LivingEntity trackedTarget;
    private static long targetSince;
    private static long reactionDelay;
    private static long nextAttackAfter;
    private static float gateJitter;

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
            trackedTarget = null;
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            return;
        }
        if (player.isSpectator() || client.currentScreen != null) {
            trackedTarget = null;
            return;
        }
        if (config.weaponOnly && !isWeapon(player.getMainHandStack())) {
            return;
        }

        LivingEntity target = findTarget(client, config);
        if (target == null) {
            trackedTarget = null;
            return;
        }

        long now = Util.getMeasuringTimeMs();
        if (target != trackedTarget) {
            trackedTarget = target;
            targetSince = now;
            reactionDelay = nextReactionDelay(config);
            gateJitter = nextGateJitter(config);
        }
        if (now - targetSince < reactionDelay) {
            return;
        }

        float progress = player.getAttackCooldownProgress(0.5F);
        if (progress + 0.001F < config.cooldownGate / 100.0F + gateJitter) {
            return;
        }

        if (now < nextAttackAfter) {
            return;
        }

        if (rollMiss(config)) {
            // A human miss: no attack this time, then a short pause before aiming again.
            nextAttackAfter = now + (long) Math.max(60.0, gaussian(200.0, 60.0));
            trackedTarget = null;
            return;
        }

        // Do what a left click does: vanilla checks the crosshair and attacks.
        ((MinecraftClientAccessor) client).autohit$doAttack();
        gateJitter = nextGateJitter(config);
    }

    private static double gaussian(double mean, double stdDev) {
        return mean + RANDOM.nextGaussian() * stdDev;
    }

    /** 0 at humanizer 100, 1 at humanizer 0. */
    private static double humanFactor(AutoHitConfig config) {
        return (100 - config.humanize) / 100.0;
    }

    /** Small gaussian reaction delay before the first hit on a new target. */
    private static long nextReactionDelay(AutoHitConfig config) {
        double f = humanFactor(config);
        if (f <= 0.0) {
            return 0;
        }
        double ms = gaussian(90.0 * f, 35.0 * f);
        return (long) Math.max(0.0, Math.min(450.0, ms));
    }

    /** Small gaussian jitter on the cooldown gate so hits never land on the exact same tick. */
    private static float nextGateJitter(AutoHitConfig config) {
        double f = humanFactor(config);
        if (f <= 0.0) {
            return 0.0F;
        }
        return (float) (RANDOM.nextGaussian() * 0.03 * f);
    }

    /** Miss chance: 0 at humanizer 100, 2 in 10 at 50, 4 in 10 at 0. */
    private static boolean rollMiss(AutoHitConfig config) {
        double missChance = (100 - config.humanize) * 0.004;
        return missChance > 0.0 && RANDOM.nextDouble() < missChance;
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
