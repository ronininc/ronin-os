package org.ronininc.kingmaker.pixel;
public final class RestingGeometryChecks{
    public static void main(String[] args){
        var a=new float[3];var b=new float[3];
        int samples=0;
        for(int step=0;step<=120;step++)for(int i=0;i<RestingGeometry.ROWS;i++)for(int j=0;j<RestingGeometry.BANDS;j++){
            RestingGeometry.point(i,j,step*.5,a);
            for(float v:a)if(!Float.isFinite(v)||Math.abs(v)>1.2f)throw new AssertionError("Out of bounds");
            samples++;
        }
        for(int t:new int[]{15,30,45,60}){
            RestingGeometry.point(23,0,t-.00001,a);RestingGeometry.point(23,0,t+.00001,b);
            for(int axis=0;axis<3;axis++)if(Math.abs(a[axis]-b[axis])>.0001f)throw new AssertionError("Morph jumped");
        }
        RestingGeometry.point(10,0,0,a);RestingGeometry.point(10,0,7,b);
        if(Math.abs(a[0]-b[0])<.01f)throw new AssertionError("Wallpaper did not move");
        System.out.println(samples+" wallpaper samples and four continuous transitions passed.");
    }
}
