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
            CombatForm.SORESU, CombatForm.ATARU, CombatForm.SHIEN, CombatForm.NIMAN, CombatForm.JUYO, CombatForm.JAR_KAI, CombatForm.TERAS_KASI};
    private static final int GOLD=0xFFE2C17A, BLUE=0xFF253B50, MUTED=0xFFB5C0C9;
    private int selected;
    private CombatForm form;
    private boolean infoOpen;
    public CombatFormScreen(CombatForm current) {
        super(Component.literal("Боевые формы"));
        form=current==CombatForm.STAFF?CombatForm.SHII_CHO:current;
        for(int i=0;i<FormMenuLayout.SECTORS;i++) if (i==4 ? current==CombatForm.SHIEN||current==CombatForm.DJEM_SO
                : i==6 ? current==CombatForm.JUYO||current==CombatForm.VAAPAD : SECTORS[i]==current) selected=i;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        g.fillGradient(0,0,width,height,0xE9081420,0xF20A101A);
        int cx=width/2, cy=height/2-5, r=FormMenuLayout.radius(width,height);
        int inner=FormMenuLayout.inner(r);
        circle(g,cx,cy,r,0xFF536B7D,2); circle(g,cx,cy,r-5,BLUE,1);
        circle(g,cx,cy,inner,GOLD,2);
        g.drawCenteredString(font,"ФОРМЫ БОЯ",cx,Math.max(8,cy-r-22),GOLD);
        for(int i=0;i<FormMenuLayout.SECTORS;i++){
            double a=Math.toRadians(FormMenuLayout.angle(i));
            line(g,cx+(int)(Math.cos(a)*inner),cy+(int)(Math.sin(a)*inner),cx+(int)(Math.cos(a)*r),cy+(int)(Math.sin(a)*r),i==selected||i==(selected+1)%FormMenuLayout.SECTORS?GOLD:0xFF506273);
            double m=Math.toRadians(FormMenuLayout.angle(i)+180.0/FormMenuLayout.SECTORS);
            int x=cx+(int)(Math.cos(m)*r*.72), y=cy+(int)(Math.sin(m)*r*.72);
            int col=i==selected?GOLD:MUTED;
            g.drawCenteredString(font,SECTORS[i].roman(),x,y-15,col);
            g.drawCenteredString(font,sectorTitle(i),x,y-3,col);
            g.drawCenteredString(font,sectorHint(i),x,y+9,0xFF9DABB7);
        }
        for(int i=-inner+1;i<inner;i++){
            int h=(int)Math.sqrt(inner*inner-i*i);
            g.fill(cx+i,cy-h,cx+i+1,cy+h,0xF5101D29);
        }
        circle(g,cx,cy,inner,GOLD,2);
        if(inner>=24)g.drawCenteredString(font,"ВЫБРАНО",cx,cy-17,GOLD);
        g.drawCenteredString(font,form.title(),cx,cy-3,0xFFFFFFFF);
        if(inner>=30)g.drawCenteredString(font,"Подтвердить",cx,cy+12,MUTED);
        g.drawCenteredString(font,"V: повторный выбор меняет Шиен / Джем Со",cx,height-29,GOLD);
        g.drawCenteredString(font,"VII: повторный выбор меняет Джуйо / Ваапад",cx,height-18,GOLD);
        g.drawCenteredString(font,"ЛКМ — сектор   •   Центр — подтвердить   •   Q — справка   •   ESC — отмена",cx,height-10,MUTED);
        if(FormMenuLayout.hit(mx-cx,my-cy,r)==FormMenuLayout.CONFIRM)g.renderTooltip(font,Component.literal(form.description()),mx,my);
        if(infoOpen)renderInfo(g);
    }
    private void renderInfo(GuiGraphics g){
        int w=Math.min(190,Math.max(150,width/3));
        int x=width-w-9,y=28,h=height-56;
        g.fill(x,y,x+w,y+h,0xF20A1420);
        g.fill(x,y,x+w,y+2,GOLD);
        g.fill(x,y+h-2,x+w,y+h,0xFF536B7D);
        int tx=x+9,ty=y+9,limit=y+h-8;
        ty=infoLine(g,"СПРАВКА • "+form.title(),tx,ty, w-18,GOLD,limit);
        ty+=3;
        ty=infoSection(g,"НАЗНАЧЕНИЕ",form.description(),tx,ty,w-18,0xFFE6EAF0,limit);
        ty=infoSection(g,"СИЛЬНЫЕ СТОРОНЫ",strengths(form),tx,ty,w-18,0xFF8FD4B2,limit);
        ty=infoSection(g,"СЛАБЫЕ СТОРОНЫ",weaknesses(form),tx,ty,w-18,0xFFE6A27D,limit);
        ty=infoSection(g,"ХОРОША ПРОТИВ",counters(form),tx,ty,w-18,0xFF8FC5E8,limit);
        ty=infoSection(g,"УЯЗВИМА ПРОТИВ",counteredBy(form),tx,ty,w-18,0xFFE6A27D,limit);
        if(ty<limit)g.drawString(font,"Q — закрыть справку",tx,limit-font.lineHeight, MUTED,false);
    }
    private int infoLine(GuiGraphics g,String value,int x,int y,int width,int color,int limit){
        for(var line:font.split(Component.literal(value),width)){
            if(y+font.lineHeight>limit)return y;
            g.drawString(font,line,x,y,color,false);y+=font.lineHeight;
        }
        return y;
    }
    private int infoSection(GuiGraphics g,String heading,String body,int x,int y,int width,int color,int limit){
        y=infoLine(g,heading,x,y,width,color,limit);
        return infoLine(g,body,x,y+1,width,0xFFD4DCE4,limit)+3;
    }
    private String strengths(CombatForm f){return switch(f){
        case SHII_CHO -> "Широкие дуги, контроль нескольких противников, универсальная защита.";
        case MAKASHI -> "Точность, дистанция клинка, финты и экономные дуэльные движения.";
        case SORESU -> "Выдерживает давление, закрывает линии атаки и наказывает за спешку.";
        case ATARU -> "Взрывное сближение, смена высоты атаки и мобильность.";
        case SHIEN -> "Перехват мощных ударов и быстрый переход в контратаку.";
        case DJEM_SO -> "Сильный контакт, продавливание блока и тяжёлые ответные удары.";
        case NIMAN -> "Гибкие переходы между атакой, защитой и Силой.";
        case JUYO -> "Высокий темп, нестандартные связки и давление сериями.";
        case VAAPAD -> "Ритмические сбивки, резкие углы и контратаки под давлением.";
        case JAR_KAI -> "Две линии атаки, перекрёстная защита и чередование рук.";
        case STAFF -> "Контроль пространства вокруг бойца и широкие дуги двух клинков.";
        case TERAS_KASI -> "Сбивает дистанцию, использует ноги и ломает ритм мечника.";
    };}
    private String weaknesses(CombatForm f){return switch(f){
        case SHII_CHO -> "Предсказуемые широкие дуги уязвимы для точных выпадов.";
        case MAKASHI -> "Тяжело противостоять толпе и грубому силовому давлению.";
        case SORESU -> "Медленно захватывает инициативу и уступает мобильности.";
        case ATARU -> "Требует пространства и быстро расходует силы.";
        case SHIEN -> "Зависит от чтения атаки; финты могут обойти перенаправление.";
        case DJEM_SO -> "Тяжёлые замахи оставляют окна против быстрых уклонений.";
        case NIMAN -> "Не имеет выраженного преимущества в узкой специализации.";
        case JUYO -> "Высокий темп открывает защиту при потере ритма.";
        case VAAPAD -> "Рискован при ошибке тайминга и против дисциплинированной защиты.";
        case JAR_KAI -> "Требует координации обеих рук; хуже при потере одной линии.";
        case STAFF -> "Большой радиус затрудняет точную защиту в тесном пространстве.";
        case TERAS_KASI -> "Нужно войти близко; уязвима против контроля дистанции.";
    };}
    private String counters(CombatForm f){return switch(f){
        case SHII_CHO -> "Джуйо, Терас Каси";
        case MAKASHI -> "Шии-Чо, Ниман";
        case SORESU -> "Джуйо, Атару";
        case ATARU -> "Джем Со, Макаши";
        case SHIEN -> "Джем Со, Шии-Чо";
        case DJEM_SO -> "Соресу, Макаши";
        case NIMAN -> "Терас Каси, Шиен";
        case JUYO -> "Макаши, Соресу";
        case VAAPAD -> "Шиен, Соресу";
        case JAR_KAI -> "Шии-Чо, Джуйо";
        case STAFF -> "Шии-Чо, Терас Каси";
        case TERAS_KASI -> "Макаши, Соресу";
    };}
    private String counteredBy(CombatForm f){return switch(f){
        case SHII_CHO -> "Макаши, Джем Со";
        case MAKASHI -> "Атару, Терас Каси";
        case SORESU -> "Джем Со, Шиен";
        case ATARU -> "Соресу, Шиен";
        case SHIEN -> "Макаши, Ваапад";
        case DJEM_SO -> "Атару, Джуйо";
        case NIMAN -> "Макаши, Джем Со";
        case JUYO -> "Соресу, Шиен";
        case VAAPAD -> "Соресу, Макаши";
        case JAR_KAI -> "Соресу, Макаши";
        case STAFF -> "Макаши, Атару";
        case TERAS_KASI -> "Шии-Чо, Джем Со";
    };}
    private String sectorTitle(int i){return i==4?"Шиен / Джем Со":i==6?"Джуйо / Ваапад":SECTORS[i].title();}
    private String sectorHint(int i){return switch(i){case 0->"широкие атаки";case 1->"дуэль";case 2->"защита";case 3->"акробатика";case 4->"контратака";case 5->"баланс";case 6->"агрессия";case 7->"два меча";default->"рукопашный";};}
    static void circle(GuiGraphics g,int x,int y,int r,int c,int t){for(int d=0;d<360;d++){double a=Math.toRadians(d);g.fill(x+(int)(Math.cos(a)*r),y+(int)(Math.sin(a)*r),x+(int)(Math.cos(a)*r)+t,y+(int)(Math.sin(a)*r)+t,c);}}
    static void line(GuiGraphics g,int x1,int y1,int x2,int y2,int c){int n=Math.max(Math.abs(x2-x1),Math.abs(y2-y1));for(int i=0;i<=n;i++){float t=n==0?0:(float)i/n;int x=Mth.floor(Mth.lerp(t,x1,x2)),y=Mth.floor(Mth.lerp(t,y1,y2));g.fill(x,y,x+2,y+2,c);}}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return super.mouseClicked(x,y,button);
        int cx=width/2,cy=height/2-5;
        int s=FormMenuLayout.hit(x-cx,y-cy,FormMenuLayout.radius(width,height));
        if(s==FormMenuLayout.CONFIRM){ModNetwork.sendCombatForm(form.ordinal());onClose();return true;}
        if(s>=0){
            if(s==selected){if(s==4)form=form==CombatForm.SHIEN?CombatForm.DJEM_SO:CombatForm.SHIEN;
                else if(s==6)form=form==CombatForm.JUYO?CombatForm.VAAPAD:CombatForm.JUYO;}
            else {selected=s;form=SECTORS[s];} return true;
        } return super.mouseClicked(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_Q){infoOpen=!infoOpen;return true;}
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){ModNetwork.sendCombatForm(form.ordinal());onClose();return true;}
        if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){selected=Math.floorMod(selected+(key==GLFW.GLFW_KEY_RIGHT?1:-1),FormMenuLayout.SECTORS);form=SECTORS[selected];return true;}
        return super.keyPressed(key,scan,mods);
    }
}

