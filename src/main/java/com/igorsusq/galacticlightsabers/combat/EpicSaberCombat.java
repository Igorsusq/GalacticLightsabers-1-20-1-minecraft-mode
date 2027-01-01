package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.forgeevent.WeaponCapabilityPresetRegistryEvent;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.Style;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

import static yesman.epicfight.gameasset.Animations.*;
import static com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.FormStyle.*;

public final class EpicSaberCombat {
    private EpicSaberCombat() {}

    public enum FormStyle implements Style {
        GL_SHII_CHO,
        GL_MAKASHI,
        GL_SORESU,
        GL_ATARU,
        GL_SHIEN,
        GL_DJEM_SO,
        GL_NIMAN,
        GL_JUYO,
        GL_VAAPAD,
        GL_JAR_KAI,
        GL_STAFF,
        GL_TERAS_KASI;

        private final int id = Style.ENUM_MANAGER.assign(this);
        public int universalOrdinal() { return id; }
        public boolean canUseOffhand() { return this != GL_STAFF; }
    }

    public static boolean controls(Player player) {
        if (!(player.getMainHandItem().getItem() instanceof LightsaberItem)) return false;
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && patch.isEpicFightMode();
    }

    public static void refresh(ServerPlayer player) {
        if (!(player.getMainHandItem().getItem() instanceof LightsaberItem)) return;
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null) patch.modifyLivingMotionByCurrentItem(false);
    }

    public static void register(WeaponCapabilityPresetRegistryEvent event) {
        event.getTypeEntry().put(new ResourceLocation("galacticlightsabers", "saber"), item -> build(false));
        event.getTypeEntry().put(new ResourceLocation("galacticlightsabers", "staff"), item -> build(true));
    }

    private static WeaponCapability.Builder build(boolean staff) {
        var builder = WeaponCapability.builder()
            .category(staff ? CapabilityItem.WeaponCategories.SPEAR : CapabilityItem.WeaponCategories.SWORD)
            .collider(staff ? ColliderPreset.SPEAR : ColliderPreset.SWORD)
            .canBePlacedOffhand(!staff)
            .canLeadFromOffhand(!staff)
            .weaponCombinationPredicator(patch -> !staff && LightsaberItem.dual(patch.getOriginal()))
            .styleProvider(patch -> {
                var entity = patch.getOriginal();
                if (!LightsaberItem.heldActive(entity.getMainHandItem())) return CapabilityItem.Styles.COMMON;
                var selected = CombatForm.fromName(entity.getPersistentData().getString(CombatForm.TAG));
                return FormStyle.valueOf("GL_" + LightsaberItem.effective(entity, selected).name());
            });

        // Epic Fight reserves the final two entries for sprint and aerial attacks.
        // Equal ground lengths keep the combo index valid across equipment changes.
        builder.newStyleCombo(CapabilityItem.Styles.COMMON, FIST_AUTO1, FIST_AUTO2, FIST_AUTO3, FIST_DASH, FIST_AIR_SLASH);
        builder.newStyleCombo(GL_SHII_CHO, SWORD_AUTO1, SWORD_AUTO2, SWORD_AUTO3, SWORD_DASH, SWORD_AIR_SLASH);
        builder.newStyleCombo(GL_MAKASHI, SPEAR_ONEHAND_AUTO, SWORD_AUTO2, LONGSWORD_LIECHTENAUER_AUTO3, SPEAR_DASH, SPEAR_ONEHAND_AIR_SLASH);
        builder.newStyleCombo(GL_SORESU, LONGSWORD_LIECHTENAUER_AUTO1, LONGSWORD_LIECHTENAUER_AUTO2, SWORD_AUTO3, LONGSWORD_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_ATARU, UCHIGATANA_AUTO1, TACHI_AUTO2, UCHIGATANA_AUTO3, TACHI_DASH, UCHIGATANA_AIR_SLASH);
        builder.newStyleCombo(GL_SHIEN, TACHI_AUTO1, SWORD_AUTO2, TACHI_AUTO3, UCHIGATANA_DASH, SWORD_AIR_SLASH);
        builder.newStyleCombo(GL_DJEM_SO, GREATSWORD_AUTO1, GREATSWORD_AUTO2, LONGSWORD_AUTO3, GREATSWORD_DASH, GREATSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_NIMAN, LONGSWORD_AUTO1, LONGSWORD_AUTO2, LONGSWORD_AUTO3, LONGSWORD_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_JUYO, UCHIGATANA_AUTO1, UCHIGATANA_AUTO2, UCHIGATANA_AUTO3, UCHIGATANA_DASH, UCHIGATANA_AIR_SLASH);
        builder.newStyleCombo(GL_VAAPAD, TACHI_AUTO1, UCHIGATANA_AUTO2, TACHI_AUTO3, TACHI_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_JAR_KAI, SWORD_DUAL_AUTO1, SWORD_DUAL_AUTO2, SWORD_DUAL_AUTO3, SWORD_DUAL_DASH, SWORD_DUAL_AIR_SLASH);
        builder.newStyleCombo(GL_STAFF, SPEAR_TWOHAND_AUTO1, SPEAR_TWOHAND_AUTO2, TACHI_AUTO3, SPEAR_DASH, SPEAR_TWOHAND_AIR_SLASH);
        builder.newStyleCombo(GL_TERAS_KASI, FIST_AUTO1, FIST_AUTO2, FIST_AUTO3, FIST_DASH, FIST_AIR_SLASH);

        for (var style : FormStyle.values()) {
            if (style == GL_TERAS_KASI) continue;
            builder.livingMotionModifier(style, LivingMotions.BLOCK, switch (style) {
                case GL_JAR_KAI -> SWORD_DUAL_GUARD;
                case GL_STAFF -> SPEAR_GUARD;
                case GL_SORESU, GL_DJEM_SO, GL_NIMAN -> LONGSWORD_GUARD;
                default -> SWORD_GUARD;
            });
            var hold = switch (style) {
                case GL_JAR_KAI -> BIPED_HOLD_DUAL_WEAPON;
                case GL_STAFF -> BIPED_HOLD_SPEAR;
                case GL_SORESU, GL_NIMAN -> BIPED_HOLD_LONGSWORD;
                case GL_DJEM_SO -> BIPED_HOLD_GREATSWORD;
                case GL_JUYO, GL_VAAPAD, GL_ATARU -> BIPED_HOLD_UCHIGATANA;
                default -> null;
            };
            if (hold != null) {
                builder.livingMotionModifier(style, LivingMotions.IDLE, hold);
                builder.livingMotionModifier(style, LivingMotions.WALK, hold);
            }
        }
        builder.livingMotionModifier(GL_JAR_KAI, LivingMotions.RUN, BIPED_RUN_DUAL);
        builder.livingMotionModifier(GL_STAFF, LivingMotions.RUN, BIPED_RUN_SPEAR);
        return builder;
    }
}
