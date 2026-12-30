package com.igorsusq.galacticlightsabers.client;

public class FormMenuTest {
    public static void main(String[] args){
        for(int r:new int[]{24,70,100,142}){
            int inner=FormMenuLayout.inner(r);
            assert FormMenuLayout.hit(0,0,r)==FormMenuLayout.CONFIRM;
            for(int i=0;i<FormMenuLayout.SECTORS;i++)for(double offset:new double[]{.001,.25,.5,.75,.999}){
                double a=Math.toRadians(FormMenuLayout.angle(i)+offset*360/FormMenuLayout.SECTORS);
                for(double d:new double[]{inner+.01,(inner+r)/2.0,r,r+1}){
                    // Allow floating-point roundoff on the one-pixel outer tolerance.
                    double distance=d==r+1?d-.00001:d;
                    assert FormMenuLayout.hit(Math.cos(a)*distance,Math.sin(a)*distance,r)==i;
                }
            }
            assert FormMenuLayout.hit(r+2,0,r)==FormMenuLayout.OUTSIDE;
        }
        System.out.println("Form menu: all eight rendered sectors, inner and outer boundaries OK");
    }
}

