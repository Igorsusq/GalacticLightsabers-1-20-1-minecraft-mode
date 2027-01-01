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
        if(level!=null&&level.getEntity(id) instanceof LivingEntity e){
            if(kind==TechniqueRules.NONE){CUES.remove(e);return;}
            if(TechniqueRules.valid(kind))CUES.put(e,new Cue(kind,level.getGameTime()));
        }
    }
    /** Render-only root rotation. No camera, position, damage or hitbox change. */
    public static void flip(LivingEntity e,com.mojang.blaze3d.vertex.PoseStack stack,float partial){
        Cue cue=CUES.get(e);
        if(cue==null||cue.kind!=TechniqueRules.FLIP||!e.isAlive()||e.isPassenger()||e.isFallFlying()||e.isSwimming())return;
        float age=e.level().getGameTime()-cue.start+partial;
        float angle=TechniqueRules.flipAngle(age);
        if(angle<=0||angle>=360)return;
        // Already in model space after vanilla setupAnim. Rotate all layers around the hips.
        stack.translate(0,.76,0);
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-angle));
        stack.translate(0,-.76,0);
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
