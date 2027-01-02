package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.resources.ResourceLocation;
import java.util.List;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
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

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "galacticlightsabers")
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

    private static final java.util.WeakHashMap<ServerPlayer,Long> DODGED=new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<ServerPlayer,Integer> DIRECTION=new java.util.WeakHashMap<>();
    static void direction(ServerPlayer p,int direction){DIRECTION.put(p,direction);}
    static boolean perfectDodge(ServerPlayer p){long now=p.level().getGameTime();return DODGED.getOrDefault(p,-100L)+24>now;}
    static void consumeDodge(ServerPlayer p){DODGED.remove(p);}
    private static final java.util.UUID ATTACK_GATE =
            java.util.UUID.fromString("5b06991e-787f-448e-88ad-07d2e7fb97ac");

    @net.minecraftforge.eventbus.api.SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) return;
        patch.getEventListener().addEventListener(
            yesman.epicfight.world.entity.eventlistener.PlayerEventListener.EventType.DODGE_SUCCESS_EVENT,ATTACK_GATE,dodge->{
                var p=dodge.getPlayerPatch().getOriginal();
                if(controls(p)&&LightsaberItem.heldActive(p.getMainHandItem())){
                    DODGED.put(p,p.level().getGameTime());
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("combat.galacticlightsabers.perfect_dodge"),true);
                }
            });
        patch.getEventListener().addEventListener(
                yesman.epicfight.world.entity.eventlistener.PlayerEventListener.EventType.BASIC_ATTACK_EVENT,
                ATTACK_GATE, attack -> {
                    var p = attack.getPlayerPatch().getOriginal();
                    if (!(p.getMainHandItem().getItem() instanceof LightsaberItem)) return;
                    if (BladeBind.active(p)) {
                        BladeBind.press(p);
                        attack.setCanceled(true);
                    } else if (CombatTechnique.active(p) && !CombatTechnique.claimAerialStrike(p)) {
                        attack.setCanceled(true);
                    } else if (SaberGuard.broken(p) || LightsaberItem.inFlight(p.getMainHandItem()) || SaberThrow.active(p)
                            || ForceEffects.restrained(p) || ForcePower.casting(p)
                            || TerasKasi.guarding(p) || p.isUsingItem()) {
                        attack.setCanceled(true);
                    }
                });
    }

    public static List<AnimationAccessor<? extends AttackAnimation>> directionalCombo(PlayerPatch<?> patch,
            List<AnimationAccessor<? extends AttackAnimation>> original){
        if(!(patch.getOriginal() instanceof ServerPlayer p)||!patch.isEpicFightMode()
                ||!LightsaberItem.heldActive(p.getMainHandItem())||!p.onGround()||p.isSprinting())return original;
        int direction=DIRECTION.getOrDefault(p,0);
        if(direction==0)return original;
        CombatForm form=LightsaberItem.effective(p,CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG)));
        var opening=SaberChoreography.directional(form,direction);
        if(opening==null||opening==original.get(0))return original;
        // Never mutate the shared weapon preset. Keep sprint and aerial slots intact.
        var chain=new java.util.ArrayList<>(original);
        int index=original.subList(0,5).indexOf(opening);
        if(index>0)chain.set(index,original.get(0));
        chain.set(0,opening);
        return chain;
    }

    static boolean bladeContact(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        return patch != null && patch.getEntityState().attacking()
                && LightsaberItem.heldActive(player.getMainHandItem())
                && !TerasKasi.selected(player);
    }

    public static boolean controls(Player player) {
        if (!(player.getMainHandItem().getItem() instanceof LightsaberItem)) return false;
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && patch.isEpicFightMode();
    }

    public static void refresh(ServerPlayer player) {
        if (!(player.getMainHandItem().getItem() instanceof LightsaberItem)) return;
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null) {
            var basic = patch.getSkill(yesman.epicfight.skill.SkillSlots.BASIC_ATTACK);
            if (basic != null && basic.getSkill() instanceof yesman.epicfight.skill.BasicAttack)
                basic.getDataManager().setData(yesman.epicfight.skill.SkillDataKeys.COMBO_COUNTER.get(), 0);
            patch.modifyLivingMotionByCurrentItem(false);
        }
    }

    public static void register(WeaponCapabilityPresetRegistryEvent event) {
        event.getTypeEntry().put(new ResourceLocation("galacticlightsabers", "saber"), item -> build(item, false));
        event.getTypeEntry().put(new ResourceLocation("galacticlightsabers", "staff"), item -> build(item, true));
    }

    private static WeaponCapability.Builder build(net.minecraft.world.item.Item item, boolean staff) {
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

        if (item instanceof LightsaberItem saber) {
            builder.swingSound(saber.sounds().swing().get());
            builder.hitSound(saber.sounds().hit().get());
        }

        // Epic Fight reserves the final two entries for sprint and aerial attacks.
        // Equal ground lengths keep the combo index valid across equipment changes.
        builder.newStyleCombo(CapabilityItem.Styles.COMMON, FIST_AUTO1, FIST_AUTO2, FIST_AUTO3, FIST_AUTO2, FIST_AUTO3, FIST_DASH, FIST_AIR_SLASH);
        builder.newStyleCombo(GL_SHII_CHO, SaberChoreography.RIGHT, SaberChoreography.RISING, SaberChoreography.OVERHEAD, LONGSWORD_AUTO2, TACHI_AUTO3, SWORD_DASH, SWORD_AIR_SLASH);
        builder.newStyleCombo(GL_MAKASHI, SaberChoreography.THRUST, SaberChoreography.DIAGONAL, LONGSWORD_LIECHTENAUER_AUTO3, SWORD_AUTO1, SPEAR_ONEHAND_AUTO, SPEAR_DASH, SPEAR_ONEHAND_AIR_SLASH);
        builder.newStyleCombo(GL_SORESU, SaberChoreography.RIPOSTE, LONGSWORD_LIECHTENAUER_AUTO2, SWORD_AUTO3, SWORD_AUTO1, LONGSWORD_LIECHTENAUER_AUTO3, LONGSWORD_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_ATARU, UCHIGATANA_AUTO1, TACHI_AUTO2, UCHIGATANA_AUTO3, TACHI_AUTO1, TACHI_AUTO3, TACHI_DASH, UCHIGATANA_AIR_SLASH);
        builder.newStyleCombo(GL_SHIEN, SaberChoreography.RISING, SaberChoreography.LEFT, TACHI_AUTO3, LONGSWORD_AUTO2, UCHIGATANA_AUTO3, UCHIGATANA_DASH, SWORD_AIR_SLASH);
        builder.newStyleCombo(GL_DJEM_SO, SaberChoreography.OVERHEAD, GREATSWORD_AUTO2, LONGSWORD_AUTO3, TACHI_AUTO2, GREATSWORD_AUTO1, GREATSWORD_DASH, GREATSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_NIMAN, SaberChoreography.DIAGONAL, SaberChoreography.THRUST, LONGSWORD_AUTO3, SWORD_AUTO2, LONGSWORD_LIECHTENAUER_AUTO3, LONGSWORD_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_JUYO, UCHIGATANA_AUTO1, UCHIGATANA_AUTO2, UCHIGATANA_AUTO3, SWORD_AUTO2, TACHI_AUTO3, UCHIGATANA_DASH, UCHIGATANA_AIR_SLASH);
        builder.newStyleCombo(GL_VAAPAD, TACHI_AUTO1, UCHIGATANA_AUTO2, TACHI_AUTO3, UCHIGATANA_AUTO1, UCHIGATANA_AUTO3, TACHI_DASH, LONGSWORD_AIR_SLASH);
        builder.newStyleCombo(GL_JAR_KAI, SaberChoreography.DUAL_CUT, SWORD_DUAL_AUTO2, SWORD_DUAL_AUTO3, DAGGER_DUAL_AUTO3, DAGGER_DUAL_AUTO4, SWORD_DUAL_DASH, SWORD_DUAL_AIR_SLASH);
        builder.newStyleCombo(GL_STAFF, SaberChoreography.STAFF_SWEEP, SPEAR_TWOHAND_AUTO2, TACHI_AUTO3, TACHI_AUTO2, SPEAR_TWOHAND_AUTO1, SPEAR_DASH, SPEAR_TWOHAND_AIR_SLASH);
        builder.newStyleCombo(GL_TERAS_KASI, FIST_AUTO1, FIST_AUTO2, FIST_AUTO3, FIST_AUTO2, FIST_AUTO3, FIST_DASH, FIST_AIR_SLASH);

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
