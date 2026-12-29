package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Radial combat-form selector, styled after the supplied navy/gold reference. */
public final class CombatFormScreen extends Screen {
    private static final CombatForm[] SECTORS = {CombatForm.SHII_CHO, CombatForm.MAKASHI,
            CombatForm.SORESU, CombatForm.ATARU, CombatForm.SHIEN, CombatForm.NIMAN, CombatForm.JUYO};
    private static final int GOLD=0xFFE2C17A, BLUE=0xFF253B50, MUTED=0xFFB5C0C9;
    private int selected;
    private CombatForm form;
    public CombatFormScreen(CombatForm current) {
        super(Component.literal("Боевые формы"));
        form=current;
        for(int i=0;i<7;i++) if (i==4 ? current==CombatForm.SHIEN||current==CombatForm.DJEM_SO
                : i==6 ? current==CombatForm.JUYO||current==CombatForm.VAAPAD : SECTORS[i]==current) selected=i;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        g.fillGradient(0,0,width,height,0xE9081420,0xF20A101A);
        int cx=width/2, cy=height/2-5, r=Math.min(142,Math.min(width/2-18,height/2-35));
        r=Math.max(70,r);
        circle(g,cx,cy,r,0xFF536B7D,2); circle(g,cx,cy,r-5,BLUE,1);
        circle(g,cx,cy,45,GOLD,2);
        g.drawCenteredString(font,"ФОРМЫ БОЯ",cx,Math.max(8,cy-r-22),GOLD);
        for(int i=0;i<7;i++){
            double a=Math.toRadians(-90+i*360.0/7);
            line(g,cx,cy,cx+(int)(Math.cos(a)*r),cy+(int)(Math.sin(a)*r),i==selected?GOLD:0xFF506273);
            double m=Math.toRadians(-90+(i+.5)*360.0/7);
            int x=cx+(int)(Math.cos(m)*r*.72), y=cy+(int)(Math.sin(m)*r*.72);
            int col=i==selected?GOLD:MUTED;
            g.drawCenteredString(font,SECTORS[i].roman(),x,y-15,col);
            g.drawCenteredString(font,sectorTitle(i),x,y-3,col);
            g.drawCenteredString(font,sectorHint(i),x,y+9,0xFF9DABB7);
        }
        g.fill(cx-41,cy-40,cx+41,cy+41,0xE9101D29);
        g.drawCenteredString(font,"ВЫБРАНО",cx,cy-26,GOLD);
        g.drawCenteredString(font,form.title(),cx,cy-10,0xFFFFFFFF);
        var lines=font.split(Component.literal(form.description()),124);
        int yy=cy+5; for(var l:lines){g.drawCenteredString(font,l,cx,yy,MUTED);yy+=9;}
        g.drawCenteredString(font,"V: повторный выбор меняет Шиен / Джем Со",cx,height-29,GOLD);
        g.drawCenteredString(font,"VII: повторный выбор меняет Джуйо / Ваапад",cx,height-18,GOLD);
        g.drawCenteredString(font,"ЛКМ — сектор   •   Центр — подтвердить   •   ESC — отмена",cx,height-7,MUTED);
    }
    private String sectorTitle(int i){return i==4?"Шиен / Джем Со":i==6?"Джуйо / Ваапад":SECTORS[i].title();}
    private String sectorHint(int i){return switch(i){case 0->"широкие атаки";case 1->"дуэль";case 2->"защита";case 3->"акробатика";case 4->"контратака";case 5->"баланс";default->"агрессия";};}
    private static void circle(GuiGraphics g,int x,int y,int r,int c,int t){for(int d=0;d<360;d++){double a=Math.toRadians(d);g.fill(x+(int)(Math.cos(a)*r),y+(int)(Math.sin(a)*r),x+(int)(Math.cos(a)*r)+t,y+(int)(Math.sin(a)*r)+t,c);}}
    private static void line(GuiGraphics g,int x1,int y1,int x2,int y2,int c){int n=Math.max(Math.abs(x2-x1),Math.abs(y2-y1));for(int i=0;i<=n;i++){float t=n==0?0:(float)i/n;int x=Mth.floor(Mth.lerp(t,x1,x2)),y=Mth.floor(Mth.lerp(t,y1,y2));g.fill(x,y,x+2,y+2,c);}}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return super.mouseClicked(x,y,button);
        int cx=width/2,cy=height/2-5;double dx=x-cx,dy=y-cy,dist=Math.hypot(dx,dy);
        if(dist<43){ModNetwork.sendCombatForm(form.ordinal());onClose();return true;}
        if(dist>48&&dist<Math.min(142,Math.min(width/2-18,height/2-35))+12){
            int s=Math.floorMod((int)Math.floor((Math.toDegrees(Math.atan2(dy,dx))+90+360+180.0/7)/(360.0/7)),7);
            if(s==selected){if(s==4)form=form==CombatForm.SHIEN?CombatForm.DJEM_SO:CombatForm.SHIEN;
                else if(s==6)form=form==CombatForm.JUYO?CombatForm.VAAPAD:CombatForm.JUYO;}
            else {selected=s;form=SECTORS[s];} return true;
        } return super.mouseClicked(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){ModNetwork.sendCombatForm(form.ordinal());onClose();return true;}
        if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){selected=Math.floorMod(selected+(key==GLFW.GLFW_KEY_RIGHT?1:-1),7);form=SECTORS[selected];return true;}
        return super.keyPressed(key,scan,mods);
    }
}