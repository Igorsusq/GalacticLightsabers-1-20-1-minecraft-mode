package com.igorsusq.galacticlightsabers.client;

import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class TrailSettings {
    private static TrailStyle current;
    private static Path file(){return FMLPaths.CONFIGDIR.get().resolve("galacticlightsabers-trail.txt");}
    public static TrailStyle style(){
        if(current==null){
            // Cinematic is the first-run default; an explicit user preference is preserved.
            current=TrailStyle.CINEMATIC;
            try{
                if(Files.isRegularFile(file()))current=TrailStyle.valueOf(Files.readString(file()).strip().toUpperCase(Locale.ROOT));
            }catch(java.io.IOException|IllegalArgumentException ignored){}
        }
        return current;
    }
    static TrailStyle cycle(){
        current=style().next();
        try{
            Files.createDirectories(file().getParent());
            Files.writeString(file(),current.name());
        }catch(java.io.IOException e){
            com.mojang.logging.LogUtils.getLogger().warn("Could not save lightsaber trail preference",e);
        }
        return current;
    }
}
