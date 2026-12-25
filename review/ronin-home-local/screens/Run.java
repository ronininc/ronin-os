import org.junit.runner.*;
import org.junit.runner.notification.Failure;
/** Runs the screen checks named on the command line (a class, or Class#check) and says how many passed. */
public class Run {
 public static void main(String[] names)throws Exception{int bad=0;for(String name:names){String[] p=name.split("#");Class<?> c=Class.forName("org.ronininc.home."+p[0]);Result r=new JUnitCore().run(p.length>1?Request.method(c,p[1]):Request.aClass(c));
  System.out.println("  "+name+": "+(r.getRunCount()-r.getFailureCount())+" of "+r.getRunCount()+" passed in "+Math.round(r.getRunTime()/1000.)+" s");
  for(Failure f:r.getFailures()){bad++;StringBuilder s=new StringBuilder("    FAILED "+f.getTestHeader().replaceAll("\\(.*","")+": "+f.getException());for(StackTraceElement e:f.getException().getStackTrace())if(e.getClassName().startsWith("org.ronininc."))s.append("\n      at ").append(e);System.out.println(s);}}
  System.exit(bad==0?0:1);}
}
