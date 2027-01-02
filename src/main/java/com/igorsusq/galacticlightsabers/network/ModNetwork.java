package com.igorsusq.galacticlightsabers.network;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.combat.CombatForm;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class ModNetwork {
    private static final String PROTOCOL="28";
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GalacticLightsabers.MOD_ID,"main"),()->PROTOCOL,PROTOCOL::equals,PROTOCOL::equals);
    private record Contact(double x,double y,double z,int kind,int attacker,int defender){}
    private static void sendContact(net.minecraft.world.entity.LivingEntity defender,
            net.minecraft.world.entity.LivingEntity attacker,net.minecraft.world.phys.Vec3 point,int kind){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->defender),
                new Contact(point.x,point.y,point.z,kind,attacker.getId(),defender.getId()));
    }
    public static void contact(net.minecraft.world.entity.LivingEntity defender,net.minecraft.world.entity.LivingEntity attacker,boolean strong){
        var point=defender.getEyePosition().lerp(attacker.getEyePosition(),strong?.5:.36).add(0,-.33,0);
        sendContact(defender,attacker,point,strong?1:0);
    }
    public static void hit(net.minecraft.world.entity.LivingEntity defender,net.minecraft.world.entity.LivingEntity attacker){
        var box=defender.getBoundingBox();
        var point=box.clip(attacker.getEyePosition(),box.getCenter()).orElse(box.getCenter());
        sendContact(defender,attacker,point,2);
    }
    private record PushWave(double x,double y,double z,double dx,double dy,double dz,boolean radial,long start){}
    public static void pushWave(net.minecraft.world.entity.LivingEntity caster,
            net.minecraft.world.phys.Vec3 origin,net.minecraft.world.phys.Vec3 direction){
        pushWave(caster,origin,direction,false);
    }
    public static void pushWave(net.minecraft.world.entity.LivingEntity caster,
            net.minecraft.world.phys.Vec3 origin,net.minecraft.world.phys.Vec3 direction,boolean radial){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->caster),
                new PushWave(origin.x,origin.y,origin.z,direction.x,direction.y,direction.z,radial,caster.level().getGameTime()));
    }
    private record KasiGuard(boolean held){}
    public static void kasiGuard(boolean held){CHANNEL.sendToServer(new KasiGuard(held));}
    private record Pose(int id,int kind,long start){}
    public static void pose(net.minecraft.world.entity.LivingEntity e,int kind,long start){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->e),new Pose(e.getId(),kind,start));
    }
    private record Belt(int id,ItemStack first,ItemStack second){}
    public static void belt(ServerPlayer player,ItemStack first,ItemStack second){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(()->player),new Belt(player.getId(),first,second));
    }
    private record Bind(int entity,boolean active){}
    public static void bind(net.minecraft.world.entity.LivingEntity e,boolean active){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->e),new Bind(e.getId(),active));
    }
    private record TechniqueInput(int kind){}
    private record TechniqueCue(int entity,int kind){}
    public static void technique(int kind){CHANNEL.sendToServer(new TechniqueInput(kind));}
    public static void techniqueCue(net.minecraft.world.entity.LivingEntity e,int kind){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->e),new TechniqueCue(e.getId(),kind));
    }
    public static void register(){
        CHANNEL.messageBuilder(Bind.class,17,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeVarInt(p.entity).writeBoolean(p.active))
                .decoder(b->new Bind(b.readVarInt(),b.readBoolean()))
                .consumerMainThread((p,c)->com.igorsusq.galacticlightsabers.client.ClientForgeEvents.bind(p.entity,p.active)).add();
        CHANNEL.messageBuilder(TechniqueInput.class,15,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeByte(p.kind)).decoder(b->new TechniqueInput(b.readUnsignedByte()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)com.igorsusq.galacticlightsabers.combat.CombatTechnique.request(player,p.kind);}).add();
        CHANNEL.messageBuilder(TechniqueCue.class,16,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeVarInt(p.entity).writeByte(p.kind)).decoder(b->new TechniqueCue(b.readVarInt(),b.readUnsignedByte()))
                .consumerMainThread((p,c)->com.igorsusq.galacticlightsabers.client.TechniqueClient.receive(p.entity,p.kind)).add();
        CHANNEL.messageBuilder(Belt.class,14,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeVarInt(p.id).writeItem(p.first).writeItem(p.second))
                .decoder(b->new Belt(b.readVarInt(),b.readItem(),b.readItem()))
                .consumerMainThread((p,c)->com.igorsusq.galacticlightsabers.client.SaberHolster.remote(p.id,p.first,p.second)).add();
        CHANNEL.messageBuilder(Pose.class,13,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeInt(p.id).writeInt(p.kind).writeLong(p.start))
                .decoder(b->new Pose(b.readInt(),b.readInt(),b.readLong()))
                .consumerMainThread((p,c)->com.igorsusq.galacticlightsabers.client.ForcePose.receive(p.id,p.kind,p.start)).add();
        CHANNEL.messageBuilder(KasiGuard.class,12,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeBoolean(p.held)).decoder(b->new KasiGuard(b.readBoolean()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)
                    com.igorsusq.galacticlightsabers.combat.TerasKasi.guard(player,p.held);}).add();
        CHANNEL.messageBuilder(PushWave.class,11,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z)
                        .writeDouble(p.dx).writeDouble(p.dy).writeDouble(p.dz).writeBoolean(p.radial).writeLong(p.start))
                .decoder(b->new PushWave(b.readDouble(),b.readDouble(),b.readDouble(),
                        b.readDouble(),b.readDouble(),b.readDouble(),b.readBoolean(),b.readLong()))
                .consumerMainThread((p,c)->com.igorsusq.galacticlightsabers.client.ForcePushWave.spawn(
                        p.x,p.y,p.z,p.dx,p.dy,p.dz,p.radial,p.start)).add();
        CHANNEL.messageBuilder(Contact.class,10,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z).writeByte(p.kind);b.writeVarInt(p.attacker);b.writeVarInt(p.defender);})
                .decoder(b->new Contact(b.readDouble(),b.readDouble(),b.readDouble(),b.readUnsignedByte(),b.readVarInt(),b.readVarInt()))
                .consumerMainThread((p,c)->{
                    if(p.kind==2)com.igorsusq.galacticlightsabers.client.ClientForgeEvents.wound(p.defender,p.attacker);
                    com.igorsusq.galacticlightsabers.client.BladeEffects.contact(p.x,p.y,p.z,p.kind,p.attacker,p.defender);
                }).add();
        CHANNEL.messageBuilder(ToggleLightsaberPacket.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleLightsaberPacket::encode).decoder(ToggleLightsaberPacket::decode)
                .consumerMainThread(ToggleLightsaberPacket::handle).add();
        CHANNEL.messageBuilder(SetCombatFormPacket.class,1,NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetCombatFormPacket::encode).decoder(SetCombatFormPacket::decode)
                .consumerMainThread(SetCombatFormPacket::handle).add();
        CHANNEL.messageBuilder(SyncCombatFormPacket.class,2,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncCombatFormPacket::encode).decoder(SyncCombatFormPacket::decode)
                .consumerMainThread(SyncCombatFormPacket::handle).add();
        CHANNEL.messageBuilder(GuardImpactPacket.class,3,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GuardImpactPacket::encode).decoder(GuardImpactPacket::decode)
                .consumerMainThread(GuardImpactPacket::handle).add();
        CHANNEL.messageBuilder(Request.class,4,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeInt(p.target)).decoder(b->new Request(b.readInt()))
                .consumerMainThread((p,c)->{
                    ServerPlayer sender=c.get().getSender();
                    if(sender!=null) com.igorsusq.galacticlightsabers.combat.SaberStrikes.begin(sender,p.target);
                }).add();
        CHANNEL.messageBuilder(Strike.class,5,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeInt(p.entity); b.writeByte(p.form); b.writeByte(p.cut);})
                .decoder(b->new Strike(b.readInt(),b.readByte(),b.readByte()))
                .consumerMainThread((p,c)->{
                    com.igorsusq.galacticlightsabers.client.ClientForgeEvents.strike(p.entity,CombatForm.safe(p.form),p.cut);
                }).add();
        CHANNEL.messageBuilder(Command.class,6,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeByte(p.action)).decoder(b->new Command(b.readByte()))
                .consumerMainThread((p,c)->{
                    var player=c.get().getSender();
                    if(player!=null) com.igorsusq.galacticlightsabers.combat.ForcePower.input(player,p.action);
                }).add();
        CHANNEL.messageBuilder(Arc.class,7,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Arc::encode).decoder(Arc::decode)
                .consumerMainThread((p,c)->{
                    com.igorsusq.galacticlightsabers.client.ForceClient.arcs(p.id,p.targets,p.ticks,p.mode);
                }).add();
        CHANNEL.messageBuilder(Energy.class,9,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeByte(p.value)).decoder(b->new Energy(b.readUnsignedByte()))
                .consumerMainThread((p,c)->{com.igorsusq.galacticlightsabers.client.ForceClient.energy=p.value;}).add();
        CHANNEL.messageBuilder(Side.class,8,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->b.writeByte(p.value).writeByte(p.ability)).decoder(b->new Side(b.readByte(),b.readByte()))
                .consumerMainThread((p,c)->{
                    com.igorsusq.galacticlightsabers.client.ForceClient.selection(p.value,p.ability);
                }).add();
    }
    public static void force(int action){CHANNEL.sendToServer(new Command(action));}
    private record Command(int action) {}
    public record ArcTarget(int id,net.minecraft.world.phys.Vec3 end,boolean reflected){}
    private record Arc(int id,java.util.List<ArcTarget> targets,int ticks,int mode){
        static void encode(Arc p,FriendlyByteBuf b){
            b.writeInt(p.id).writeInt(p.ticks).writeByte(p.mode);
            b.writeVarInt(p.targets.size());
            for(var t:p.targets)b.writeInt(t.id).writeDouble(t.end.x).writeDouble(t.end.y).writeDouble(t.end.z).writeBoolean(t.reflected);
        }
        static Arc decode(FriendlyByteBuf b){
            int id=b.readInt(),ticks=b.readInt(),mode=b.readByte(),count=b.readVarInt();
            if(count<0||count>6)throw new IllegalArgumentException("Invalid Force arc count");
            var list=new java.util.ArrayList<ArcTarget>(count);
            for(int i=0;i<count;i++)list.add(new ArcTarget(b.readInt(),new net.minecraft.world.phys.Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readBoolean()));
            return new Arc(id,java.util.List.copyOf(list),ticks,mode);
        }
    }
    public static void arc(ServerPlayer p,net.minecraft.world.phys.Vec3 v,int ticks,int mode){
        arcs(p,java.util.List.of(new ArcTarget(-1,v,mode==2)),ticks,mode);
    }
    public static void arcs(net.minecraft.world.entity.LivingEntity p,java.util.List<ArcTarget> targets,int ticks,int mode){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new Arc(p.getId(),java.util.List.copyOf(targets),ticks,mode));
    }
    public static void side(ServerPlayer p,int side,int ability){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Side(side,ability));}
    private record Energy(int value){}
    public static void energy(ServerPlayer p,int value){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Energy(value));}
    private record Side(int value,int ability) {}
    private record Request(int target) {}
    private record Strike(int entity,int form,int cut) {}
    public static void requestStrike(int id){ CHANNEL.sendToServer(new Request(id)); }
    public static void strike(ServerPlayer player,CombatForm form,int cut){
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->player),
                new Strike(player.getId(),form.ordinal(),cut));
    }
    public static void guardImpact(net.minecraft.world.entity.LivingEntity entity, boolean parry) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->entity),
                new GuardImpactPacket(entity.getId(),parry));
    }
    public static class GuardImpactPacket {
        private final int entity;
        private final boolean parry;
        GuardImpactPacket(int entity, boolean parry) { this.entity=entity; this.parry=parry; }
        static void encode(GuardImpactPacket p, FriendlyByteBuf b) { b.writeVarInt(p.entity); b.writeBoolean(p.parry); }
        static GuardImpactPacket decode(FriendlyByteBuf b) { return new GuardImpactPacket(b.readVarInt(),b.readBoolean()); }
        static void handle(GuardImpactPacket p,Supplier<NetworkEvent.Context> c) {
            var level=Minecraft.getInstance().level;
            if(level!=null && level.getEntity(p.entity) instanceof net.minecraft.world.entity.LivingEntity living)
                com.igorsusq.galacticlightsabers.client.ClientForgeEvents.guardImpact(living,p.parry);
        }
    }
    public static void sendToggle(boolean rear){CHANNEL.sendToServer(new ToggleLightsaberPacket(rear));}
    public static void sendCombatForm(int id){CHANNEL.sendToServer(new SetCombatFormPacket(id));}
    public static void syncCombatForm(ServerPlayer source,ServerPlayer recipient){
        int id=CombatForm.safeId(source.getPersistentData().getString(CombatForm.TAG));
        CHANNEL.send(PacketDistributor.PLAYER.with(()->recipient),new SyncCombatFormPacket(source.getId(),id));
    }
    public static class ToggleLightsaberPacket{
        private final boolean rear;
        public ToggleLightsaberPacket(boolean rear){this.rear=rear;}
        static void encode(ToggleLightsaberPacket p,FriendlyByteBuf b){b.writeBoolean(p.rear);}
        static ToggleLightsaberPacket decode(FriendlyByteBuf b){return new ToggleLightsaberPacket(b.readBoolean());}
        static void handle(ToggleLightsaberPacket p,Supplier<NetworkEvent.Context> c){
            ServerPlayer player=c.get().getSender();
            if(player==null||!player.isAlive()||player.isSpectator())return;
            ItemStack stack=player.getMainHandItem();
            if(!(stack.getItem() instanceof LightsaberItem saber)||LightsaberItem.inFlight(stack))return;
            if(p.rear&&!saber.isStaff())return;
            long previous=LightsaberItem.transitionTick(stack,p.rear);
            if(previous!=Long.MIN_VALUE&&player.level().getGameTime()-previous<2)return;
            boolean active=p.rear?!LightsaberItem.rearActive(stack):!LightsaberItem.frontActive(stack);
            boolean guarding=com.igorsusq.galacticlightsabers.combat.SaberGuard.raised(player);
            if (!active||saber.isStaff()) com.igorsusq.galacticlightsabers.combat.SaberStrikes.interrupt(player);
            if(p.rear)LightsaberItem.setRearActive(stack,active,player.level().getGameTime());
            else LightsaberItem.setActive(stack,active,player.level().getGameTime());
            if(guarding&&!LightsaberItem.isActive(stack))player.stopUsingItem();
            ItemStack off=player.getOffhandItem();
            if(off.getItem() instanceof LightsaberItem&&!LightsaberItem.staff(stack)&&!LightsaberItem.staff(off))
                LightsaberItem.setActive(off,active,player.level().getGameTime());
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }
    public static class SetCombatFormPacket{
        private final int id;
        public SetCombatFormPacket(int id){this.id=id;}
        static void encode(SetCombatFormPacket p,FriendlyByteBuf b){b.writeVarInt(p.id);}
        static SetCombatFormPacket decode(FriendlyByteBuf b){return new SetCombatFormPacket(b.readVarInt());}
        static void handle(SetCombatFormPacket p,Supplier<NetworkEvent.Context> c){
            ServerPlayer player=c.get().getSender();
            if(player==null||!player.isAlive()||player.isSpectator()||p.id<0||p.id>=CombatForm.values().length||CombatForm.safe(p.id)==CombatForm.STAFF)return;
            player.getPersistentData().putString(CombatForm.TAG,CombatForm.safe(p.id).name());
            com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.refresh(player);
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->player),
                    new SyncCombatFormPacket(player.getId(),p.id));
        }
    }
    public static class SyncCombatFormPacket{
        private final int entity,id;
        public SyncCombatFormPacket(int entity,int id){this.entity=entity;this.id=id;}
        static void encode(SyncCombatFormPacket p,FriendlyByteBuf b){b.writeVarInt(p.entity);b.writeVarInt(p.id);}
        static SyncCombatFormPacket decode(FriendlyByteBuf b){return new SyncCombatFormPacket(b.readVarInt(),b.readVarInt());}
        static void handle(SyncCombatFormPacket p,Supplier<NetworkEvent.Context> c){
            if(p.id<0||p.id>=CombatForm.values().length)return;
            var level=Minecraft.getInstance().level;
            if(level!=null&&level.getEntity(p.entity)!=null)
                level.getEntity(p.entity).getPersistentData().putString(CombatForm.TAG,CombatForm.safe(p.id).name());
        }
    }
    private ModNetwork(){}
}


