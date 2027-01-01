package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

import java.util.WeakHashMap;
import static yesman.epicfight.gameasset.Animations.*;
import static com.igorsusq.galacticlightsabers.combat.TechniqueRules.*;

final class SaberSpecials {
    private static final WeakHashMap<ServerPlayer, Long> READY = new WeakHashMap<>();

    private SaberSpecials() {}

    static ServerPlayerPatch available(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null || !patch.isEpicFightMode()) return null;
        var state = patch.getEntityState();
        return state.canUseSkill() && !state.attacking() && !state.hurt() && !state.knockDown()
                && !state.inaction() && !TerasKasi.guarding(player) ? patch : null;
    }

    // Only the intent crosses the network. The server chooses the move and owns its cost.
    static void strike(ServerPlayer player, CombatForm form) {
        if (!LightsaberItem.heldActive(player.getMainHandItem()) || player.isUsingItem()
                || player.isFallFlying() || player.isInWaterOrBubble() || !player.onGround()
                || CombatTechnique.active(player) || SaberThrow.active(player)) return;
        var patch = available(player);
        if (patch == null) return;
        long now = player.level().getGameTime();
        long remaining = READY.getOrDefault(player, 0L) - now;
        boolean dodge = EpicSaberCombat.perfectDodge(player) && form != CombatForm.TERAS_KASI;
        if (remaining > 0 && !dodge) {
            player.displayClientMessage(Component.translatable("combat.galacticlightsabers.recovery", (remaining+19)/20), true);
            return;
        }
        boolean counter = (SaberGuard.canRiposte(player, now)||dodge) && form != CombatForm.TERAS_KASI;
        int cost = specialCost(form, counter);
        if (!SaberGuard.spendTechnique(player, cost)) {
            player.displayClientMessage(Component.translatable("combat.galacticlightsabers.need_energy", cost), true);
            return;
        }
        READY.put(player, now + specialCooldown(form, counter));
        if(counter)EpicSaberCombat.consumeDodge(player);
        boolean landing = !counter && form == CombatForm.ATARU && CombatTechnique.claimLanding(player);
        var move = switch (form) {
            case SHII_CHO -> SWEEPING_EDGE;
            case MAKASHI -> HEARTPIERCER;
            case SORESU -> GRASPING_SPIRAL_SECOND;
            case ATARU -> landing ? THE_GUILLOTINE : UCHIGATANA_DASH;
            case SHIEN -> RUSHING_TEMPO2;
            case DJEM_SO -> THE_GUILLOTINE;
            case NIMAN -> RUSHING_TEMPO1;
            case JUYO -> RUSHING_TEMPO3;
            case VAAPAD -> BATTOJUTSU;
            case JAR_KAI -> DANCING_EDGE;
            case STAFF -> STEEL_WHIRLWIND;
            case TERAS_KASI -> RELENTLESS_COMBO;
        };
        // Epic Fight resolves every phase against real colliders. Never call Player.attack here.
        patch.playAnimationSynchronized(counter ? SHARP_STAB : move, 0.0F);
        if (counter) player.displayClientMessage(Component.translatable("combat.galacticlightsabers.riposte"), true);
    }

    static void evade(ServerPlayerPatch patch, int kind) {
        var animation = switch (kind) {
            case LEFT -> BIPED_STEP_LEFT;
            case RIGHT -> BIPED_STEP_RIGHT;
            case BACK -> BIPED_ROLL_BACKWARD;
            case FORWARD -> BIPED_ROLL_FORWARD;
            case FEINT -> BIPED_STEP_BACKWARD;
            case LEAP, FLIP -> BIPED_PHANTOM_ASCENT_FORWARD;
            default -> throw new IllegalArgumentException("Invalid evade " + kind);
        };
        patch.playAnimationSynchronized(animation, 0.0F);
    }
}
