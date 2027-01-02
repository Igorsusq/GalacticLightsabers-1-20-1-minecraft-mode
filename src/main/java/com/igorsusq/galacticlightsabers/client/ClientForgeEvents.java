package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import com.igorsusq.galacticlightsabers.combat.SaberGuard;
import com.igorsusq.galacticlightsabers.combat.CombatForm;
import java.util.WeakHashMap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.world.entity.LivingEntity;
import com.igorsusq.galacticlightsabers.entity.FactionCombatant;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    // Use the same posed arms and item layer in both Epic modes when carrying a rifle.
    @SubscribeEvent
    public static void blasterRenderer(yesman.epicfight.api.client.forgeevent.RenderEpicFightPlayerEvent event){
        var patch=event.getPlayerPatch();
        if(patch.getOriginal().getMainHandItem().getItem() instanceof com.igorsusq.galacticlightsabers.item.BlasterItem
                &&!patch.getEntityState().inaction())event.setShouldRender(false);
    }
    private static int lastDirection=-1;
    private static final com.igorsusq.galacticlightsabers.combat.TechniqueRules.EvadeInput EVADE_INPUT =
            new com.igorsusq.galacticlightsabers.combat.TechniqueRules.EvadeInput();
    private static boolean down(Minecraft mc,net.minecraft.client.KeyMapping mapping){
        var key=mapping.getKey();
        return mapping.isDown()||(key.getType()==com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                &&key.getValue()>=0&&com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(),key.getValue()));
    }
    private static final Map<LivingEntity,Long> BINDS=new WeakHashMap<>();
    public static void bind(int id,boolean held){
        var level=Minecraft.getInstance().level;
        if(level==null||!(level.getEntity(id) instanceof LivingEntity entity))return;
        if(held)BINDS.put(entity,level.getGameTime());else BINDS.remove(entity);
    }
    private static boolean bound(LivingEntity e){
        Long since=BINDS.get(e);
        if(since==null)return false;
        long age=e.level().getGameTime()-since;
        if(age<0||age>=18||!e.isAlive()||!LightsaberItem.heldActive(e.getMainHandItem())){
            BINDS.remove(e);return false;
        }
        return true;
    }
    public static void wound(int victim,int source){
        var level=Minecraft.getInstance().level;
        if(level==null||!(level.getEntity(victim) instanceof LivingEntity e)||!(level.getEntity(source) instanceof LivingEntity other))return;
        CombatPose pose=e instanceof AbstractClientPlayer player?pose(player):trainerPose(e);
        if(pose==null)return;
        double yaw=Math.toRadians(e.yBodyRot);
        double lateral=(other.getX()-e.getX())*Math.cos(yaw)+(other.getZ()-e.getZ())*Math.sin(yaw);
        pose.wound((float)lateral*(e.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1));
    }
    private static final Map<UUID, HumSound> HUMS = new HashMap<>();

    private static final class TrainerState {
        int event;
        float oldWeight, weight, oldPush, push;
        final CombatPose pose = new CombatPose();
        TrainerState(int event) { this.event = event; }
    }
    private static final Map<LivingEntity, TrainerState> TRAINERS = new WeakHashMap<>();
    private static final Map<LivingEntity,Boolean> IMPACTS=new WeakHashMap<>();

    static CombatPose trainerPose(LivingEntity trainer) {
        var state = TRAINERS.get(trainer);
        return state == null ? null : state.pose;
    }
    static float trainerWeight(LivingEntity trainer, float partial) {
        var state = TRAINERS.get(trainer);
        return state == null ? 0 : CombatPose.smooth(state.oldWeight + partial*(state.weight-state.oldWeight));
    }

    static float trainerPush(LivingEntity trainer,float partial){
        var state=TRAINERS.get(trainer);
        return state==null?0:CombatPose.smooth(state.oldPush+(state.push-state.oldPush)*partial);
    }

    private static void animateTrainer(LivingEntity trainer, boolean active) {
        FactionCombatant npc=(FactionCombatant)trainer;
        var state = TRAINERS.get(trainer);
        int event = npc.attackEvent();
        if (state == null) {
            if (!active) return;
            state = new TrainerState(npc.strike()>0?event-16:event);
            TRAINERS.put(trainer, state);
        }
        state.oldWeight = state.weight;
        state.oldPush=state.push;
        state.push=Math.max(0,Math.min(1,state.push+(npc.pushing()?.25F:-.25F)));
        state.weight = Math.max(0, Math.min(1, state.weight+(active ? .25F : -.25F)));
        if (!active && state.weight == 0 && state.oldWeight == 0) {
            TRAINERS.remove(trainer);
            return;
        }

        int cut = 0;
        if (state.event != event) {
            cut = npc.strike() == 0 ? -1 : npc.strike();
            state.event = event;

        }
        state.pose.setForm(npc.combatForm());
        state.pose.setStaff(LightsaberItem.staff(trainer.getMainHandItem()));
        state.pose.setDual(npc.combatForm()==CombatForm.JAR_KAI&&LightsaberItem.dual(trainer)&&state.push==0);
        state.pose.bind(bound(trainer));
        applyImpact(trainer,state.pose);
        state.pose.tick(active && SaberGuard.raised(trainer), -1,
                state.push==0 && trainer.getOffhandItem().isEmpty(), active ? cut : (state.oldWeight == 1F ? -1 : 0));
        if(active&&cut>0)state.pose.synchronizeStrikeAge(npc.strikeAge());
    }

    /** Called on the client thread by the server's guard-impact packet. */
    public static void guardImpact(LivingEntity entity, boolean parry) {
        if(entity instanceof AbstractClientPlayer||entity instanceof FactionCombatant)
            IMPACTS.merge(entity,parry,(first,second)->first||second);
    }
    private static void applyImpact(LivingEntity entity,CombatPose pose){
        Boolean parry=IMPACTS.remove(entity);
        if(parry!=null)pose.guardImpact(parry);
    }

    private record Cue(CombatForm form, int cut) {}
    private static final Map<AbstractClientPlayer,Cue> CUES = new WeakHashMap<>();
    public static void strike(int id, CombatForm form, int cut) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(id) instanceof AbstractClientPlayer player)
            CUES.put(player, new Cue(form,cut));
    }

    @SubscribeEvent
    public static void menuButtons(net.minecraftforge.client.event.ScreenEvent.Init.Post event) {
        MenuPlaylist.buttons(event);
    }

    @SubscribeEvent
    public static void menuRender(net.minecraftforge.client.event.ScreenEvent.Render.Post event) {
        MenuPlaylist.render(event);
    }

    @SubscribeEvent
    public static void attack(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isSpectator() || mc.hitResult == null
                || (!LightsaberItem.heldActive(player.getMainHandItem())&&!com.igorsusq.galacticlightsabers.combat.TerasKasi.selected(player))) return;
        if(bound(player)){
            event.setSwingHand(false);event.setCanceled(true);ModNetwork.requestStrike(-1);return;
        }
        if (com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.controls(player)) return;
        var assisted = com.igorsusq.galacticlightsabers.combat.CombatTargeting.pick(player,
                com.igorsusq.galacticlightsabers.combat.TerasKasi.selected(player)&&!LightsaberItem.heldActive(player.getMainHandItem())?2.45:player.isCreative()?5:3.5,.42,target->true);
        if (assisted == null && mc.hitResult.getType() == HitResult.Type.BLOCK) return; // still mine blocks
        if (assisted == null && mc.hitResult instanceof EntityHitResult hit && !(hit.getEntity() instanceof LivingEntity)) return;
        int target = assisted == null ? -1 : assisted.getEntity().getId();
        event.setSwingHand(false);
        event.setCanceled(true);
        ModNetwork.requestStrike(target);
    }

    private record Held(int slot, Object blade, CombatPose pose) {}
    private static final Map<AbstractClientPlayer, Held> POSES = new WeakHashMap<>();

    static CombatPose pose(AbstractClientPlayer player) {
        Held held = POSES.get(player);
        return held == null ? null : held.pose();
    }

    private static void animate(AbstractClientPlayer player, boolean active) {
        if (com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.controls(player)) active = false;
        Cue cue = CUES.remove(player);

        boolean guarding = active && (SaberGuard.raised(player)||com.igorsusq.galacticlightsabers.combat.TerasKasi.clientGuarding(player));
        if (!active || (player.isUsingItem() && !guarding) || player.isSwimming() || player.isFallFlying()) {
            POSES.remove(player);
        } else {
            int slot = player.getInventory().selected;
            var blade = player.getMainHandItem().getItem();
            Held held = POSES.get(player);
            if (held == null || held.slot() != slot || held.blade() != blade) {
                held = new Held(slot, blade, new CombatPose());
                POSES.put(player, held);
            }
            held.pose().setForm(cue == null ? LightsaberItem.effective(player,CombatForm.fromName(player.getPersistentData().getString(CombatForm.TAG))) : cue.form());
            held.pose().setStaff(LightsaberItem.staff(player.getMainHandItem()));
            held.pose().setDual(LightsaberItem.dual(player)&&LightsaberItem.effective(player,CombatForm.fromName(player.getPersistentData().getString(CombatForm.TAG)))==CombatForm.JAR_KAI);
            held.pose().bind(bound(player));
            applyImpact(player,held.pose());
            held.pose().tick(guarding, -1, !ForceClient.active(player) && player.getOffhandItem().isEmpty(), cue == null ? 0 : cue.cut());
        }
        if (ClientModEvents.animationsEnabled) SaberAnimations.update(player, pose(player));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        MenuPlaylist.tick(minecraft);
        ForceClient.tick(minecraft);
        KasiClient.tick(minecraft);
        BladeMotionSound.update(minecraft);

        while(ClientModEvents.TRAIL.consumeClick()){
            if(minecraft.player!=null&&minecraft.level!=null&&minecraft.screen==null&&!minecraft.isPaused()){
                var style=TrailSettings.cycle();
                minecraft.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "visual.galacticlightsabers.trail",
                        net.minecraft.network.chat.Component.translatable("visual.galacticlightsabers.trail."+style.name().toLowerCase(java.util.Locale.ROOT))),true);
            }
        }
        if (minecraft.player == null || minecraft.level == null) {
            HUMS.values().forEach(minecraft.getSoundManager()::stop);
            HUMS.clear();SaberAudio.clear();
            POSES.clear();
            CUES.clear();
            TRAINERS.clear();
            SaberHolster.clear();
            NpcClothLayer.clear();
            TechniqueClient.clear();
            lastDirection=-1;
            EVADE_INPUT.reset();
            IMPACTS.clear();BINDS.clear();
            BladeLights.update(null, java.util.List.of());
            return;
        }

        if (minecraft.isPaused()) {
            while(ClientModEvents.SPECIAL.consumeClick()){}
            while(ClientModEvents.EVADE.consumeClick()){}
            while(ClientModEvents.FLIP.consumeClick()){}
            EVADE_INPUT.suppress(down(minecraft,ClientModEvents.EVADE));return;
        }
        if(bound(minecraft.player)&&minecraft.screen==null){
            long age=minecraft.level.getGameTime()-BINDS.get(minecraft.player);
            if(age==2)minecraft.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "combat.galacticlightsabers.bind",minecraft.options.keyAttack.getTranslatedKeyMessage()),true);
        }
        var keys=minecraft.options;
        int direction=minecraft.screen!=null||!minecraft.isWindowActive()?0:
            down(minecraft,keys.keyLeft)?1:down(minecraft,keys.keyRight)?2:down(minecraft,keys.keyUp)?3:down(minecraft,keys.keyDown)?4:0;
        if(direction!=lastDirection){lastDirection=direction;ModNetwork.technique(10+direction);}
        while(ClientModEvents.SPECIAL.consumeClick()) {
            if(minecraft.screen==null && minecraft.isWindowActive() && !bound(minecraft.player)
                    && com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.controls(minecraft.player))
                ModNetwork.technique(com.igorsusq.galacticlightsabers.combat.TechniqueRules.SPECIAL);
        }
        while(ClientModEvents.FEINT.consumeClick())if(minecraft.screen==null)ModNetwork.technique(com.igorsusq.galacticlightsabers.combat.TechniqueRules.FEINT);
        boolean evadeClick=false;
        while(ClientModEvents.EVADE.consumeClick())evadeClick=true;
        if(minecraft.screen!=null||!minecraft.isWindowActive()){
            // Discard input while typing or while the window has lost focus.
            EVADE_INPUT.suppress(down(minecraft,ClientModEvents.EVADE));
        }else{
            var opt=minecraft.options;
            var form=LightsaberItem.effective(minecraft.player,CombatForm.fromName(minecraft.player.getPersistentData().getString(CombatForm.TAG)));
            int kind=EVADE_INPUT.tick(down(minecraft,ClientModEvents.EVADE),evadeClick,
                    down(minecraft,opt.keyLeft),down(minecraft,opt.keyRight),down(minecraft,opt.keyUp),form==CombatForm.ATARU);
            if(kind!=0)ModNetwork.technique(kind);
        }
        while(ClientModEvents.FLIP.consumeClick())if(minecraft.screen==null&&minecraft.isWindowActive())
            ModNetwork.technique(com.igorsusq.galacticlightsabers.combat.TechniqueRules.FLIP);
        while(ClientModEvents.OFFHAND.consumeClick())if(minecraft.screen==null)ModNetwork.technique(com.igorsusq.galacticlightsabers.combat.TechniqueRules.OFFHAND);
        while (ClientModEvents.OPEN_COMBAT_FORMS.consumeClick()) {
            if (minecraft.screen == null) minecraft.setScreen(new CombatFormScreen(CombatForm.fromName(minecraft.player.getPersistentData().getString(CombatForm.TAG))));
        }
        while (ClientModEvents.TOGGLE_LIGHTSABER.consumeClick()) {
            if (minecraft.screen == null && minecraft.player.getMainHandItem().getItem() instanceof LightsaberItem)
                ModNetwork.sendToggle(net.minecraft.client.gui.screens.Screen.hasShiftDown());
        }

        var manager = minecraft.getSoundManager();
        HUMS.entrySet().removeIf(entry -> {
            var hum = entry.getValue();
            if (hum.isStopped() || !manager.isActive(hum) || hum.gone(minecraft.level)) {
                manager.stop(hum);
                return true;
            }
            return false;
        });
        var wielders = new ArrayList<LivingEntity>(minecraft.level.players());
        for (var entity : minecraft.level.entitiesForRendering())
            if (entity instanceof LivingEntity trainer && trainer instanceof FactionCombatant && !trainer.isRemoved()) wielders.add(trainer);
        for (var player : wielders) {
            SaberAudio.update(minecraft,player);
            SaberHolster.tick(player);
            NpcClothLayer.tick(player);
            var stack = player.getMainHandItem();
            boolean active = player.isAlive() && !player.isSpectator()
                    && stack.getItem() instanceof LightsaberItem && LightsaberItem.heldActive(stack);
            if (player instanceof AbstractClientPlayer client) animate(client, active||com.igorsusq.galacticlightsabers.combat.TerasKasi.selected(client));
            else if (player instanceof FactionCombatant) animateTrainer(player, active);
            if(player instanceof AbstractClientPlayer client)TechniqueClient.apply(player,pose(client));
            else if(player instanceof FactionCombatant)TechniqueClient.apply(player,trainerPose(player));
            var humStack=HumSound.stack(player);
            if (!active) {
                if(!(player instanceof AbstractClientPlayer client&&com.igorsusq.galacticlightsabers.combat.TerasKasi.selected(client)))IMPACTS.remove(player);
            }
            if(humStack.isEmpty()){
                HumSound old = HUMS.remove(player.getUUID());
                if (old != null) manager.stop(old);
                continue;
            }
            LightsaberItem saber = (LightsaberItem) humStack.getItem();
            HumSound hum = HUMS.get(player.getUUID());
            if (hum == null || hum.isStopped() || !hum.matches(player, saber)) {
                if (hum != null) manager.stop(hum);
                hum = new HumSound(player, saber);
                HUMS.put(player.getUUID(), hum);
                minecraft.getSoundManager().play(hum);
            }
        }
        BladeLights.update(minecraft.level, wielders);
    }
}



