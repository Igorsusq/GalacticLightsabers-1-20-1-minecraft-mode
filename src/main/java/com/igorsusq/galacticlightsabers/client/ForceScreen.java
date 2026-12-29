package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.igorsusq.galacticlightsabers.client.CombatFormScreen.*;

final class ForceScreen extends Screen {
    private int choice=Math.max(1,ForceClient.side);
    private static final int GOLD=0xffe2c17a;
    ForceScreen(){super(Component.literal("Сторона Силы"));}
    public boolean isPauseScreen(){return false;}
    private int radius(){return Math.min(140,Math.min(width/2-12,height/2-34));}
    public void render(GuiGraphics g,int mx,int my,float pt){
        int x=width/2,y=height/2,r=radius();
        g.fillGradient(0,0,width,height,0xe9081420,0xf20a101a);
        g.drawCenteredString(font,"СТОРОНА СИЛЫ",x,y-r-21,GOLD);
        for(int i=-r;i<=r;i++){
            int h=(int)Math.sqrt(r*r-i*i);
            g.fill(x+i,y-h,x+i+1,y+h,i<0?(choice==1?0xff194368:0xff15283b):(choice==2?0xff592537:0xff2b1d2b));
        }
        circle(g,x,y,r,GOLD,2);circle(g,x,y,r-5,0xff536b7d,1);
        line(g,x,y-r,x,y+r,GOLD);
        for(int i=1;i<=2;i++){
            int cx=x+(i==1?-1:1)*r*2/3,c=i==1?0xff88e4ff:0xffff8188;
            for(int j=-1;j<=1;j++){
                line(g,cx+j*10,y-24,cx+j*4,y-12,c);
                line(g,cx+j*4,y-12,cx,y-6,c);
            }
            g.drawCenteredString(font,i==1?"ДЖЕДАЙ":"СИТХ",cx,y+4,choice==i?GOLD:0xffbbc6d0);
            g.drawCenteredString(font,i==1?"Свет":"Тьма",cx,y+18,c);
        }
        for(int j=-24;j<=24;j++){int h=(int)Math.sqrt(576-j*j);g.fill(x+j,y-h,x+j+1,y+h,0xff101d29);}
        circle(g,x,y,24,GOLD,1);g.drawCenteredString(font,"ВЫБОР",x,y-4,GOLD);
        g.drawCenteredString(font,choice==1?"Джедай  •  Способности пока не открыты":"Ситх  •  Молнии Силы",x,y+r+7,GOLD);
        g.drawCenteredString(font,"← / →   Выбор     Enter   Принять     Esc   Назад",x,y+r+19,0xffb5c0c9);
    }
    private void accept(){ModNetwork.force(choice);onClose();}
    public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;
        double d=Math.hypot(x-width/2,y-height/2);
        if(d<=24)accept();else if(d<=radius())choice=x<width/2?1:2;
        return true;
    }
    public boolean keyPressed(int key,int scan,int mods){
        if(key==257||key==335)accept();
        else if(key==263||key==262)choice=key==263?1:2;
        else return super.keyPressed(key,scan,mods);
        return true;
    }
}
