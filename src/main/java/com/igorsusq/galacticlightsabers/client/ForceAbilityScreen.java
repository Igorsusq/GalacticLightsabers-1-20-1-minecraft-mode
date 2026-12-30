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
    private static final int PAGE_SIZE=6;
    private int choice=ForceClient.ability, page=Math.max(0,(choice-1)/PAGE_SIZE);

    ForceAbilityScreen(){super(tr("title"));}
    private static Component tr(String key){return Component.translatable("gui.galacticlightsabers.abilities."+key);}
    @Override public boolean isPauseScreen(){return false;}
    private int panelW(){return Math.min(540,width-20);}
    private int panelH(){return Math.min(246,height-14);}
    private int left(){return (width-panelW())/2;}
    private int top(){return (height-panelH())/2;}
    private int cols(){return 3;}
    private int rows(){return (PAGE_SIZE+cols()-1)/cols();}
    private int cardW(){return (panelW()-24-(cols()-1)*8)/cols();}
    private int cardX(int id){return left()+12+(((id-1)%PAGE_SIZE)%cols())*(cardW()+8);}
    private int cardY(int id){return top()+43+(((id-1)%PAGE_SIZE)/cols())*(cardH()+5); }
    private int cardH(){return Math.max(12,(panelH()-83-(rows()-1)*5)/rows()); }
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
        for(int id=page*PAGE_SIZE+1;id<=Math.min(ForceSelection.MAX_ABILITY,(page+1)*PAGE_SIZE);id++)drawCard(g,id,mx,my);
        int bx=width/2-62,by=y+h-31;
        boolean hover=inside(mx,my,bx,by,124,18);
        g.fill(bx,by,bx+124,by+18,hover?0xff31495b:0xff253b50);
        g.renderOutline(bx,by,124,18,hover?GOLD:STEEL);
        g.drawCenteredString(font,tr(side==ForceSelection.NONE?"choose_side":"apply"),width/2,by+5,GOLD);
        int buttonW=Math.max(14,Math.min(48,(w-150)/2));
        for(int dir:new int[]{-1,1}){
            int px=dir<0?x+12:x+w-12-buttonW;
            boolean enabled=dir<0?page>0:page+1<(ForceSelection.MAX_ABILITY+PAGE_SIZE-1)/PAGE_SIZE;
            g.fill(px,by,px+buttonW,by+18,enabled?0xff253b50:0xff171e29);
            g.renderOutline(px,by,buttonW,18,STEEL);
            g.drawCenteredString(font,(dir<0?"< ":" >")+(page+1)+"/2",px+buttonW/2,by+5,enabled?GOLD:MUTED);
        }
        g.drawCenteredString(font,tr("hint"),width/2,y+h-10,MUTED);
    }

    private void drawCard(GuiGraphics g,int id,int mx,int my){
        int x=cardX(id),y=cardY(id),w=cardW(),h=cardH(),cx=x+w/2;
        boolean unlocked=available(id),selected=unlocked&&choice==id;
        boolean hover=unlocked&&inside(mx,my,x,y,w,h);
        int accent=switch(id){
            case ForceSelection.PUSH,ForceSelection.RADIAL_PUSH->0xff88e4ff;
            case ForceSelection.TELEKINESIS,ForceSelection.PULL->0xffdfc18d;
            case ForceSelection.DASH,ForceSelection.HEAL,ForceSelection.SUPER_JUMP->0xff9eead5;
            case ForceSelection.STASIS,ForceSelection.BARRIER->0xff88e4ff;
            case ForceSelection.CHOKE->0xffcc88ff;
            default->0xff9aa9ff;
        };
        g.fill(x,y,x+w,y+h,!unlocked?0xff171e29:selected?0xff194368:hover?0xff253b50:0xff182b3b);
        g.renderOutline(x,y,w,h,selected||hover?GOLD:STEEL);
        if(unlocked&&id==ForceClient.ability)g.fill(x+2,y+2,x+5,y+5,GOLD);
        String name=switch(id){
            case ForceSelection.PUSH->"push";
            case ForceSelection.TELEKINESIS->"telekinesis";
            case ForceSelection.SABER_THROW->"saber_throw";
            case ForceSelection.DASH->"dash";
            case ForceSelection.PULL->"pull";
            case ForceSelection.RADIAL_PUSH->"radial_push";
            case ForceSelection.STASIS->"stasis";case ForceSelection.BARRIER->"barrier";
            case ForceSelection.HEAL->"heal";case ForceSelection.CHOKE->"choke";case ForceSelection.SUPER_JUMP->"super_jump";
            default->"lightning";
        };
        var lines=font.split(tr(name),Math.max(10,w-8));
        boolean showStatus=h>=66;
        int labelHeight=lines.size()*9, labelY=y+h-labelHeight-(showStatus?15:4);
        int color=unlocked?accent:0xff53616b;
        int r=Math.min(14,(labelY-y-5)/2);
        if(r>=5){
            int cy=y+3+r;
            if(id==ForceSelection.PUSH||id==ForceSelection.RADIAL_PUSH){
                for(int radius:new int[]{Math.max(3,r/2),r}){
                    int lastX=0,lastY=0;
                    int first=id==ForceSelection.RADIAL_PUSH?0:-30;
                    int last=id==ForceSelection.RADIAL_PUSH?360:30;
                    for(int d=first;d<=last;d+=5){
                        double a=Math.toRadians(d);
                        int nx=cx+(int)Math.round(radius*Math.cos(a))-(id==ForceSelection.PUSH?r/2:0);
                        int ny=cy+(int)Math.round(radius*Math.sin(a));
                        if(d!=first)CombatFormScreen.line(g,lastX,lastY,nx,ny,color);
                        lastX=nx;lastY=ny;
                    }
                }
            }else if(id==ForceSelection.DASH||id==ForceSelection.PULL){
                int dir=id==ForceSelection.DASH?1:-1;
                for(int step=0;step<2;step++){
                    int xx=cx+dir*(step*r/2-r/3);
                    CombatFormScreen.line(g,xx-dir*r/3,cy-r/2,xx+dir*r/3,cy,color);
                    CombatFormScreen.line(g,xx+dir*r/3,cy,xx-dir*r/3,cy+r/2,color);
                }
            }else if(id==ForceSelection.TELEKINESIS){
                for(int[] block:new int[][]{{-r,-r/3},{-r/3,-r},{r/3,-r/4},{-r/3,r/3}}){
                    int bx=cx+block[0],by=cy+block[1],size=Math.max(3,r/2);
                    g.fill(bx,by,bx+size,by+size,unlocked?0xff514a41:0xff262e35);
                    g.renderOutline(bx,by,size,size,color);
                }
            }else if(id==ForceSelection.SABER_THROW){
                CombatFormScreen.circle(g,cx,cy,r,color,1);
                CombatFormScreen.line(g,cx-r,cy+r,cx+r,cy-r,color);
            }else if(id==ForceSelection.HEAL){
                g.fill(cx-2,cy-r,cx+3,cy+r+1,color);
                g.fill(cx-r,cy-2,cx+r+1,cy+3,color);
            }else if(id==ForceSelection.BARRIER||id==ForceSelection.STASIS){
                CombatFormScreen.circle(g,cx,cy,r,color,1);
                CombatFormScreen.circle(g,cx,cy,Math.max(3,r-4),color,1);
                if(id==ForceSelection.STASIS)CombatFormScreen.line(g,cx,cy-r,cx,cy+r,color);
            }else if(id==ForceSelection.CHOKE){
                for(int sign:new int[]{-1,1}){
                    CombatFormScreen.line(g,cx+sign*r,cy-r,cx+sign*3,cy,color);
                    CombatFormScreen.line(g,cx+sign*3,cy,cx+sign*r,cy+r,color);
                }
            }else if(id==ForceSelection.SUPER_JUMP){
                for(int offset:new int[]{-r/3,r/3}){
                    CombatFormScreen.line(g,cx-r/2,cy+offset,cx,cy+offset-r/2,color);
                    CombatFormScreen.line(g,cx,cy+offset-r/2,cx+r/2,cy+offset,color);
                }
            }else{
                CombatFormScreen.line(g,cx+3,cy-r,cx-r/2,cy,color);
                CombatFormScreen.line(g,cx-r/2,cy,cx+r/3,cy,color);
                CombatFormScreen.line(g,cx+r/3,cy,cx-3,cy+r,color);
            }
        }
        for(int i=0;i<lines.size();i++)
            g.drawCenteredString(font,lines.get(i),cx,labelY+i*9,unlocked?0xffe7edf3:MUTED);
        if(showStatus)g.drawCenteredString(font,tr(!unlocked?(ForceClient.side==ForceSelection.NONE?"choose_side":id==ForceSelection.HEAL?"locked_jedi":"locked"):
                id==ForceClient.ability?"equipped":selected?"selected":"available"),cx,y+h-12,unlocked?(selected?GOLD:accent):MUTED);
    }

    private void accept(){
        if(ForceClient.side==ForceSelection.NONE){minecraft.setScreen(new ForceScreen());return;}
        normalize();
        if(available(choice)){ModNetwork.force(ForceSelection.command(choice));onClose();}
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return super.mouseClicked(x,y,button);
        for(int id=page*PAGE_SIZE+1;id<=Math.min(ForceSelection.MAX_ABILITY,(page+1)*PAGE_SIZE);id++)if(inside(x,y,cardX(id),cardY(id),cardW(),cardH())){
            if(available(id))choice=id;
            return true;
        }
        int bw=Math.max(14,Math.min(48,(panelW()-150)/2)), by=top()+panelH()-31;
        if(page>0&&inside(x,y,left()+12,by,bw,18)){page--;return true;}
        if(page+1<(ForceSelection.MAX_ABILITY+PAGE_SIZE-1)/PAGE_SIZE&&inside(x,y,left()+panelW()-12-bw,by,bw,18)){page++;return true;}
        if(inside(x,y,width/2-62,top()+panelH()-31,124,18)){accept();return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){accept();return true;}
        if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){
            int direction=key==GLFW.GLFW_KEY_LEFT?-1:1;
            for(int i=1;i<=ForceSelection.MAX_ABILITY;i++){
                int candidate=Math.floorMod(choice-1+direction*i,ForceSelection.MAX_ABILITY)+1;
                if(available(candidate)){choice=candidate;page=(choice-1)/PAGE_SIZE;break;}
            }
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}

