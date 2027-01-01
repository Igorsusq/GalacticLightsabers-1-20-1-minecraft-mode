package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.*;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.InteractionHand;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;

/** Shared server-side duel state machine; training is separate from real faction combat. */
final class FactionDuel {
    private LivingEntity enemy;
    private int age, nextAction, hitAt=-1, finishAt=-1, guardUntil, forceAt, nextForce, cut, count=1;
    private int forceKind=ForceSelection.PUSH;
    private boolean engaged, riposte, lightning, aerialCut;
    private int drawAt, meleeUntil, lastThreat=-1, attackStart, chain, chainCount, orbit=1, orbitUntil;
    private DuelChoreography.FighterStyle style=DuelChoreography.FighterStyle.JEDI;
    private DuelChoreography.Step footstep=DuelChoreography.Step.STOP;
    private void strafe(PathfinderMob self,DuelChoreography.Step desired){
        self.getNavigation().stop();
        footstep=footstep.toward(new DuelChoreography.Step(desired.forward(),desired.lateral()*style.orbitSpeed()),.14F);
        self.getMoveControl().strafe(footstep.forward(),footstep.lateral());
    }
    private void resetStep(){footstep=DuelChoreography.Step.STOP;}
    LivingEntity enemy(PathfinderMob self){
        if(enemy!=null&&(!FactionCombatant.enemy(self,enemy)||self.distanceToSqr(enemy)>32*32))enemy=null;
        if(enemy==null||self.tickCount%10==0){
            var candidates=self.level().getEntitiesOfClass(LivingEntity.class,self.getBoundingBox().inflate(26),
                    t->FactionCombatant.enemy(self,t)&&self.distanceToSqr(t)<=26*26&&self.hasLineOfSight(t));
            count=candidates.size();
            if(enemy==null)enemy=candidates.stream().min(java.util.Comparator.comparingDouble(t->self.distanceToSqr(t))).orElse(null);
        }
        return enemy;
    }
    boolean engaged(){return engaged;}
    void parry(){riposte=true;guardUntil=0;nextAction=age+1;}
    void stagger(){hitAt=-1;finishAt=-1;forceAt=0;guardUntil=0;nextAction=age+12;chainCount=0;riposte=false;aerialCut=false;}
    void idle(PathfinderMob self,FactionCombatant npc){
        if(lightning){ModNetwork.pose(self,ForceSelection.NONE,self.level().getGameTime());lightning=false;}
        npc.setSaberDrawn(false);
        if(engaged||LightsaberItem.isActive(self.getMainHandItem())||SaberThrow.active(self)){
            SaberThrow.cancel(self);
            retract(self);
            self.stopUsingItem();self.getNavigation().stop();self.setAggressive(false);self.setTarget(null);
            npc.signalCut(0);npc.setPushing(false);
        }
        engaged=false;enemy=null;age=0;nextAction=0;hitAt=-1;finishAt=-1;guardUntil=0;forceAt=0;nextForce=35;riposte=false;drawAt=0;meleeUntil=0;lastThreat=-1;chain=chainCount=0;orbitUntil=0;aerialCut=false;resetStep();
    }
    private void retract(PathfinderMob self){
        var stack=self.getMainHandItem();
        if(stack.getItem() instanceof LightsaberItem item&&LightsaberItem.isActive(stack)){
            long now=self.level().getGameTime();
            LightsaberItem.setActive(stack,false,now);LightsaberItem.setRearActive(stack,false,now);
            self.level().playSound(null,self.blockPosition(),item.sounds().retract().get(),SoundSource.PLAYERS,.8F,1F);
        }
    }
    private void strikeImpact(PathfinderMob self,FactionCombatant npc,LivingEntity target,LightsaberItem item,
                              net.minecraft.world.item.ItemStack stack,double distance,boolean visible){
            if(visible&&distance<=(npc.combatForm()==CombatForm.TERAS_KASI?2.45:3.25)&&SaberGuard.facing(self,target)){
                float damage=npc.combatForm()==CombatForm.DJEM_SO?7:npc.combatForm()==CombatForm.TERAS_KASI?4:6;
                if(target.hurt(self.damageSources().mobAttack(self),damage)){
                    if(npc.combatForm()==CombatForm.TERAS_KASI)target.knockback(.7,self.getX()-target.getX(),self.getZ()-target.getZ());
                    else self.level().playSound(null,target.blockPosition(),item.sounds().hit().get(),SoundSource.PLAYERS,.7F,1F);
                }
                if(npc.strike()>0&&LightsaberItem.activeBladeCount(stack)==2&&npc.combatForm()==CombatForm.STAFF)
                    for(var other:self.level().getEntitiesOfClass(LivingEntity.class,self.getBoundingBox().inflate(2.6),
                        t->t!=target&&FactionCombatant.enemy(self,t)&&self.distanceTo(t)<=2.8&&self.hasLineOfSight(t)))
                        other.hurt(self.damageSources().mobAttack(self),3.5F);
            }
    }
    private boolean makeRoom(PathfinderMob self,FactionCombatant npc,LivingEntity target){
        double x=self.getX()-target.getX(),z=self.getZ()-target.getZ();
        double own=Math.hypot(x,z);
        for(PathfinderMob ally:self.level().getEntitiesOfClass(PathfinderMob.class,target.getBoundingBox().inflate(3.5),
                t->t!=self&&t.isAlive()&&t.getTarget()==target&&t instanceof FactionCombatant partner&&partner.faction()==npc.faction())){
            var partner=(FactionCombatant)ally;
            double ax=ally.getX()-target.getX(),az=ally.getZ()-target.getZ();
            if(!DuelChoreography.yieldLane(x*ax+z*az,own,Math.hypot(ax,az),(partner.strike()>0&&partner.strikeAge()<partner.combatForm().duration(partner.strike()))||BladeBind.active(ally),self.getId(),ally.getId(),self.level().getGameTime()))continue;
            double cross=x*az-z*ax;
            orbit=Math.abs(cross)<.01?(self.getId()<ally.getId()?1:-1):cross>0?-1:1;
            orbitUntil=age+10;nextAction=age+3;
            strafe(self,new DuelChoreography.Step(own<2?-.25F:.04F,.63F*orbit));return true;
        }
        return false;
    }
    void tick(PathfinderMob self,FactionCombatant npc,LivingEntity target){
        if(!FactionCombatant.enemy(self,target)){idle(self,npc);return;}
        boolean maul=npc instanceof DarthMaul;
        boolean dark=npc.faction()==ForceSelection.SITH;
        boolean sidious=npc instanceof DarthSidious;
        style=sidious?DuelChoreography.FighterStyle.SITH:maul?DuelChoreography.FighterStyle.STAFF:DuelChoreography.FighterStyle.JEDI;
        if(ForceEffects.restrained(self)){if(lightning){ModNetwork.pose(self,ForceSelection.NONE,self.level().getGameTime());lightning=false;}stagger();self.stopUsingItem();self.getNavigation().stop();npc.signalCut(0);npc.setPushing(false);return;}
        if(!engaged){engaged=true;nextAction=4;nextForce=30;self.setAggressive(true);}
        ++age;
        if(age>=orbitUntil){orbit=self.getRandom().nextBoolean()?1:-1;orbitUntil=age+17+self.getRandom().nextInt(19);}
        self.setTarget(target);
        float turn=DuelChoreography.turningRate(finishAt>=0,guardUntil>age);
        self.getLookControl().setLookAt(target,turn,20);self.lookAt(target,turn,20);
        self.setYBodyRot(self.yBodyRot+net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(self.getYRot()-self.yBodyRot),-turn,turn));
        var stack=self.getMainHandItem();
        if(!(stack.getItem() instanceof LightsaberItem item))return;
        long now=self.level().getGameTime();
        double distance=self.distanceTo(target);
        boolean visible=self.hasLineOfSight(target);
        if(SaberThrow.active(self)){resetStep();self.getNavigation().stop();return;}
        if(CombatTechnique.active(self)){
            resetStep();self.getNavigation().stop();
            if(CombatTechnique.aerialActive(self)&&visible&&distance<=3.35&&hitAt<0&&finishAt<0
                    &&CombatTechnique.claimAerialStrike(self)){
                aerialCut=true;cut=3;npc.setCombatForm(CombatForm.ATARU);
                npc.signalCut(cut);self.swing(InteractionHand.MAIN_HAND);
                attackStart=age;hitAt=age+CombatForm.ATARU.impact(cut);
                finishAt=age+CombatForm.ATARU.duration(cut);
                nextAction=Math.max(nextAction,finishAt+4);
            }
            if(aerialCut&&hitAt>=0&&age>=hitAt){
                hitAt=-1;
                if(CombatTechnique.aerialActive(self))strikeImpact(self,npc,target,item,stack,distance,visible);
            }
            if(aerialCut&&finishAt>=0&&age>=finishAt){finishAt=-1;aerialCut=false;npc.signalCut(0);}
            return;
        }
        if(aerialCut){aerialCut=false;hitAt=finishAt=-1;npc.signalCut(0);}
        // Keep a melee commitment once close, rather than toggling at every step.
        // Enemy NPCs can reach Sidious; he alternates ranged bursts and real sword duels.
        if(sidious&&distance<=4.2)meleeUntil=age+95;
        boolean ranged=sidious&&age>=meleeUntil&&distance>4.2;
        if(ranged){
            resetStep();
            if(npc.saberDrawn()){npc.setSaberDrawn(false);retract(self);npc.signalCut(0);}
            hitAt=finishAt=-1;guardUntil=forceAt=0;npc.setPushing(false);self.stopUsingItem();
            boolean cast=visible&&distance<=12&&age%100<58;
            if(cast){
                if(!lightning||age%35==0)ModNetwork.pose(self,ForceSelection.LIGHTNING,now);
                lightning=true;
                if(age%2==0)ForcePower.npcLightning(self,target,age);
                self.getNavigation().stop();
            }else{
                if(lightning){ModNetwork.pose(self,ForceSelection.NONE,now);lightning=false;}
                self.getNavigation().moveTo(target,1.08);
                if(distance<7)meleeUntil=age+95;
            }
            return;
        }
        if(lightning){ModNetwork.pose(self,ForceSelection.NONE,now);lightning=false;}
        if(!npc.saberDrawn()){
            npc.setSaberDrawn(true);drawAt=age+9;self.getNavigation().stop();return;
        }
        if(age<drawAt){self.getNavigation().stop();return;}
        if(!LightsaberItem.frontActive(stack)){
            LightsaberItem.setActive(stack,true,now);
            self.level().playSound(null,self.blockPosition(),item.sounds().ignite().get(),SoundSource.PLAYERS,.8F,1F);
        }
        boolean rear=maul&&item.isStaff()&&(LightsaberItem.rearActive(stack)||count>1||distance<=6);
        if(LightsaberItem.rearActive(stack)!=rear&&hitAt<0&&finishAt<0&&forceAt==0&&guardUntil<=age){
            LightsaberItem.setRearActive(stack,rear,now);
            self.level().playSound(null,self.blockPosition(),(rear?item.sounds().ignite():item.sounds().retract()).get(),SoundSource.PLAYERS,.7F,1F);
        }
        if(LightsaberItem.getBladeProgress(stack,now,0)<1
                ||LightsaberItem.rearActive(stack)&&LightsaberItem.getRearProgress(stack,now,0)<1)return;
        if(forceAt>0){
            resetStep();
            self.getNavigation().stop();
            if(age>=forceAt){
                if(visible&&distance<=9){
                    if(forceKind>=ForceSelection.STASIS)ForceEffects.cast(self,target,forceKind);
                    else if(forceKind==ForceSelection.DASH)ForcePower.dash(self);
                    else if(forceKind==ForceSelection.PULL)ForcePower.npcPull(self,target);
                    else if(forceKind==ForceSelection.RADIAL_PUSH)ForcePower.npcRadialPush(self);
                    else ForcePower.npcPush(self,target);
                }
                forceAt=0;npc.setPushing(false);nextAction=age+10;
            }
            return;
        }
        if(hitAt>=0&&age<hitAt){
            strafe(self,visible?DuelChoreography.attackStep(age-attackStart,npc.combatForm().impact(cut),npc.combatForm().duration(cut),distance,orbit):DuelChoreography.Step.STOP);
            return;
        }
        if(hitAt>=0&&age>=hitAt){
            hitAt=-1;
            strikeImpact(self,npc,target,item,stack,distance,visible);
        }
        if(finishAt>=0){if(age<finishAt){strafe(self,visible?DuelChoreography.attackStep(age-attackStart,npc.combatForm().impact(cut),npc.combatForm().duration(cut),distance,orbit):DuelChoreography.Step.STOP);return;}finishAt=-1;npc.signalCut(0);}
        if(guardUntil>age){self.getNavigation().stop();
            strafe(self,visible&&distance<3.6?DuelChoreography.footwork(distance,npc.stamina(),orbit,true):DuelChoreography.Step.STOP);
            return;
        }
        if(self.isUsingItem())self.stopUsingItem();
        if(target instanceof FactionCombatant opponent&&opponent.strike()>0&&opponent.attackEvent()!=lastThreat
                &&distance<3.25&&visible&&!riposte&&npc.stamina()>15&&age<nextAction){
            lastThreat=opponent.attackEvent();
            if(self.getRandom().nextFloat()<style.guardChance(true)){
                npc.setCombatForm(style.guard(LightsaberItem.activeBladeCount(stack)==2));
                self.startUsingItem(InteractionHand.MAIN_HAND);guardUntil=age+npc.combatForm().guardTicks();nextAction=guardUntil;return;
            }
        }
        if(age<nextAction){
            if(distance>3.7&&visible){resetStep();self.getNavigation().moveTo(target,1.03);}
            else strafe(self,visible?DuelChoreography.footwork(distance,npc.stamina(),orbit,false):DuelChoreography.Step.STOP);
            return;
        }
        // Use the physical blade state after the ignition/guard checks.
        rear=LightsaberItem.activeBladeCount(stack)==2;
        if(distance>9||!visible){resetStep();self.getNavigation().moveTo(target,1.15);return;}
        if(age>=nextForce&&distance>=1.8&&(!(target instanceof FactionCombatant)||distance>3.5)){
            self.getNavigation().stop();nextForce=age+85+self.getRandom().nextInt(55);
            if(self.getHealth()>self.getMaxHealth()*.6F&&distance>=5&&self.getRandom().nextFloat()<.28F&&SaberThrow.launch(self)){
                npc.signalCut(0);nextAction=age+14;return;
            }
            float roll=self.getRandom().nextFloat();
            int nearby=self.level().getEntitiesOfClass(LivingEntity.class,self.getBoundingBox().inflate(4),
                    t->FactionCombatant.enemy(self,t)&&self.distanceTo(t)<=4&&self.hasLineOfSight(t)).size();
            // The same server implementations are used by both factions.
            if(!dark&&self.getHealth()<=self.getMaxHealth()*.55F)forceKind=ForceSelection.HEAL;
            else if((nearby>=2||self.getHealth()<self.getMaxHealth()*.6F)&&roll<.30F)forceKind=ForceSelection.BARRIER;
            else if(self.onGround()&&target.getY()>self.getY()+1.4&&roll<.5F)forceKind=ForceSelection.SUPER_JUMP;
            else if(distance<=ForceSelection.RESTRAINT_REACH&&roll<.23F)forceKind=dark?ForceSelection.CHOKE:ForceSelection.STASIS;
            else if(distance<=ForceSelection.RESTRAINT_REACH&&roll<.35F)forceKind=ForceSelection.STASIS;
            else if(nearby>=2&&roll<.65F)forceKind=ForceSelection.RADIAL_PUSH;
            else if(distance>ForceConeRules.PULL_REACH||distance>=7&&roll<.35F)forceKind=ForceSelection.DASH;
            else if(distance>ForceConeRules.PULL_STOP&&(distance>5||roll<(maul?.70F:.52F)))forceKind=ForceSelection.PULL;
            else forceKind=ForceSelection.PUSH;
            nextForce=Math.max(nextForce,age+7+ForceSelection.cooldown(forceKind));
            npc.setPushing(true);npc.signalCut(0);forceAt=age+7;return;
        }
        if(distance>2.9){
            if(!sidious&&!maul&&distance>=3.7&&distance<=5.2&&npc.stamina()>=35&&self.getRandom().nextFloat()<.06F
                    &&CombatTechnique.npc(self,self.getRandom().nextFloat()<.25F?TechniqueRules.FLIP:TechniqueRules.LEAP,CombatForm.ATARU)){
                npc.setCombatForm(CombatForm.ATARU);resetStep();nextAction=age+TechniqueRules.duration(TechniqueRules.LEAP);return;
            }
            if(distance<=3.7)strafe(self,DuelChoreography.footwork(distance,npc.stamina(),orbit,false));
            else{resetStep();self.getNavigation().moveTo(target,maul?1.2:1.04);}
            return;
        }
        self.getNavigation().stop();
        if(!riposte&&makeRoom(self,npc,target))return;
        if(!riposte&&CombatTechnique.claimLanding(self)){
            npc.setCombatForm(CombatForm.ATARU);cut=7;
            npc.signalCut(cut);self.swing(InteractionHand.MAIN_HAND);
            attackStart=age;hitAt=age+CombatForm.ATARU.impact(cut);
            finishAt=age+CombatForm.ATARU.duration(cut);nextAction=finishAt+5;return;
        }
        boolean incoming=target instanceof FactionCombatant opponent&&opponent.strike()>0&&opponent.attackEvent()!=lastThreat;
        if(incoming)lastThreat=((FactionCombatant)target).attackEvent();
        if(!riposte&&npc.stamina()>15&&(chainCount>=npc.combatForm().burst()||self.getRandom().nextFloat()<style.guardChance(incoming))){
            chainCount=0;
            npc.setCombatForm(style.guard(rear));
            self.startUsingItem(InteractionHand.MAIN_HAND);guardUntil=age+npc.combatForm().guardTicks();nextAction=guardUntil;
            return;
        }
        if(!riposte&&distance>=1.8&&self.getRandom().nextFloat()<.12F){
            int kind=self.getRandom().nextBoolean()?TechniqueRules.FEINT:orbit>0?TechniqueRules.RIGHT:TechniqueRules.LEFT;
            if(CombatTechnique.npc(self,kind,npc.combatForm())){nextAction=age+TechniqueRules.duration(kind);return;}
        }
        CombatForm form=style.attack(rear,distance,self.getRandom().nextFloat());
        npc.setCombatForm(form);
        boolean counter=riposte;
        cut=DuelChoreography.nextCut(form,cut,chain++,riposte);riposte=false;chainCount++;
        npc.signalCut(cut);self.swing(InteractionHand.MAIN_HAND);
        attackStart=age;hitAt=age+form.impact(cut);finishAt=age+form.duration(cut);
        int pause=DuelChoreography.recovery(form,chainCount,counter,self.getRandom().nextInt(4));
        nextAction=Math.max(finishAt+pause,counter?finishAt+2:age+form.interval()-2);
    }
}
