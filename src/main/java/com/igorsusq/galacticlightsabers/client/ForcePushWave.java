package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import static com.igorsusq.galacticlightsabers.combat.ForceConeRules.*;

/** A depth-tested spherical wavefront; its source and aim are fixed at cast time. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class ForcePushWave {
    private static final int SEGMENTS=64, BANDS=16, MAX_WAVES=12;
    private static double life(Wave w){return (w.radial?RADIAL_REACH:PUSH_REACH)/SPEED;}
    private static Matrix4f worldView;
    private static final List<Wave> waves=new ArrayList<>();
    private static ClientLevel world;
    private static ShaderInstance shader;
    private static TextureTarget scene;
    private static boolean captureFailed;
    private static final org.slf4j.Logger LOG=LogUtils.getLogger();
    private record Wave(Vec3 origin,Vec3 axis,Vec3 right,Vec3 up,long start,boolean radial){}
    private ForcePushWave(){}

    @Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        @SubscribeEvent public static void register(RegisterShadersEvent event){
            shader=null;
            captureFailed=false;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GalacticLightsabers.MOD_ID,"force_push"),
                        DefaultVertexFormat.POSITION_COLOR_TEX),loaded->shader=loaded);
            } catch(IOException | RuntimeException e){
                LOG.warn("Force push refraction unavailable; using translucent wave",e);
            }
        }
    }

    private static void setWorld(ClientLevel level){
        if(world==level)return;
        waves.clear();
        worldView=null;
        world=level;
        if(scene!=null){scene.destroyBuffers();scene=null;}
    }

    public static void spawn(double x,double y,double z,double dx,double dy,double dz,boolean radial,long start){
        var level=Minecraft.getInstance().level;
        setWorld(level);
        if(level==null || !Double.isFinite(x+y+z+dx+dy+dz))return;
        Vec3 axis=new Vec3(dx,dy,dz).normalize();
        if(axis.lengthSqr()<.9)return;
        Vec3 reference=Math.abs(axis.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0);
        Vec3 right=axis.cross(reference).normalize();
        Vec3 up=right.cross(axis).normalize();
        if(waves.size()>=MAX_WAVES)waves.remove(0);
        waves.add(new Wave(new Vec3(x,y,z),axis,right,up,start,radial));
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        setWorld(Minecraft.getInstance().level);
        if(world!=null)waves.removeIf(w->world.getGameTime()-w.start>=life(w));
    }

    // Shaderpacks own their own framebuffers; never blit into them.
    // If the optional API cannot be resolved, use the conservative fallback.
    private static boolean shaderPack(){
        var mods=ModList.get();
        if(!(mods.isLoaded("oculus")||mods.isLoaded("iris")||mods.isLoaded("optifine"))){
            try {Class.forName("net.optifine.Config",false,ForcePushWave.class.getClassLoader());return true;}
            catch(ClassNotFoundException | LinkageError ignored){return false;}
        }
        try {
            Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance=api.getMethod("getInstance").invoke(null);
            return Boolean.TRUE.equals(api.getMethod("isShaderPackInUse").invoke(instance));
        } catch(ReflectiveOperationException | LinkageError | RuntimeException ignored){return true;}
    }

    private static boolean capture(Minecraft mc){
        if(shader==null||captureFailed||shaderPack())return false;
        var main=mc.getMainRenderTarget();
        int oldRead=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int oldDraw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        if(oldDraw!=main.frameBufferId || main.width<=0 || main.height<=0)return false;
        int previousTexture=RenderSystem.getShaderTexture(0);
        try {
            if(scene==null)scene=new TextureTarget(main.width,main.height,false,Minecraft.ON_OSX);
            else if(scene.width!=main.width||scene.height!=main.height)
                scene.resize(main.width,main.height,Minecraft.ON_OSX);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,scene.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0,0,main.width,main.height,0,0,scene.width,scene.height,
                    GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
            var uniform=shader.getUniform("ScreenSize");
            if(uniform==null)throw new IllegalStateException("Missing Force push ScreenSize uniform");
            uniform.set((float)main.width,(float)main.height);
            return true;
        } catch(RuntimeException | LinkageError e){
            captureFailed=true;
            LOG.warn("Force push framebuffer copy failed; using translucent wave",e);
            return false;
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,oldRead);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,oldDraw);
            RenderSystem.setShaderTexture(0,previousTexture);
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        // AFTER_LEVEL may carry a different pose stack from the world passes.
        // Capture the actual world-to-view rotation used for entities and terrain.
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS){
            worldView=new Matrix4f(event.getPoseStack().last().pose());
            return;
        }
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var mc=Minecraft.getInstance();
        if(mc.level!=world || world==null)return;
        Vec3 camera=event.getCamera().getPosition();
        double now=world.getGameTime()+event.getPartialTick();
        boolean visible=waves.stream().anyMatch(w->w.origin.distanceToSqr(camera)<4096 && now-w.start<life(w));
        var fields=new ArrayList<Field>();
        ForcePose.fields(now,(entity,stasis)->{
            if(entity.distanceToSqr(camera)<4096)
                fields.add(new Field(entity.getPosition(event.getPartialTick()).add(0,entity.getBbHeight()*.5,0),
                        entity.getBbWidth()*.82+.13,entity.getBbHeight()*.59,stasis));
        });
        if(!visible&&fields.isEmpty())return;
        boolean refract=capture(mc);
        int previousTexture=RenderSystem.getShaderTexture(0);
        ShaderInstance previousShader=RenderSystem.getShader();
        boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend=GL11.glIsEnabled(GL11.GL_BLEND),
                cull=GL11.glIsEnabled(GL11.GL_CULL_FACE), depthWrite=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        try {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if(refract){
                RenderSystem.setShader(()->shader);
                RenderSystem.setShaderTexture(0,scene.getColorTextureId());
            }else RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b=Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS,refract?DefaultVertexFormat.POSITION_COLOR_TEX:DefaultVertexFormat.POSITION_COLOR);
            Matrix4f pose=worldView==null?event.getPoseStack().last().pose():worldView;
            for(var wave:waves){
                double age=now-wave.start;
                if(age<0||age>=life(wave)||wave.origin.distanceToSqr(camera)>=4096)continue;
                double t=age/life(wave);
                double radius=age*SPEED;
                float fade=(float)(Math.min(1,.32+age*.9)*Math.min(1,(1-t)*5));
                mesh(b,pose,wave,camera,radius,fade,refract);
            }
            for(Field f:fields)field(b,pose,f,camera,now,refract);
            BufferUploader.drawWithShader(b.end());
        } finally {
            RenderSystem.setShaderTexture(0,previousTexture);
            RenderSystem.setShader(()->previousShader);
            RenderSystem.depthMask(depthWrite);
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private record Field(Vec3 center,double width,double height,boolean stasis){}
    private static void field(BufferBuilder b,Matrix4f pose,Field f,Vec3 camera,double now,boolean refract){
        for(int i=0;i<32;i++)for(int j=0;j<20;j++)for(int k=0;k<4;k++){
            double a=(i+(k==1||k==2?1:0))*Math.PI/16;
            double v=(j+(k>=2?1:0))/20.0;
            double r=f.width*Math.sin(Math.PI*v)*(1+.035*Math.sin(a*3+now*.27+v*12));
            Vec3 q=f.center.subtract(camera).add(r*Math.cos(a),-f.height*Math.cos(Math.PI*v),r*Math.sin(a));
            float alpha=(float)((f.stasis?.58:.25)*Math.sin(v*Math.PI));
            var vertex=b.vertex(pose,(float)q.x,(float)q.y,(float)q.z);
            if(refract)vertex.color(f.stasis?.25F:1F,.9F,1F,alpha).uv((float)(a/6.283),(float)(v+.06*Math.sin(now*.23+a*2))).endVertex();
            else vertex.color(.39F,.73F,1F,alpha*.24F).endVertex();
        }
    }

    private static void mesh(BufferBuilder b,Matrix4f pose,Wave wave,Vec3 camera,
                             double radius,float fade,boolean refract){
        for(int i=0;i<SEGMENTS;i++){
            double a=2*Math.PI*i/SEGMENTS, next=2*Math.PI*(i+1)/SEGMENTS;
            for(int j=0;j<BANDS;j++){
                double v0=(double)j/BANDS,v1=(double)(j+1)/BANDS;
                vertex(b,pose,wave,camera,radius,a,v0,fade,refract);
                vertex(b,pose,wave,camera,radius,next,v0,fade,refract);
                vertex(b,pose,wave,camera,radius,next,v1,fade,refract);
                vertex(b,pose,wave,camera,radius,a,v1,fade,refract);
            }
        }
    }

    private static void vertex(BufferBuilder b,Matrix4f pose,Wave wave,Vec3 camera,
                               double radius,double azimuth,double v,float fade,boolean refract){
        // Identical refraction material, two meshes: a 60-degree cap and
        // a continuous 360-degree horizontal wave around the caster.
        Vec3 point;
        float envelope;
        if(wave.radial){
            double elevation=(v-.5)*2*Math.asin(Math.min(.95,
                    com.igorsusq.galacticlightsabers.combat.ForceConeRules.RADIAL_HALF_HEIGHT/
                            Math.max(radius,.001)));
            double horizontal=radius*Math.cos(elevation);
            point=wave.origin.add(Math.cos(azimuth)*horizontal,radius*Math.sin(elevation),
                    Math.sin(azimuth)*horizontal).subtract(camera);
            envelope=(float)Math.pow(Math.max(0,1-Math.pow(2*v-1,2)),.55);
        }else{
            double theta=Math.toRadians(com.igorsusq.galacticlightsabers.combat.ForceConeRules.PUSH_HALF_ANGLE)*v;
            Vec3 radial=wave.right.scale(Math.cos(azimuth)).add(wave.up.scale(Math.sin(azimuth)));
            point=wave.origin.add(wave.axis.scale(radius*Math.cos(theta)))
                    .add(radial.scale(radius*Math.sin(theta))).subtract(camera);
            envelope=(float)Math.pow(Math.max(0,1-v*v),.55);
        }
        float ring=(float)(.22+.73*Math.exp(-Math.pow((v-.67)/.17,2))
                +.42*Math.exp(-Math.pow((v-.24)/.16,2)));
        float alpha=fade*envelope*ring;
        if(refract)b.vertex(pose,(float)point.x,(float)point.y,(float)point.z)
                .color(1F,1F,1F,alpha).uv((float)(azimuth/(2*Math.PI)),(float)v).endVertex();
        else b.vertex(pose,(float)point.x,(float)point.y,(float)point.z)
                .color(.72F,.85F,.92F,alpha*.34F).endVertex();
    }
}
