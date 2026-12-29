package com.igorsusq.galacticlightsabers.client;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public class LightTest {
    public static void main(String[] args) {
        List<Long> dirty = new ArrayList<>();
        var engine = (LayerLightEventListener)Proxy.newProxyInstance(LightTest.class.getClassLoader(),
                new Class[]{LayerLightEventListener.class}, (proxy,method,params)-> {
                    if(method.getName().equals("getLightValue")) return 0;
                    if(method.getName().equals("checkBlock")) dirty.add(((BlockPos)params[0]).asLong());
                    return null;
                });
        long a=BlockPos.asLong(0,68,-50), b=BlockPos.asLong(1,68,-50);
        var map=new Long2IntOpenHashMap();
        BladeLights.add(map,a,1);
        BladeLights.add(map,a,.5F);
        BladeLights.publish(engine,map,false);
        assert dirty.equals(List.of(a)) && BladeLights.emission(engine,a)==14;
        assert BladeLights.emission(new Object(),a)==0;
        dirty.clear();
        BladeLights.publish(engine,map,false);
        assert dirty.isEmpty();
        BladeLights.publish(engine,map,true);
        assert dirty.equals(List.of(a));
        dirty.clear();
        map=new Long2IntOpenHashMap();
        BladeLights.add(map,b,1);
        BladeLights.add(map,a,.5F);
        BladeLights.publish(engine,map,false);
        assert dirty.size()==2 && dirty.contains(a) && dirty.contains(b);
        assert BladeLights.emission(engine,a)==7 && BladeLights.emission(engine,b)==14;
        dirty.clear();
        BladeLights.publish(engine,new Long2IntOpenHashMap(),false);
        assert dirty.size()==2 && BladeLights.emission(engine,b)==0 && BladeLights.emission(engine,a)==0;
        BladeLights.publish(null,new Long2IntOpenHashMap(),false);
        System.out.println("Light: overlap, motion, fade, cleanup, relight and server isolation OK");
    }
}
