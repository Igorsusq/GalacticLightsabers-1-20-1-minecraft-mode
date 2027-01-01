package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.ThrownSaber;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import com.igorsusq.galacticlightsabers.registry.ModEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

/** The real stack stays reserved in the hand; the flying entity is never a pickup. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class SaberThrow {
    private record Flight(ItemStack stack,int slot,ThrownSaber entity){}
    private static final WeakHashMap<LivingEntity,Flight> FLIGHTS=new WeakHashMap<>();
    private static final String READY="GLSaberThrowReady";
    private SaberThrow(){}
    public static boolean active(LivingEntity p){var f=FLIGHTS.get(p);if(f!=null&&f.entity.isRemoved()){finish(p,f.entity);return false;}return f!=null;}
    public static boolean owns(LivingEntity p,ItemStack stack){
        var f=FLIGHTS.get(p);return f!=null&&f.stack==stack&&!f.entity.isRemoved();
    }
    public static boolean valid(LivingEntity p,ThrownSaber entity){
        var f=FLIGHTS.get(p);
        return f!=null&&f.entity==entity&&p.isAlive()&&!p.isSpectator()&&p.level()==entity.level()
                &&(!(p instanceof ServerPlayer player)||player.getInventory().selected==f.slot)&&p.getMainHandItem()==f.stack&&LightsaberItem.inFlight(f.stack);
    }
    public static boolean launch(LivingEntity p){
        if(BladeBind.active(p)||!p.isAlive()||p.isSpectator()||p.isUsingItem()||active(p)||(p instanceof ServerPlayer player&&SaberStrikes.busy(player))
                ||p.level().getGameTime()<p.getPersistentData().getLong(READY))return false;
        ItemStack stack=p.getMainHandItem();
        if(!LightsaberItem.heldActive(stack))return false;
        if(LightsaberItem.staff(stack)){
            long now=p.level().getGameTime();
            float front=LightsaberItem.getBladeProgress(stack,now,0),rear=LightsaberItem.getRearProgress(stack,now,0);
            if(Math.abs(front-(LightsaberItem.frontActive(stack)?1F:0F))>.02F
                    ||Math.abs(rear-(LightsaberItem.rearActive(stack)?1F:0F))>.02F)return false;
        }
        ThrownSaber entity=ModEntities.THROWN_SABER.get().create(((ServerLevel)p.level()));
        if(entity==null)return false;
        entity.initialize(p,stack.copy());
        if(!((ServerLevel)p.level()).addFreshEntity(entity))return false;
        FLIGHTS.put(p,new Flight(stack,p instanceof ServerPlayer player?player.getInventory().selected:-1,entity));
        stack.getOrCreateTag().putBoolean(LightsaberItem.THROWN_TAG,true);
        if(p instanceof ServerPlayer player)player.getInventory().setChanged();
        p.stopUsingItem();
        if(p instanceof ServerPlayer player){SaberStrikes.interrupt(player);ModNetwork.arc(player,entity.position(),0,3);}
        return true;
    }
    public static void recall(LivingEntity p){var f=FLIGHTS.get(p);if(f!=null)f.entity.recall();}
    public static void finish(LivingEntity p,ThrownSaber entity){
        var f=FLIGHTS.get(p);
        if(f==null||f.entity!=entity)return;
        FLIGHTS.remove(p);
        f.stack.removeTagKey(LightsaberItem.THROWN_TAG);
        if(p instanceof ServerPlayer player)player.getInventory().setChanged();
        p.getPersistentData().putLong(READY,p.level().getGameTime()+SaberThrowRules.COOLDOWN);
        if(p instanceof ServerPlayer player)ModNetwork.arc(player,p.position(),-1,3);
        if(!entity.isRemoved())entity.discard();
    }
    public static void cancel(LivingEntity p){var f=FLIGHTS.get(p);if(f!=null)finish(p,f.entity);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var f=FLIGHTS.get(p);
        if(f!=null&&(f.entity.isRemoved()||!valid(p,f.entity)))finish(p,f.entity);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)cancel(p);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)cancel(p);}
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){
        if(e.getOriginal() instanceof ServerPlayer p)cancel(p);
        e.getEntity().getPersistentData().putLong(READY,e.getOriginal().getPersistentData().getLong(READY));
    }
}
