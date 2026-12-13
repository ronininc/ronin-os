package org.ronininc.kingmaker.pixel;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.util.Arrays;
public final class CrabWallpaperChecks{
    public static void main(String[] args)throws Exception{
        int w=CrabNebulaArt.WIDTH,h=CrabNebulaArt.HEIGHT;
        var a=new int[w*h];var b=new int[w*h];var c=new int[w*h];
        if(Math.abs(CrabNebulaArt.turnRadians(60)-Math.PI/2)>.0001||CrabNebulaArt.turnRadians(240)!=0)throw new AssertionError("Rotation phase");
        CrabNebulaArt.paint(a,0);CrabNebulaArt.paint(b,0);CrabNebulaArt.paint(c,37);
        if(!Arrays.equals(a,b)||Arrays.equals(a,c)||Arrays.stream(a).distinct().count()<500)throw new AssertionError();
        if(Arrays.stream(a).anyMatch(x->((x>>>16)&255)>180||((x>>>8)&255)>180||(x&255)>180))throw new AssertionError();
        if(args.length>0){
            var raw=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            raw.setRGB(0,0,w,h,a,0,w);
            var preview=new BufferedImage(w*5,h*5,BufferedImage.TYPE_INT_RGB);
            var g=preview.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(raw,0,0,w*5,h*5,null);g.dispose();
            ImageIO.write(preview,"png",new File(args[0]));
        }
        System.out.println("Verified repeatable still, motion, limited brightness, and varied colors.");
    }
}
