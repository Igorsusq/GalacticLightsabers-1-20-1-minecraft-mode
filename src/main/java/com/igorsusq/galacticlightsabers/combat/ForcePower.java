package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import com.igorsusq.galacticlightsabers.entity.TelekineticMass;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class ForcePower {
    private static final String SIDE="GLForceSide", ABILITY="GLForceAbility", READY="GLForceReady";
    private record Cast(long start,int ability,TelekineticMass mass){}
    private static final WeakHashMap<ServerPlayer,Cast> active=new WeakHashMap<>();
    private static int side(ServerPlayer p){return ForceSelection.side(p.getPersistentData().getInt(SIDE));}
    private static int ability(ServerPlayer p){
        var data=p.getPersistentData();
        return ForceSelection.resolve(side(p),data.contains(ABILITY)?data.getInt(ABILITY):-1);
    }
    private static void sync(ServerPlayer p){
        int selectedSide=side(p), selectedAbility=ability(p);
        p.getPersistentData().putInt(SIDE,selectedSide);
        p.getPersistentData().putInt(ABILITY,selectedAbility);
        ModNetwork.side(p,selectedSide,selectedAbility);
    }
    public static boolean casting(ServerPlayer p){return active.containsKey(p);}
    public static boolean holding(ServerPlayer p,TelekineticMass mass){
        var c=active.get(p);return c!=null&&c.mass==mass&&allowed(p)&&ability(p)==ForceSelection.TELEKINESIS;
    }
    private static boolean allowed(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && !p.isUsingItem() && p.getOffhandItem().isEmpty() && !SaberThrow.active(p)
                && ForceSelection.available(side(p),ability(p));
    }
    public static void input(ServerPlayer p,int action){
        if(action==0){
            var cast=active.get(p);
            if(cast!=null&&cast.ability==ForceSelection.LIGHTNING)stop(p);
            if(cast!=null&&cast.ability==ForceSelection.TELEKINESIS){
                if(cast.mass!=null&&holding(p,cast.mass))cast.mass.launch(p);
                stop(p);
            }
            return;
        }
        if(action==ForceSelection.CANCEL){
            Cast cast=active.get(p);
            if(cast!=null&&cast.ability==ForceSelection.TELEKINESIS)stop(p);
            return;
        }
        if(!p.isAlive() || p.isSpectator())return;
        if(action==ForceSelection.JEDI || action==ForceSelection.SITH){
            int oldAbility=ability(p);
            if(side(p)!=action){stop(p);SaberThrow.cancel(p);}
            p.getPersistentData().putInt(SIDE,action);
            p.getPersistentData().putInt(ABILITY,ForceSelection.resolve(action,oldAbility));
            sync(p);
            return;
        }
        int requested=ForceSelection.fromCommand(action);
        if(requested!=ForceSelection.NONE){
            if(ForceSelection.available(side(p),requested)){
                if(ability(p)!=requested){stop(p);SaberThrow.cancel(p);}
                p.getPersistentData().putInt(ABILITY,requested);
            }
            // Rejected requests sync the existing authoritative selection.
            sync(p);
            return;
        }
        if(action==3&&ability(p)==ForceSelection.SABER_THROW&&ForceSelection.available(side(p),ability(p))){
            if(SaberThrow.active(p))SaberThrow.recall(p);
            else if(!casting(p)&&p.level().getGameTime()>=p.getPersistentData().getLong(READY))SaberThrow.launch(p);
            return;
        }
        if(action==3 && allowed(p) && !casting(p) && !SaberStrikes.busy(p)
                && p.level().getGameTime()>=p.getPersistentData().getLong(READY)){
            int selected=ability(p);
            TelekineticMass mass=selected==ForceSelection.TELEKINESIS?Telekinesis.begin(p):null;
            if(selected==ForceSelection.TELEKINESIS&&mass==null)return;
            active.put(p,new Cast(p.level().getGameTime(),selected,mass));
            if(mass!=null)ModNetwork.arc(p,mass.position(),0,2);
        }
    }
    private static void stop(ServerPlayer p){
        Cast cast=active.remove(p);
        if(cast==null)return;
        if(cast.mass!=null&&cast.mass.held())cast.mass.cancel();
        p.getPersistentData().putLong(READY,p.level().getGameTime()+80);
        ModNetwork.arc(p,p.position(),-1,cast.mass!=null&&!cast.mass.held()?2:0);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)sync(p);
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){
        var old=e.getOriginal().getPersistentData();
        var data=e.getEntity().getPersistentData();
        int oldSide=ForceSelection.side(old.getInt(SIDE));
        data.putInt(SIDE,oldSide);
        data.putInt(ABILITY,ForceSelection.resolve(oldSide,old.contains(ABILITY)?old.getInt(ABILITY):-1));
        data.putLong(READY,old.getLong(READY));
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p)sync(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)stop(p);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){stop(p);sync(p);}
    }
    private static boolean hostile(ServerPlayer p,LivingEntity t){
        return t!=p && t.isAlive() && !t.isSpectator() && !p.isAlliedTo(t)
                && (!(t instanceof Player other) || (!other.isCreative() && p.serverLevel().getServer().isPvpAllowed()
                && p.canHarmPlayer(other))) && p.hasLineOfSight(t);
    }
    private static void pushEffect(LivingEntity p,ServerLevel level){
        var look=p.getLookAngle();
        var origin=p.getEyePosition();
        level.playSound(null,origin.x,origin.y-.25,origin.z,ModSounds.FORCE_PUSH.get(),SoundSource.PLAYERS,1F,1F);
        ModNetwork.pushWave(p,origin.add(0,-.25,0),look);
    }

    public static void npcPush(LivingEntity caster,LivingEntity target){
        if(!(caster.level() instanceof ServerLevel l)||!caster.hasLineOfSight(target)||!com.igorsusq.galacticlightsabers.entity.FactionCombatant.enemy(caster,target))return;
        pushEffect(caster,l);
        Vec3 away=target.position().subtract(caster.position());target.knockback(1.15,-away.x,-away.z);target.hurtMarked=true;
    }

    /** Training push affects only the current student. No direct damage. */
    public static void trainerPush(PloKoon p,ServerPlayer target){
        if(!p.trainingWith(target)||!target.isAlive()||target.isSpectator()||target.isCreative()
                ||!p.hasLineOfSight(target)||p.level()!=target.level())return;
        Vec3 offset=target.getEyePosition().subtract(p.getEyePosition());
        double power=GuardRules.pushStrength(offset.length(),offset.normalize().dot(p.getLookAngle()));
        pushEffect(p,target.serverLevel());
        if(power<=0)return;
        Vec3 away=target.position().subtract(p.position());
        target.knockback(GuardRules.boostPush(Math.min(.95,power)),-away.x,-away.z);
        target.hurtMarked=true;
    }

    private static final double LIGHTNING_REACH=12;
    private static final int LIGHTNING_TARGET_LIMIT=6;
    private record Target(LivingEntity entity,Vec3 point,double alignment,double distance){}
    /**
     * A 40-degree full cone centred on the actual server-side aim. Each target has
     * independent reach and line-of-sight checks; no chained damage outside the cone.
     */
    private static java.util.List<Target> lightningTargets(ServerPlayer p){
        Vec3 eye=p.getEyePosition(), look=p.getLookAngle().normalize();
        var targets=new java.util.ArrayList<Target>();
        for(var t:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(LIGHTNING_REACH))){
            if(!hostile(p,t)||!t.isPickable())continue;
            Vec3 center=t.getBoundingBox().getCenter(), delta=center.subtract(eye);
            double distance=delta.lengthSqr(), alignment=delta.dot(look);
            if(!ForceConeRules.contains(distance,alignment,LIGHTNING_REACH))continue;
            if(p.level().clip(new ClipContext(eye,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p))
                    .getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
            targets.add(new Target(t,center,alignment/Math.sqrt(distance),distance));
        }
        // Keep the old exact/assisted target first when it also satisfies the cone.
        var primary=CombatTargeting.pick(p,LIGHTNING_REACH,.55,t->hostile(p,t));
        int preferred=primary==null?-1:primary.getEntity().getId();
        targets.sort(java.util.Comparator.<Target>comparingInt(t->t.entity.getId()==preferred?0:1)
                .thenComparing(java.util.Comparator.comparingDouble(Target::alignment).reversed())
                .thenComparingDouble(Target::distance).thenComparingInt(t->t.entity.getId()));
        return java.util.List.copyOf(targets.subList(0,Math.min(LIGHTNING_TARGET_LIMIT,targets.size())));
    }

    public static int lightningThreat(ServerPlayer caster,PloKoon target){
        Cast cast=active.get(caster);
        if(cast==null||cast.ability!=ForceSelection.LIGHTNING||ability(caster)!=cast.ability||!allowed(caster)||!hostile(caster,target))return -1;
        int age=(int)(caster.level().getGameTime()-cast.start);
        if(age<0||age>=244)return -1;
        if(lightningTargets(caster).stream().noneMatch(t->t.entity==target))return -1;
        return age<=4?4-age:(10-(age-4)%10)%10;
    }

    private static void push(ServerPlayer p){
        var level=p.serverLevel();
        var look=p.getLookAngle();
        var origin=p.getEyePosition();
        pushEffect(p,level);
        for(var t:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(8))){
            Vec3 offset=t.getEyePosition().subtract(origin);
            double power=GuardRules.pushStrength(offset.length(),offset.normalize().dot(look));
            if(power<=0 || !hostile(p,t))continue;
            Vec3 away=t.position().subtract(p.position());
            t.knockback(GuardRules.boostPush(power),-away.x,-away.z);
            t.hurtMarked=true;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !casting(p))return;
        Cast cast=active.get(p);
        int age=(int)(p.level().getGameTime()-cast.start);
        if(!allowed(p)||ability(p)!=cast.ability||age>=244){stop(p);return;}
        if(cast.ability==ForceSelection.TELEKINESIS){
            if(cast.mass==null||cast.mass.isRemoved()||age>=TelekinesisRules.MAX_HOLD){stop(p);return;}
            if(age%2==0)ModNetwork.arc(p,cast.mass.position(),age,2);
            return;
        }
        if(cast.ability==ForceSelection.PUSH){
            if(age>=8){stop(p);return;}
            if(age%2==0)ModNetwork.arc(p,p.position(),age,1);
            if(age==4)push(p);
            return;
        }
        if(age%2!=0)return;
        var level=p.serverLevel();
        var targets=lightningTargets(p);
        boolean pulse=age>=4 && age%10==4;
        boolean reflectedDamage=false;
        var arcs=new java.util.ArrayList<ModNetwork.ArcTarget>();
        for(var selected:targets){
            LivingEntity target=selected.entity;
            Vec3 end=selected.point;
            boolean reflected=false;
            if(age>=4 && hostile(p,target)){
                if(SaberGuard.raised(target) && SaberGuard.facing(target,p)){
                    end=target.getEyePosition().add(target.getLookAngle().scale(.68)).add(0,-.24,0);
                    float residual=SaberGuard.residual(target,3F);
                    if(pulse && SaberGuard.lightningImpact(target)){
                        reflected=true;
                        if(!reflectedDamage){
                            p.hurt(level.damageSources().indirectMagic(target,target),3F);
                            reflectedDamage=true;
                        }
                    }else if(pulse && residual>0)target.hurt(level.damageSources().indirectMagic(p,p),residual);
                }else if(pulse)target.hurt(level.damageSources().indirectMagic(p,p),3F);
            }
            arcs.add(new ModNetwork.ArcTarget(target.getId(),end,reflected));
        }
        if(arcs.isEmpty())arcs.add(new ModNetwork.ArcTarget(-1,CombatTargeting.end(p,LIGHTNING_REACH),false));
        ModNetwork.arcs(p,arcs,age,0);
    }
}


