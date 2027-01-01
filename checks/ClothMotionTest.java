package com.igorsusq.galacticlightsabers.client;
public final class ClothMotionTest {
    public static void main(String[] args){
        var m=new ClothMotion();
        var idle=m.point(ClothMotion.ROWS,3,1,1.3F,.6F,.2F);
        for(int i=0;i<60;i++)m.tick(.45F,.2F,12,.1F);
        var moving=m.point(ClothMotion.ROWS,3,1,1.3F,.6F,.2F);
        assert moving.z()>idle.z()+.3F;
        for(int i=0;i<180;i++){
            m.tick((i%3-1)*100,(i%5-2)*100,(i%7-3)*100,(i%2==0?1:-1)*100);
            for(int row=0;row<=ClothMotion.ROWS;row++){
                for(int col=0;col<=ClothMotion.COLS;col++){
                    var p=m.point(row,col,.5F,1.3F,.6F,.2F);
                    assert Float.isFinite(p.x())&&Float.isFinite(p.y())&&Float.isFinite(p.z());
                    assert p.z()>=.14F&&p.y()>=.029F&&p.y()<1.34F;
                }
            }
        }
        for(int i=0;i<150;i++)m.tick(0,0,0,0);
        var settled=m.point(ClothMotion.ROWS,3,1,1.3F,.6F,.2F);
        assert Math.abs(settled.z()-idle.z())<.05F;
        assert Math.abs(settled.x())<.01F;
        System.out.println("Cloth spring response, bounds, interpolation and settling OK.");
    }
}
