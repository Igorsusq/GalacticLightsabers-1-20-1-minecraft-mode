import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
class ShaderMaps {
 public static void main(String[] args) throws Exception {
   var dir=new File(args[0]);
   for(String color:new String[]{"blue","green","red","purple"}) for(String layer:new String[]{"core","glow"}) {
     var id="blade_"+color+"_"+layer;
     var base=ImageIO.read(new File(dir,id+".png"));
     int emission=layer.equals("core")?254:184;
     for(String suffix:new String[]{"_s","_n"}) {
       var map=new BufferedImage(base.getWidth(),base.getHeight(), BufferedImage.TYPE_INT_ARGB);
       int rgba=suffix.equals("_s") ? (emission<<24)|0x000a00 : 0xff8080ff;
       for(int x=0;x<map.getWidth();x++)for(int y=0;y<map.getHeight();y++)map.setRGB(x,y,rgba);
       ImageIO.write(map,"png",new File(dir,id+suffix+".png"));
     }
   }
 }
}
