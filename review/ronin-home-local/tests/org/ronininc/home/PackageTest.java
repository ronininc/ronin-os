package org.ronininc.home;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

/** What ships must be what is promised: permissions, bundled pictures, and names the test copy can change. */
public final class PackageTest {
 static int n;
 static void is(boolean a,String what){n++;if(!a)throw new AssertionError(what);}
 static String read(String p)throws Exception{return Files.readString(Path.of(p),StandardCharsets.UTF_8);}
 static List<String> all(String text,String pattern){ArrayList<String> out=new ArrayList<>();Matcher m=Pattern.compile(pattern,Pattern.DOTALL).matcher(text);while(m.find())out.add(m.group(1));return out;}
 static String sha(Path p)throws Exception{StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)))b.append(String.format("%02x",x));return b.toString();}
 public static void main(String[] a)throws Exception{
  String manifest=read("AndroidManifest.xml"),front=read("../../README.md");
  List<String> asked=all(manifest,"<uses-permission android:name=\"([^\"]+)\"");
  is(asked.equals(List.of("android.permission.VIBRATE","android.permission.ACCESS_NETWORK_STATE","android.permission.REQUEST_DELETE_PACKAGES","android.permission.RECORD_AUDIO")),"permissions changed: "+asked);
  for(String p:asked)is(front.contains("`"+p.substring(p.lastIndexOf('.')+1)+"`"),"README does not name the permission "+p);
  is(!asked.contains("android.permission.INTERNET"),"keyboard must not request Internet");
  is(!manifest.contains("android:debuggable=\"true\"")&&!manifest.contains("usesCleartextTraffic=\"true\""),"debuggable or cleartext");
  // Only the two screens and the keyboard may be reached from outside, the keyboard only by Android.
  for(String part:all(manifest,"(<(?:activity|service|provider|receiver)\\b[^>]*>)"))
   is(part.contains("exported=\"false\"")||part.contains(".MainActivity")||part.contains(".SettingsActivity")||part.contains("BIND_INPUT_METHOD"),"open to other apps: "+part);
  String voice=read("src/org/ronininc/input/KeyboardVoice.java");
  String ime=read("src/org/ronininc/input/RoninInputMethodService.java");
  is(voice.contains("createOnDeviceSpeechRecognizer")&&!voice.contains("SpeechRecognizer.createSpeechRecognizer("),"dictation has no online fallback");
  is(voice.contains("isNetworkConnectionRequired()")&&voice.contains("KEY_FEATURE_NOT_INSTALLED"),"offline voice selection gate");
  is(!ime.contains("getPrimaryClip(")&&!ime.contains("getTextBeforeCursor(")&&!ime.contains("getTextAfterCursor("),"keyboard must not collect clipboard or surrounding text");
  is(all(ime,"(getSelectedText\\(0\\))").size()==1&&ime.contains("if(!canUseRich())return;"),"only explicit selection Read path");
  is(ime.contains("performContextMenuAction(action)"),"edit actions delegated to editor");
  is(ime.contains("new InsetDrawable(d,")&&!ime.contains("MotionFX.press(key"),"fixed full-cell target and visual gutter");
  List<String[]> pinned=all(read("assets/emoji/SOURCE.json"),"\\[\\s*(\"[0-9a-f]+\",\\s*\"[^\"]+\",\\s*\"[0-9a-f]{64})\"\\s*\\]").stream().map(s->s.replaceAll("\"","").split(",\\s*")).collect(Collectors.toList());
  is(pinned.size()==23,"23 pictures expected, "+pinned.size()+" pinned");
  for(String[] e:pinned)is(sha(Path.of("assets/emoji/"+e[0]+".png")).equals(e[2]),"changed picture "+e[0]);
  try(Stream<Path> files=Files.walk(Path.of("src"))){
   for(Path p:files.filter(x->x.toString().endsWith(".java")).collect(Collectors.toList()))is(!read(p.toString()).contains("content://org.ronininc"),"fixed provider name in "+p);
  }
  System.out.println(n+"/"+n+" package promises checked");
 }
}
