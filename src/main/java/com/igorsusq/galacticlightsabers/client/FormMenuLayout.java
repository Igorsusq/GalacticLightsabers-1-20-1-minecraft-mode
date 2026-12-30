package com.igorsusq.galacticlightsabers.client;

/** The same geometry drives drawing and hit testing, including exact sector boundaries. */
final class FormMenuLayout {
    static final int CONFIRM=-2, OUTSIDE=-1, SECTORS=8;
    private FormMenuLayout(){}
    static int radius(int width,int height){return Math.max(24,Math.min(142,Math.min(width/2-18,height/2-35)));}
    static int inner(int radius){return Math.min(45,Math.max(14,(int)(radius*.32)));}
    static double angle(int boundary){return -90+boundary*360.0/SECTORS;}
    static int hit(double dx,double dy,int radius){
        double dist=Math.hypot(dx,dy);
        if(dist<=inner(radius))return CONFIRM;
        if(dist>radius+1)return OUTSIDE;
        double angle=(Math.toDegrees(Math.atan2(dy,dx))+450)%360;
        return Math.min(SECTORS-1,(int)Math.floor(angle/(360.0/SECTORS)));
    }
}

