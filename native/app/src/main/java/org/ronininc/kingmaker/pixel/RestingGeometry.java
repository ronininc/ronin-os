package org.ronininc.kingmaker.pixel;

/** Shared geometry for the wallpaper engine and ambient still. */
final class RestingGeometry {
    static final int ROWS=104, BANDS=10;
    private static final double PI2=Math.PI*2;
    private RestingGeometry(){}
    static void point(int row,int band,double second,float[] out){
        double t=(double)row/(ROWS-1), v=(double)band/(BANDS-1), phase=second/15.0;
        int a=Math.floorMod((int)Math.floor(phase),4), b=(a+1)%4;
        double f=phase-Math.floor(phase);f=f*f*(3-2*f);
        for(int i=0;i<3;i++){double x=form(a,i,t,v,second);out[i]=(float)(x+(form(b,i,t,v,second)-x)*f);}
    }
    private static double form(int shape,int axis,double t,double v,double seconds){
        double r=2*t-1, b=2*v-1, a=PI2*(t*2.4+seconds*.065);
        return switch(shape){
            case 0 -> switch(axis){case 0->Math.cos(a)*b*.47;case 1->r*.96;default->Math.sin(a)*b*.46;};
            case 1 -> switch(axis){case 0->b*.42*Math.cos(a*.75)+Math.sin(r*4+seconds*.29)*.23;case 1->r*.91+Math.sin(a)*b*.1;default->b*.52*Math.sin(a*.76);};
            case 2 -> {
                double ring=t*PI2+seconds*.11,rib=v*PI2+seconds*.16, radius=.57+.16*Math.cos(rib);
                yield switch(axis){case 0->radius*Math.cos(ring);case 1->radius*Math.sin(ring)*.88+Math.sin(rib)*.18;default->.32*Math.sin(rib)+.18*Math.sin(ring);};
            }
            default -> switch(axis){case 0->b*.58+.17*Math.sin(r*5+seconds*.32);case 1->r*.84+b*.19*Math.cos(r*4);default->.50*Math.sin(r*5+b*3+seconds*.26);};
        };
    }
}
