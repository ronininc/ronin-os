package org.ronininc.kingmaker.pixel;

/** Procedural low-light pixel art, not a scientific photograph. */
final class CrabNebulaArt {
    static final int WIDTH=160, HEIGHT=320;
    private static final double TAU=2*Math.PI;
    private CrabNebulaArt(){}
    static double turnRadians(double seconds){return (seconds%240.0)/240.0*TAU;}
    static void paint(int[] pixels,double seconds) {
        if(pixels.length!=WIDTH*HEIGHT)throw new IllegalArgumentException();
        double angle=turnRadians(seconds),cos=Math.cos(angle),sin=Math.sin(angle);
        double drift=.010*Math.sin(seconds*.13),flare=.93+.07*Math.sin(seconds*.24);
        for(int j=0;j<HEIGHT;j++)for(int i=0;i<WIDTH;i++){
            double dx=i+.5-WIDTH*.51,dy=j+.5-HEIGHT*.56;
            // Rotate the cloud around its center, not the background stars or the clock.
            double x=(cos*dx+sin*dy)/(WIDTH*.42),y=(-sin*dx+cos*dy)/(HEIGHT*.32);
            double wx=x+.17*fog(x*2.7+4+drift,y*2.7+12)-.085;
            double wy=y+.19*fog(x*2.7+19,y*2.7+8-drift)-.095;
            double rotX=.94*wx+.34*wy,rotY=-.34*wx+.94*wy;
            double theta=Math.atan2(rotY,rotX);
            double radius=Math.hypot(rotX/.85,rotY/1.05);
            double outline=.97+.11*Math.sin(theta*3+.7)+.065*Math.cos(theta*6-1)+.049*Math.sin(theta*11);
            double mask=clamp((outline+.18-radius)*2.25);
            double cloud=fog(wx*4.2+13+drift,wy*4+2);
            double frayed=fog(wx*13+5,wy*12.0-8);
            double wisps=.026*Math.sin(seconds*.17+theta*3);
            double ridge1=ridge(9.7*wx-3.6*wy+5.1*cloud+2.9*Math.sin(theta*2)+wisps,7);
            double ridge2=ridge(14.0*wy+2.5*wx+5.3*frayed+1.9*Math.cos(theta*3)-wisps,13);
            double arcs=ridge(27.0*radius+5*frayed-2.1*Math.sin(theta*5)+wisps,11);
            double shell=Math.exp(-Math.pow((radius-.71)/.33,2));
            double hot=mask*(.32*ridge1+.27*ridge2+.24*arcs)*shell*(.6+.7*frayed);
            double blue=Math.exp(-2.1*(rotX*rotX+rotY*rotY))*(.28+cloud*.84)*mask;
            double dust=mask*Math.pow(cloud,.95)*(.33+.6*frayed);
            double charm=hot*flare;
            int sparkle=rand(i+2454,j-923)>.9985?35+(int)(rand(i-301,j)*29):0;
            int r=tone(4+sparkle+charm*155+dust*18+blue*25);
            int g=tone(6+sparkle+charm*68+dust*22+blue*47);
            int b=tone(11+sparkle+charm*46+dust*31+blue*67);
            // Central pinprick and windwisps, never a bright clock-sized element.
            double pulsar=Math.exp(-5000*((x+.045)*(x+.045)+(y+.018)*(y+.018)));
            pixels[j*WIDTH+i]=0xff000000 | (tone(r+26*pulsar)<<16) | (tone(g+33*pulsar)<<8) | tone(b+42*pulsar);
        }
    }
    private static int tone(double x){return (int)Math.max(0,Math.min(180,x));}
    private static double clamp(double x){return Math.max(0,Math.min(1,x));}
    private static double ridge(double phase,int narrow){return Math.pow(1-Math.abs(Math.sin(phase)),narrow);}
    private static double fog(double x,double y){
        return noise(x,y)*.58+noise(x*2.09+3.7,y*2.09-1.4)*.27+noise(x*4.29-8,y*4.29+4)*.15;
    }
    private static double noise(double x,double y){
        int i=(int)Math.floor(x),j=(int)Math.floor(y);
        double u=x-i,v=y-j; u=u*u*(3-2*u);v=v*v*(3-2*v);
        double a=rand(i,j),b=rand(i,j+1);
        return (1-v)*(a+(rand(i+1,j)-a)*u)+v*(b+(rand(i+1,j+1)-b)*u);
    }
    private static double rand(int x,int y){
        int h=x*0x1f123bb5+y*0x5f356495;h^=h>>>15;h*=0x2c1b3c6d;h^=h>>>13;h*=0x297a2d39;h^=h>>>16;
        return (h&0x7fffffff)/2147483647.0;
    }
}
