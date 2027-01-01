package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.combat.TechniqueRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import java.util.WeakHashMap;

public final class TechniqueClient {
    private record Cue(int kind,long start){}
    private static final WeakHashMap<LivingEntity,Cue> CUES=new WeakHashMap<>();
    public static void receive(int id,int kind){
        var level=Minecraft.getInstance().level;
        if(level!=null&&TechniqueRules.valid(kind)&&level.getEntity(id) instanceof LivingEntity e)
            CUES.put(e,new Cue(kind,level.getGameTime()));
    }
    static void clear(){CUES.clear();}
    static void apply(LivingEntity e,CombatPose pose){
        if(pose==null)return;
        Cue cue=CUES.get(e);
        if(cue!=null&&e.level().getGameTime()-cue.start<TechniqueRules.duration(cue.kind))
            pose.technique(cue.kind,(int)(e.level().getGameTime()-cue.start));
        else{CUES.remove(e);pose.technique(0,0);}
    }
}
