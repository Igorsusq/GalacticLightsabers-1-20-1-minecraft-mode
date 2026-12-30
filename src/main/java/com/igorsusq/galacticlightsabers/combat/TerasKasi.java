package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

/** Hand-to-hand defense; packets only request a bounded, server-validated guard. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class TerasKasi {
    private static final WeakHashMap<ServerPlayer,Long> GUARD=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> START=new WeakHashMap<>();
    public static final String GUARD_TAG="GLKasiGuard";
    private TerasKasi(){}
    public static boolean selected(Player p){return CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG))==CombatForm.TERAS_KASI;}
    public static boolean guarding(ServerPlayer p){return selected(p)&&p.isAlive()&&!p.isSpectator()&&!LightsaberItem.heldActive(p.getMainHandItem())&&GUARD.getOrDefault(p,-1L)>=p.level().getGameTime();}
    public static boolean clientGuarding(Player p){return selected(p)&&p.getPersistentData().getBoolean(GUARD_TAG);}
    public static void guard(ServerPlayer p,boolean held){
        if(!held||!selected(p)||p.isUsingItem()||SaberStrikes.busy(p)||LightsaberItem.heldActive(p.getMainHandItem())){GUARD.remove(p);START.remove(p);return;}
        long now=p.level().getGameTime();
        if(!guarding(p))START.put(p,now);
        GUARD.put(p,now+15);
    }
    @SubscribeEvent public static void guardHit(LivingHurtEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!guarding(p)||e.getSource().is(DamageTypeTags.BYPASSES_SHIELD)
                ||!(e.getSource().getDirectEntity() instanceof LivingEntity attacker)||!SaberGuard.facing(p,attacker))return;
        boolean parry=p.level().getGameTime()-START.getOrDefault(p,-100L)<4;
        e.setAmount(e.getAmount()*(parry?.2F:.60F));
        if(parry){
            START.put(p,-100L);SaberStrikes.parry(p);
            attacker.knockback(.35,p.getX()-attacker.getX(),p.getZ()-attacker.getZ());
        }
        ModNetwork.guardImpact(p,parry);
    }
}
