package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.entity.FactionCombatant;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.WeakHashMap;

/** Render-only transfer: the hilt changes attachment once the hand reaches the belt. */
public final class SaberHolster {
    private static class Draw {
        float previous,phase;
        Item item;
        int slot=-1;
    }
    private static final WeakHashMap<LivingEntity,Draw> DRAWS=new WeakHashMap<>();
    private static final WeakHashMap<LivingEntity,ItemStack[]> REMOTE=new WeakHashMap<>();
    private SaberHolster(){}
    static void clear(){DRAWS.clear();REMOTE.clear();}
    static boolean saber(ItemStack stack){return stack.getItem() instanceof LightsaberItem;}
    public static void remote(int id,ItemStack a,ItemStack b){
        var level=Minecraft.getInstance().level;
        if(level!=null&&level.getEntity(id) instanceof AbstractClientPlayer p)REMOTE.put(p,new ItemStack[]{a,b});
    }
    static void tick(LivingEntity e){
        boolean npc=e instanceof FactionCombatant;
        var stack=e.getMainHandItem();
        boolean selected=saber(stack);
        boolean wanted=selected&&(!npc||((FactionCombatant)e).saberDrawn());
        Draw d=DRAWS.computeIfAbsent(e,k->new Draw());
        if(selected&&LightsaberItem.inFlight(stack)){d.phase=d.previous=1;d.item=stack.getItem();d.slot=e instanceof AbstractClientPlayer p?p.getInventory().selected:-1;return;}
        d.previous=d.phase;
        int slot=e instanceof AbstractClientPlayer p?p.getInventory().selected:-1;
        if(!npc&&wanted&&(d.item!=stack.getItem()||slot!=d.slot)){d.phase=d.previous=0;}
        d.item=selected?stack.getItem():null;d.slot=slot;
        d.phase=Math.max(0,Math.min(1,d.phase+(wanted?.125F:-.125F)));
    }
    public static float phase(LivingEntity e,float partial){
        Draw d=DRAWS.get(e);
        if(d==null)return e instanceof FactionCombatant n&&!n.saberDrawn()?0:1;
        return d.previous+(d.phase-d.previous)*partial;
    }
    public static boolean hideHand(LivingEntity e,ItemStack s,boolean left){
        return e!=null&&saber(s)&&!LightsaberItem.inFlight(s)
            &&(e instanceof FactionCombatant||e instanceof AbstractClientPlayer&&left==(e.getMainArm()==HumanoidArm.LEFT))
            &&phase(e,Minecraft.getInstance().getFrameTime())<.5F;
    }
    static float reach(float phase){
        if(phase<=0||phase>=1)return 0;
        return CombatPose.smooth(phase<.5F?phase/.5F:(1-phase)/.5F);
    }
    static void arm(PlayerModel<?> model,LivingEntity entity,float partial){
        float p=phase(entity,partial),w=reach(p);
        if(w<=0)return;
        int sign=entity.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var arm=sign==1?model.rightArm:model.leftArm;
        // The elbow reaches the same side of the belt, then lifts forward into the stance.
        float x=.12F-1.05F*CombatPose.smooth(Math.max(0,(p-.5F)*2));
        arm.setRotation(arm.xRot+(x-arm.xRot)*w,arm.yRot+(sign*.2F-arm.yRot)*w,arm.zRot+(sign*.16F-arm.zRot)*w);
        model.body.yRot+=sign*.16F*w;
        model.rightSleeve.copyFrom(model.rightArm);model.leftSleeve.copyFrom(model.leftArm);model.jacket.copyFrom(model.body);
    }
    static ItemStack[] belt(LivingEntity e,float partial){
        ItemStack a=ItemStack.EMPTY,b=ItemStack.EMPTY;
        var main=e.getMainHandItem();
        boolean drawing=saber(main)&&!LightsaberItem.inFlight(main)&&phase(e,partial)<.5F;
        if(drawing)a=main;
        if(e instanceof FactionCombatant&&phase(e,partial)<.5F&&saber(e.getOffhandItem())&&!LightsaberItem.inFlight(e.getOffhandItem()))b=e.getOffhandItem();
        if(e instanceof AbstractClientPlayer p){
            ItemStack[] cached=REMOTE.get(p);
            if(p==Minecraft.getInstance().player){
                for(int i=0;i<9;i++){
                    if(i==p.getInventory().selected)continue;
                    var s=p.getInventory().getItem(i);
                    if(!saber(s)||LightsaberItem.inFlight(s))continue;
                    if(a.isEmpty())a=s;else if(b.isEmpty()){b=s;break;}
                }
            }else if(cached!=null){
                for(var s:cached){
                    if(!saber(s))continue;
                    if(a.isEmpty())a=s;else if(b.isEmpty()){b=s;break;}
                }
            }
        }
        return new ItemStack[]{a,b};
    }
}
