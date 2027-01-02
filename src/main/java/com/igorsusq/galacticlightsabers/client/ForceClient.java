package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import com.igorsusq.galacticlightsabers.combat.ForceSelection;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class ForceClient {
    public static int side,ability,energy=200;
    public static void selection(int alignment,int selected){
        side=ForceSelection.side(alignment);
        ability=ForceSelection.resolve(side,selected);
    }
    @SubscribeEvent public static void hud(net.minecraftforge.client.event.RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui || mc.player==null || mc.player.isSpectator())return;
        var g=event.getGuiGraphics();
        int x=event.getWindow().getGuiScaledWidth()/2-91;
        int y=event.getWindow().getGuiScaledHeight()-(mc.player.isCreative()?34:61);
        g.fill(x,y,x+182,y+6,0xda07121e);
        int color=energy==0?0xffff5454:energy<=50?0xffefac46:0xff56e6ce;
        if(energy==0)g.fill(x+1,y+1,x+181,y+5,0xff882733);
        else g.fill(x+1,y+1,x+1+180*Math.min(200,energy)/200,y+5,color);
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
    private record Track(int id,Vec3 end,Vec3 previousEnd,long reflectedUntil){}
    private record Beam(java.util.List<Track> tracks,long time,int age,int mode){}
    private static final WeakHashMap<LivingEntity,Beam> beams=new WeakHashMap<>();
    private static final WeakHashMap<Player,Long> throwsUntil=new WeakHashMap<>();
    static boolean saberThrow(Player p){var b=beams.get(p);return b!=null&&b.mode==3||com.igorsusq.galacticlightsabers.item.LightsaberItem.inFlight(p.getMainHandItem());}
    static float saberThrowAge(Player p){var b=beams.get(p);return b!=null&&b.mode==3?b.age+p.level().getGameTime()-b.time:0;}
    static boolean telekinetic(Player p){var b=beams.get(p);return b!=null&&b.mode==2||throwPulse(p)>0;}
    static float throwPulse(Player p){
        Long end=throwsUntil.get(p);return end==null?0:Math.max(0,Math.min(1,(end-p.level().getGameTime())/5F));
    }
    static boolean active(LivingEntity p){return beams.containsKey(p);}
    static boolean lightning(LivingEntity p){var b=beams.get(p);return b!=null&&b.mode==0;}
    static boolean pushing(LivingEntity p){var b=beams.get(p);return b!=null && b.mode!=0;}
    static float charge(LivingEntity p){
        var b=beams.get(p);
        if(b!=null&&b.mode==1)return Math.min(1,Math.max(0,b.age+p.level().getGameTime()-b.time-3));
        return b==null?(p instanceof Player player?throwPulse(player):0F):Math.min(1,(b.age+1+p.level().getGameTime()-b.time)/4f);
    }
    public static void arcs(int id,java.util.List<ModNetwork.ArcTarget> targets,int ticks,int mode){
        var mc=Minecraft.getInstance();
        if(mc.level==null || !(mc.level.getEntity(id) instanceof LivingEntity p))return;
        if(ticks<0){
            beams.remove(p);
            if(mode==2&&p instanceof Player player)throwsUntil.put(player,mc.level.getGameTime()+5);
            if(p==mc.player)ready=mc.level.getGameTime()+ForceSelection.cooldown(ForceSelection.abilityForMode(mode));
        }else {
            long now=mc.level.getGameTime();
            Beam prev=beams.get(p);
            var tracks=new java.util.ArrayList<Track>(targets.size());
            for(var target:targets){
                Track old=null;
                if(prev!=null)for(var candidate:prev.tracks)if(candidate.id==target.id()){old=candidate;break;}
                Vec3 end=target.end();
                // Stable entity IDs prevent beams jumping between targets as priority changes.
                tracks.add(new Track(target.id(),end,old==null?end:old.end,
                        target.reflected()?now+5:old==null?0:old.reflectedUntil));
            }
            beams.put(p,new Beam(java.util.List.copyOf(tracks),now,ticks,mode));
            if(mode==0 && (prev==null || prev.mode!=0)){
                mc.getSoundManager().play(new ArcSound(p));
                mc.level.playLocalSound(p.getX(),p.getEyeY(),p.getZ(),
                        net.minecraft.sounds.SoundEvent.createVariableRangeEvent(new net.minecraft.resources.ResourceLocation(
                                GalacticLightsabers.MOD_ID,"force_arc")),net.minecraft.sounds.SoundSource.PLAYERS,.55F,1F,false);
            }
        }
    }
    static void tick(Minecraft mc){
        if(mc.player==null||mc.level==null){down=false;energy=200;side=0;ability=0;ready=0;beams.clear();throwsUntil.clear();return;}
        long time=mc.level.getGameTime();
        throwsUntil.entrySet().removeIf(e->e.getKey().level()!=mc.level||e.getValue()<=time);
        beams.entrySet().removeIf(e->e.getKey().level()!=mc.level || time-e.getValue().time>6);
        while(ClientModEvents.SIDE.consumeClick())if(mc.screen==null)mc.setScreen(new ForceScreen());
        while(ClientModEvents.ABILITIES.consumeClick())if(mc.screen==null)mc.setScreen(new ForceAbilityScreen());
        boolean tapped=false;
        while(ClientModEvents.CAST.consumeClick())tapped=true;
        boolean instantaneous=ability!=ForceSelection.LIGHTNING&&ability!=ForceSelection.TELEKINESIS;
        boolean held=mc.screen==null && (ClientModEvents.CAST.isDown() || instantaneous && tapped);
        if(held!=down){
            down=held;
            if(!held)ModNetwork.force(ability==ForceSelection.TELEKINESIS&&mc.screen!=null?ForceSelection.CANCEL:0);
            else if(!ForceSelection.available(side,ability))mc.player.displayClientMessage(Component.literal("Сначала выбери сторону Силы"),true);
            else if(ForceSelection.freeOffhand(ability)&&!mc.player.getOffhandItem().isEmpty())mc.player.displayClientMessage(Component.literal("Освободи вторую руку"),true);
            else ModNetwork.force(3);
        }
        if(mc.screen==null && side!=0 && time%4==0){
            Beam b=beams.get(mc.player);
            if(b!=null || ready>time)mc.player.displayClientMessage(Component.literal(b!=null?
                    b.mode==3?"§bМетание меча  •  G — вернуть":b.mode==2?"§bТелекинез  •  отпусти для броска":b.mode==1?"§bТолчок Силы":b.mode==4?"§bРывок Силы":b.mode==5?"§bПритягивание Силы":
                    b.mode==6?"§bИмпульс Силы":b.mode==7?"§bСтазис Силы":b.mode==8?"§bБарьер Силы":b.mode==9?"§bИсцеление Силой":b.mode==10?"§bУдушение Силой":b.mode==11?"§bПрыжок Силы":"§bМолнии Силы   "+Math.min(100,(244-b.age)*100/240)+"%":"§7Восстановление   "+((ready-time+19)/20)+" с"),true);
        }
    }
    static void lights(ClientLevel level,Long2IntOpenHashMap next){
        ForceLightField.begin(level);
        beams.forEach((p,b)->{
            if(b.mode!=0||p.level()!=level)return;
            var mc=Minecraft.getInstance();
            if(mc.player==null||p.distanceToSqr(mc.player)>4096)return;
            int dir=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            float power=charge(p);
            boolean first=p==mc.player&&mc.options.getCameraType().isFirstPerson();
            Vec3 from=first&&p instanceof Player player?ForceHandPose.camera(player,1,dir,power):ForceHandPose.world(p,1,dir,power,false);
            Vec3 other=first&&p instanceof Player player?ForceHandPose.camera(player,1,-dir,power):ForceHandPose.world(p,1,-dir,power,false);
            int count=b.age<4?2:Math.max(2,b.tracks.size()+1);
            int strength=LightningStyle.light(count,power);
            for(int index=0;index<b.tracks.size();index++){
                if(b.age<4&&index>0)break;
                Track track=b.tracks.get(index);
                Vec3 origin=index%2==0?from:other;
                Vec3 end=b.age<4?origin.add(track.end.subtract(origin).normalize().scale(.31)):track.end;
                ForceLightField.segment(level,next,origin,end,strength);
                if(index==0){
                    Vec3 second=b.age<4?other.add(track.end.subtract(other).normalize().scale(.31)):end;
                    ForceLightField.segment(level,next,other,second,strength);
                }
            }
        });
    }
    static int streamCount(LivingEntity p){
        Beam b=beams.get(p);
        return b==null?2:Math.max(2,b.tracks.size()+1);
    }
    private static org.joml.Matrix4f view;
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS){
            view=new org.joml.Matrix4f(event.getPoseStack().last().pose());
            return;
        }
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL||beams.isEmpty())return;
        var mc=Minecraft.getInstance();
        var cam=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        var stack=event.getPoseStack();
        stack.pushPose();
        try {
        if(view!=null){
            stack.last().pose().set(view);
            stack.last().normal().set(view);
        }
        for(int pass=0;pass<2;pass++){
        var type=pass==0?LightningModel.TYPE:LightningModel.CORE;
        var consumer=buffers.getBuffer(type);
        var out=pass==0?consumer:null;
        var core=pass==1?consumer:null;
        beams.forEach((p,b)->{
            if(b.mode!=0 || p.level()!=mc.level || cam.distanceToSqr(p.position())>4096)return;
            float pt=event.getPartialTick();
            boolean first=p==mc.player&&mc.options.getCameraType().isFirstPerson();
            double dir=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            float power=charge(p);
            Vec3 from=(first&&p instanceof Player player?ForceHandPose.camera(player,pt,(int)dir,power):ForceHandPose.world(p,pt,(int)dir,power,false)).subtract(cam);
            double blend=Math.max(0,Math.min(1,(mc.level.getGameTime()-b.time+pt)/2.0));
            double flicker=(mc.level.getGameTime()+pt)*1.35;
            int streams=b.age<4?2:Math.max(2,b.tracks.size()+1);
            for(var track:b.tracks)if(track.reflectedUntil>mc.level.getGameTime())streams++;
            double exposure=LightningStyle.budget(streams);
            Vec3 other=(first&&p instanceof Player player?ForceHandPose.camera(player,pt,(int)-dir,power):ForceHandPose.world(p,pt,(int)-dir,power,false)).subtract(cam);
            for(int index=0;index<b.tracks.size();index++){
                if(b.age<4 && index>0)break;
                Track track=b.tracks.get(index);
                Vec3 end=track.previousEnd.lerp(track.end,blend).subtract(cam);
                long seed=p.getId()*31L+track.id*131L;
                // Two main streams for priority target; one stream per extra target.
                LightningModel.draw(event.getPoseStack(),out,core,index%2==0?from:other,end,seed,flicker,b.age<4,exposure);
                if(index==0)LightningModel.draw(event.getPoseStack(),out,core,other,end,seed+79,flicker,b.age<4,exposure);
                if(track.reflectedUntil>mc.level.getGameTime()){
                    Vec3 back=first?from.lerp(other,.5).add(0,-.09,0):p.getEyePosition(pt).subtract(cam).add(0,-.42,0);
                    LightningModel.draw(event.getPoseStack(),out,core,end,back,seed+173,flicker,false,exposure*.8);
                }
            }
        });
        buffers.endBatch(type);
        }
        if(mc.level!=null)ForceLightField.draw(mc.level,event,buffers);
        } finally {stack.popPose();}
    }
}

