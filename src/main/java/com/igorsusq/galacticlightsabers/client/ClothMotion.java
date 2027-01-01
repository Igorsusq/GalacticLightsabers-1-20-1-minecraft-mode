package com.igorsusq.galacticlightsabers.client;

/** Damped joint chain for a cloth panel. Angles are bounded so it cannot fold through the back. */
final class ClothMotion {
    static final int ROWS=8, COLS=6;
    private final float[] bend=new float[ROWS], oldBend=new float[ROWS], speed=new float[ROWS];
    private final float[] sway=new float[ROWS], oldSway=new float[ROWS], sideSpeed=new float[ROWS];
    private int age;
    ClothMotion(){for(int i=0;i<ROWS;i++)bend[i]=oldBend[i]=.08F;}
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    void tick(float forward,float lateral,float turn,float rise){
        age++;
        forward=clamp(forward,-.4F,.7F);
        lateral=clamp(lateral,-.5F,.5F);
        turn=clamp(turn,-45,45);
        rise=clamp(rise,-.6F,.6F);
        for(int i=0;i<ROWS;i++){
            oldBend[i]=bend[i];oldSway[i]=sway[i];
        }
        for(int i=0;i<ROWS;i++){
            float weight=(i+1F)/ROWS;
            float flutter=(float)Math.sin(age*.38F-i*.66F)*(.018F+.04F*Math.abs(forward))*weight;
            float target=clamp(.08F+Math.max(0,forward)*1.8F+Math.max(0,-rise)*.45F+flutter,.035F,1.12F);
            float linked=i==0?target:oldBend[i-1];
            float follow=target*.32F+linked*.68F;
            speed[i]=(speed[i]+(follow-oldBend[i])*.21F)*.72F;
            bend[i]=clamp(oldBend[i]+speed[i],.025F,1.18F);
            float sideTarget=clamp(-lateral*.85F-turn*.007F,-.42F,.42F)*weight;
            float sideLink=i==0?sideTarget:oldSway[i-1]*.70F+sideTarget*.30F;
            sideSpeed[i]=(sideSpeed[i]+(sideLink-oldSway[i])*.22F)*.70F;
            sway[i]=clamp(oldSway[i]+sideSpeed[i],-.45F,.45F);
        }
    }
    record Point(float x,float y,float z){}
    Point point(int row,int column,float partial,float length,float width,float flare){
        float x=0,y=0,z=.155F;
        float segment=length/ROWS;
        partial=clamp(partial,0,1);
        for(int i=0;i<row;i++){
            float b=oldBend[i]+(bend[i]-oldBend[i])*partial;
            float s=oldSway[i]+(sway[i]-oldSway[i])*partial;
            x+=segment*(float)Math.sin(s);
            y+=segment*(float)(Math.cos(b)*Math.cos(s));
            z+=segment*(float)Math.sin(b);
        }
        float t=row/(float)ROWS,u=2*column/(float)COLS-1;
        float fold=(float)Math.cos(u*Math.PI*3)*.016F*t;
        return new Point(x+u*width*(1+flare*t)*.5F,y+.03F,z+fold);
    }
}
