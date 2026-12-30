package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class ForceClient {
    public static int side,energy=100;
    @SubscribeEvent public static void hud(net.minecraftforge.client.event.RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui || mc.player==null || mc.player.isSpectator())return;
        var g=event.getGuiGraphics();
        int x=event.getWindow().getGuiScaledWidth()/2-91;
        int y=event.getWindow().getGuiScaledHeight()-(mc.player.isCreative()?34:61);
        g.fill(x,y,x+182,y+6,0xda07121e);
        int color=energy==0?0xffff5454:energy<=25?0xffefac46:0xff56e6ce;
        if(energy==0)g.fill(x+1,y+1,x+181,y+5,0xff882733);
        else g.fill(x+1,y+1,x+1+180*energy/100,y+5,color);
        for(int i=1;i<=3;i++)g.fill(x+i*45,y+1,x+i*45+1,y+5,0xff102132);
        if(mc.level!=null)for(var entity:mc.level.entitiesForRendering()){
            if(!(entity instanceof com.igorsusq.galacticlightsabers.entity.PloKoon trainer)
                    || trainer.studentId()!=mc.player.getId())continue;
            int center=event.getWindow().getGuiScaledWidth()/2;
            int w=142, pct=trainer.stamina(), left=center-w/2;
            g.drawCenteredString(mc.font,"Пло Кун  •  Стамина "+pct+"%",center,22,0xffe2c17a);
            g.fill(left-1,33,left+w+1,40,0xda07121e);
            if(pct>0)g.fill(left,34,left+w*pct/100,39,pct<=25?0xffefac46:0xffe2c17a);
            else g.fill(left,34,left+w,39,0xff882733);
            for(int i=1;i<=3;i++)g.fill(left+w*i/4,34,left+w*i/4+1,39,0xff102132);
            break;
        }
    }
    private static boolean down;
    private static long ready;
    private record Beam(Vec3 end,Vec3 previousEnd,long time,int age,boolean push,long reflectedUntil){}
    private static final WeakHashMap<Player,Beam> beams=new WeakHashMap<>();
    static boolean active(Player p){return beams.containsKey(p);}
    static boolean lightning(Player p){return active(p)&&!pushing(p);}
    static boolean pushing(Player p){var b=beams.get(p);return b!=null && b.push;}
    static float charge(Player p){
        var b=beams.get(p);
        return b==null?0:Math.min(1,(b.age+1+p.level().getGameTime()-b.time)/4f);
    }
    public static void arc(int id,double x,double y,double z,int ticks,int mode){
        var mc=Minecraft.getInstance();
        if(mc.level==null || !(mc.level.getEntity(id) instanceof Player p))return;
        if(ticks<0){
            beams.remove(p);
            if(p==mc.player)ready=mc.level.getGameTime()+80;
        }else {
            long now=mc.level.getGameTime();
            Beam prev=beams.get(p);
            Vec3 end=new Vec3(x,y,z);
            beams.put(p,new Beam(end,prev==null?end:prev.end,now,ticks,mode==1,mode==2?now+5:prev==null?0:prev.reflectedUntil));
            if(mode!=1 && (prev==null || prev.push))mc.getSoundManager().play(new ArcSound(p));
        }
    }
    static void tick(Minecraft mc){
        if(mc.player==null||mc.level==null){down=false;energy=100;side=0;ready=0;beams.clear();return;}
        long time=mc.level.getGameTime();
        beams.entrySet().removeIf(e->e.getKey().level()!=mc.level || time-e.getValue().time>6);
        while(ClientModEvents.SIDE.consumeClick())if(mc.screen==null)mc.setScreen(new ForceScreen());
        boolean tapped=false;
        while(ClientModEvents.CAST.consumeClick())tapped=true;
        boolean held=mc.screen==null && (ClientModEvents.CAST.isDown() || side==1 && tapped);
        if(held!=down){
            down=held;
            if(!held)ModNetwork.force(0);
            else if(side==0)mc.player.displayClientMessage(Component.literal("Сначала выбери сторону Силы"),true);
            else if(!mc.player.getOffhandItem().isEmpty())mc.player.displayClientMessage(Component.literal("Освободи вторую руку"),true);
            else ModNetwork.force(3);
        }
        if(mc.screen==null && side!=0 && time%4==0){
            Beam b=beams.get(mc.player);
            if(b!=null || ready>time)mc.player.displayClientMessage(Component.literal(b!=null?
                    b.push?"§bТолчок Силы":"§bМолнии Силы   "+Math.min(100,(244-b.age)*100/240)+"%":"§7Восстановление   "+((ready-time+19)/20)+" с"),true);
        }
    }
    static void lights(ClientLevel level,Long2IntOpenHashMap next){
        beams.forEach((p,b)->{
            if(b.push)return;
            if(p==Minecraft.getInstance().player && ComplementaryHeldLight.ownsForceLight())return;
            Vec3 from=ForceHandPose.world(p,1,1,charge(p),false);
            for(int i=0;i<=(b.age<4?0:3);i++){
                BlockPos pos=BlockPos.containing(from.lerp(b.end,i*.32));
                if(level.hasChunkAt(pos)&&!level.isOutsideBuildHeight(pos)&&level.getBlockState(pos).getLightBlock(level,pos)<15)
                    BladeLights.add(next,pos.asLong(),i==0?.86F:1F);
            }
        });
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||beams.isEmpty())return;
        var mc=Minecraft.getInstance();
        var cam=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        for(int pass=0;pass<2;pass++){
        var type=pass==0?LightningModel.TYPE:LightningModel.CORE;
        var consumer=buffers.getBuffer(type);
        var out=pass==0?consumer:null;
        var core=pass==1?consumer:null;
        beams.forEach((p,b)->{
            if(b.push || p.level()!=mc.level || cam.distanceToSqr(p.position())>4096)return;
            float pt=event.getPartialTick();
            boolean first=p==mc.player&&mc.options.getCameraType().isFirstPerson();
            double dir=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            float power=charge(p);
            Vec3 from=(first?ForceHandPose.camera(p,pt,(int)dir,power):ForceHandPose.world(p,pt,(int)dir,power,false)).subtract(cam);
            double blend=Math.max(0,Math.min(1,(mc.level.getGameTime()-b.time+pt)/2.0));
            Vec3 goal=b.previousEnd.lerp(b.end,blend);
            // Keep the visual endpoint responsive to the local view while the server ray catches up.
            Vec3 end=goal.subtract(cam);
            double flicker=(mc.level.getGameTime()+pt)*.7;
            LightningModel.draw(event.getPoseStack(),out,core,from,end,p.getId()*31L,flicker,b.age<4);
            Vec3 other=(first?ForceHandPose.camera(p,pt,(int)-dir,power):ForceHandPose.world(p,pt,(int)-dir,power,false)).subtract(cam);
            LightningModel.draw(event.getPoseStack(),out,core,other,end,p.getId()*71L+79,flicker,b.age<4);
            if(b.reflectedUntil>mc.level.getGameTime()){
                Vec3 back=p.getEyePosition(pt).subtract(cam).add(0,-.42,0);
                if(first)back=from.lerp(other,.5).add(0,-.09,0);
                LightningModel.draw(event.getPoseStack(),out,core,end,back,p.getId()*43L,flicker,false);
            }
        });
        buffers.endBatch(type);
        }
    }
}
