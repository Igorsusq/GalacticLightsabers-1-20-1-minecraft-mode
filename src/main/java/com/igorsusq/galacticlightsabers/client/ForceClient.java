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
    public static int side;
    private static boolean down;
    private static long ready;
    private record Beam(Vec3 end,long time,int age,boolean push,long reflectedUntil){}
    private static final WeakHashMap<Player,Beam> beams=new WeakHashMap<>();
    static boolean active(Player p){return beams.containsKey(p);}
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
            beams.put(p,new Beam(new Vec3(x,y,z),now,ticks,mode==1,mode==2?now+5:prev==null?0:prev.reflectedUntil));
        }
    }
    static void tick(Minecraft mc){
        if(mc.player==null||mc.level==null){down=false;side=0;ready=0;beams.clear();return;}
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
                    b.push?"§bТолчок Силы":"§bМолнии Силы   "+Math.min(100,(64-b.age)*100/60)+"%":"§7Восстановление   "+((ready-time+19)/20)+" с"),true);
        }
    }
    static void lights(ClientLevel level,Long2IntOpenHashMap next){
        beams.forEach((p,b)->{
            if(b.push)return;
            Vec3 from=p.getEyePosition();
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
        var out=buffers.getBuffer(LightningModel.TYPE);
        beams.forEach((p,b)->{
            if(b.push || p.level()!=mc.level || cam.distanceToSqr(p.position())>4096)return;
            float pt=event.getPartialTick();
            boolean first=p==mc.player&&mc.options.getCameraType().isFirstPerson();
            Vec3 look=p.getViewVector(pt), right=new Vec3(look.z,0,-look.x).normalize();
            double dir=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            Vec3 from=p.getEyePosition(pt).subtract(cam).add(look.scale(first?.55:.62))
                    .add(right.scale(dir*(first?.23:.32))).add(0,first?-.19:-.34,0);
            LightningModel.draw(event.getPoseStack(),out,from,b.end.subtract(cam),p.tickCount*31L+p.getId(),b.age<4);
            if(b.reflectedUntil>mc.level.getGameTime()){
                Vec3 back=p.getEyePosition(pt).subtract(cam).add(0,-.42,0);
                if(first)back=from.add(right.scale(-dir*.26)).add(0,-.09,0);
                LightningModel.draw(event.getPoseStack(),out,b.end.subtract(cam),back,p.tickCount*43L,false);
            }
        });
        buffers.endBatch(LightningModel.TYPE);
    }
}
