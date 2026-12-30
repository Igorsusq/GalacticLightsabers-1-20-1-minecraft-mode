package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.ForceSelection;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Rectangular selector using the same navy, steel and gold palette as the existing menus. */
final class ForceAbilityScreen extends Screen {
    private static final int GOLD=0xffe2c17a,MUTED=0xffb5c0c9,STEEL=0xff536b7d;
    private int choice=ForceClient.ability;

    ForceAbilityScreen(){super(tr("title"));}
    private static Component tr(String key){return Component.translatable("gui.galacticlightsabers.abilities."+key);}
    @Override public boolean isPauseScreen(){return false;}
    private int panelW(){return Math.min(540,width-20);}
    private int panelH(){return Math.min(width>=430?188:268,height-20);}
    private int left(){return (width-panelW())/2;}
    private int top(){return (height-panelH())/2;}
    private int cols(){return width>=430?4:2;}
    private int cardW(){return (panelW()-24-(cols()-1)*8)/cols();}
    private int cardX(int id){return left()+12+((id-1)%cols())*(cardW()+8);}
    private int cardY(int id){return top()+43+((id-1)/cols())*(cardH()+5); }
    private int cardH(){return (panelH()-83-(cols()==2?5:0))/(cols()==2?2:1); }
    private boolean available(int id){return ForceSelection.available(ForceClient.side,id);}
    private static boolean inside(double x,double y,int l,int t,int w,int h){
        return x>=l&&x<l+w&&y>=t&&y<t+h;
    }
    private void normalize(){if(!available(choice))choice=ForceSelection.resolve(ForceClient.side,ForceClient.ability);}

    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        normalize();
        g.fillGradient(0,0,width,height,0xe9081420,0xf20a101a);
        int x=left(),y=top(),w=panelW(),h=panelH();
        g.fill(x,y,x+w,y+h,0xef101d29);
        g.renderOutline(x,y,w,h,STEEL);
        g.renderOutline(x+4,y+4,w-8,h-8,0xff253b50);
        for(int dx:new int[]{0,w-1})for(int dy:new int[]{0,h-1}){
            int sx=dx==0?1:-1,sy=dy==0?1:-1;
            CombatFormScreen.line(g,x+dx,y+dy,x+dx+sx*12,y+dy,GOLD);
            CombatFormScreen.line(g,x+dx,y+dy,x+dx,y+dy+sy*12,GOLD);
        }
        g.drawCenteredString(font,tr("title"),width/2,y+12,GOLD);
        int side=ForceClient.side;
        int accent=side==ForceSelection.SITH?0xffff8188:side==ForceSelection.JEDI?0xff88e4ff:MUTED;
        g.drawCenteredString(font,tr(side==ForceSelection.SITH?"sith":side==ForceSelection.JEDI?"jedi":"none"),width/2,y+26,accent);
        for(int id=1;id<=4;id++)drawCard(g,id,mx,my);
        int bx=width/2-62,by=y+h-31;
        boolean hover=inside(mx,my,bx,by,124,18);
        g.fill(bx,by,bx+124,by+18,hover?0xff31495b:0xff253b50);
        g.renderOutline(bx,by,124,18,hover?GOLD:STEEL);
        g.drawCenteredString(font,tr(side==ForceSelection.NONE?"choose_side":"apply"),width/2,by+5,GOLD);
        g.drawCenteredString(font,tr("hint"),width/2,y+h-10,MUTED);
    }

    private void drawCard(GuiGraphics g,int id,int mx,int my){
        int x=cardX(id),y=cardY(id),w=cardW(),h=cardH(),cx=x+w/2;
        boolean unlocked=available(id),selected=unlocked&&choice==id;
        boolean hover=unlocked&&inside(mx,my,x,y,w,h);
        int accent=id==ForceSelection.PUSH?0xff88e4ff:id==ForceSelection.TELEKINESIS?0xffdfc18d:0xff9aa9ff;
        g.fill(x,y,x+w,y+h,!unlocked?0xff171e29:selected?0xff194368:hover?0xff253b50:0xff182b3b);
        g.renderOutline(x,y,w,h,selected||hover?GOLD:STEEL);
        int cy=y+Math.max(14,h/4);
        int color=unlocked?accent:0xff53616b;
        if(id==ForceSelection.PUSH){
            for(int r:new int[]{8,15,22}){
                int lastX=cx,lastY=cy-r;
                for(int d=-90;d<=90;d+=10){
                    double a=Math.toRadians(d);
                    int nx=cx+(int)(r*Math.cos(a))-5,ny=cy+(int)(r*Math.sin(a));
                    CombatFormScreen.line(g,lastX,lastY,nx,ny,color);lastX=nx;lastY=ny;
                }
            }
        }else if(id==ForceSelection.TELEKINESIS){
            for(int[] block:new int[][]{{-15,-2,11},{-5,-14,12},{5,-3,13},{-3,7,10}}){
                int bx=cx+block[0],by=cy+block[1],size=block[2];
                g.fill(bx,by,bx+size,by+size,unlocked?0xff514a41:0xff262e35);
                g.renderOutline(bx,by,size,size,color);
            }
        }else if(id==ForceSelection.SABER_THROW){
            CombatFormScreen.circle(g,cx,cy,Math.max(7,Math.min(17,h/6)),color,1);
            CombatFormScreen.line(g,cx-11,cy+11,cx+13,cy-13,color);
            CombatFormScreen.line(g,cx-13,cy+13,cx-6,cy+6,0xffd0d5da);
        }else{
            int[][] points={{-8,-18},{-14,0},{0,-4},{-5,16},{15,-9},{3,-5},{9,-18}};
            for(int i=1;i<points.length;i++)CombatFormScreen.line(g,cx+points[i-1][0],cy+points[i-1][1],
                    cx+points[i][0],cy+points[i][1],color);
        }
        g.drawCenteredString(font,tr(id==ForceSelection.PUSH?"push":id==ForceSelection.TELEKINESIS?"telekinesis":id==ForceSelection.SABER_THROW?"saber_throw":"lightning"),cx,y+h-25,unlocked?0xffe7edf3:MUTED);
        g.drawCenteredString(font,tr(!unlocked?(ForceClient.side==ForceSelection.NONE?"choose_side":"locked"):
                id==ForceClient.ability?"equipped":selected?"selected":"available"),cx,y+h-12,unlocked?(selected?GOLD:accent):MUTED);
    }

    private void accept(){
        if(ForceClient.side==ForceSelection.NONE){minecraft.setScreen(new ForceScreen());return;}
        normalize();
        if(available(choice)){ModNetwork.force(ForceSelection.command(choice));onClose();}
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return super.mouseClicked(x,y,button);
        for(int id=1;id<=4;id++)if(inside(x,y,cardX(id),cardY(id),cardW(),cardH())){
            if(available(id))choice=id;
            return true;
        }
        if(inside(x,y,width/2-62,top()+panelH()-31,124,18)){accept();return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){accept();return true;}
        if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){
            int direction=key==GLFW.GLFW_KEY_LEFT?-1:1;
            for(int i=1;i<=4;i++){
                int candidate=Math.floorMod(choice-1+direction*i,4)+1;
                if(available(candidate)){choice=candidate;break;}
            }
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}

