package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import com.igorsusq.galacticlightsabers.combat.FactionRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public interface FactionCombatant {
    int faction();
    CombatForm combatForm();
    int attackEvent();
    int strike();
    int strikeAge();
    default boolean bladeContact(){return com.igorsusq.galacticlightsabers.combat.DuelChoreography.bladeContact(combatForm(),strike(),strikeAge());}
    int stamina();
    void syncStamina(int value);
    boolean saberDrawn();
    void setSaberDrawn(boolean drawn);
    boolean pushing();
    void setPushing(boolean value);
    void signalCut(int cut);
    void setCombatForm(CombatForm form);
    void parry();
    void stagger();
    static int factionOf(LivingEntity entity){
        if(entity instanceof CloneTrooper)return 1;
        if(entity instanceof FactionCombatant npc)return npc.faction();
        if(entity instanceof Player p)return p.getPersistentData().getInt("GLForceSide");
        return 0;
    }
    static boolean enemy(LivingEntity self,LivingEntity target){
        return self!=target&&target.isAlive()&&!target.isSpectator()&&target.level()==self.level()
            &&!(target instanceof Player p&&p.isCreative())&&FactionRules.hostile(factionOf(self),factionOf(target));
    }
}
