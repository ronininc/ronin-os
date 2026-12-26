package org.ronininc.input;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;

public final class KeyboardPolicyTest {
 static int n;static void is(boolean ok,String why){n++;if(!ok)throw new AssertionError(why);}
 public static void main(String[] args){
  int text=InputType.TYPE_CLASS_TEXT;
  is(KeyboardPolicy.richText(text,0),"ordinary input rich tools");
  is(KeyboardPolicy.predictionsAllowed(text,0),"plain prediction allowed");
  is(!KeyboardPolicy.richText(text|InputType.TYPE_TEXT_VARIATION_PASSWORD,0),"password");
  is(!KeyboardPolicy.richText(text|InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,0),"web password");
  is(!KeyboardPolicy.richText(text|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,0),"visible password");
  is(KeyboardPolicy.sensitive(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD,0),"numeric PIN");
  is(!KeyboardPolicy.richText(text,EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING),"private editor");
  is(!KeyboardPolicy.richText(InputType.TYPE_NULL,0),"unclassified editor");
  is(!KeyboardPolicy.predictionsAllowed(text|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,0),"editor no predictions");
  is(!KeyboardPolicy.predictionsAllowed(text|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,0),"email no completions");
  is(!KeyboardPolicy.predictionsAllowed(text|InputType.TYPE_TEXT_VARIATION_URI,0),"URL no completions");
  var en=KeyboardPolicy.Language.EN;var es=KeyboardPolicy.Language.ES;var fr=KeyboardPolicy.Language.FR;var de=KeyboardPolicy.Language.DE;
  is(en.rows[0].equals("qwertyuiop"),"English QWERTY");
  is(es.rows[1].contains("ñ"),"Spanish ñ");
  is(fr.rows[0].startsWith("azerty"),"French AZERTY");
  is(de.rows[0].startsWith("qwertz"),"German QWERTZ");
  is(de.next()==en&&en.next()==es,"cycle");
  is(KeyboardPolicy.Language.saved("unknown")==en,"invalid language fallback");
  is(KeyboardPolicy.alternatives("e",es).contains("é"),"Spanish accent");
  is(KeyboardPolicy.alternatives("A",en).contains("Á"),"upper accent");
  is(KeyboardPolicy.alternatives("?",es).contains("¿"),"inverted question");
  is(KeyboardPolicy.alternatives("j",en).isEmpty(),"no fake alternate");
  is(KeyboardPolicy.symbolRows(false)[0].equals("1234567890"),"digits");
  is(KeyboardPolicy.symbolRows(true)[1].contains("€"),"alternate currency");
  is(KeyboardPolicy.bottomSafePx(0,KeyboardPolicy.navigationFloorDp(800),4)==46,"zero-inset safe floor covers system IME globe/dismiss controls");
  is(KeyboardPolicy.bottomSafePx(52,KeyboardPolicy.navigationFloorDp(800),4)==56,"larger actual nav insets honored");
  is(KeyboardPolicy.bottomSafePx(-1,KeyboardPolicy.navigationFloorDp(800),4)==46,"invalid inset clamped");
  is(KeyboardPolicy.keyHeight(800)>=44,"portrait tap height");
  is(KeyboardPolicy.keyHeight(350)<KeyboardPolicy.keyHeight(800),"landscape compact");
  is(4*KeyboardPolicy.keyHeight(320)+KeyboardPolicy.suggestionHeight(320)+KeyboardPolicy.utilityHeight(320)+KeyboardPolicy.navigationFloorDp(320)+8<=192,"320dp landscape leaves at least 128dp editor");
  is(KeyboardPolicy.handMode(-1)==KeyboardPolicy.FULL,"invalid hand mode");
  is(KeyboardPolicy.handMode(KeyboardPolicy.LEFT)==KeyboardPolicy.LEFT,"one-hand left");
  is(KeyboardPolicy.cursorSteps(41,12)==3,"cursor right");
  is(KeyboardPolicy.cursorSteps(-41,12)==-3,"cursor left");
  is(KeyboardPolicy.cursorSteps(1000,12)==8,"cursor bounded");
  is(KeyboardPolicy.cursorSteps(Float.NaN,12)==0,"invalid cursor input");
  is(KeyboardPolicy.cursorSteps(1,0)==0,"invalid cursor unit");
  is(LocalSuggestions.forPrefix("hel",en).contains("help")&&LocalSuggestions.forPrefix("hel",en).contains("hello"),"English completion");
  is(LocalSuggestions.forPrefix("Hol",es).contains("Hola"),"Spanish case completion");
  is(LocalSuggestions.forPrefix("bon",fr).contains("bonjour"),"French completion");
  is(LocalSuggestions.forPrefix("hal",de).contains("hallo"),"German completion");
  is(LocalSuggestions.forPrefix("xx",en).isEmpty(),"unknown prefix");
  is(LocalSuggestions.forPrefix("abc123",en).isEmpty(),"no number prediction");
  is(LocalSuggestions.forPrefix("a".repeat(33),en).isEmpty(),"bounded composing");
  is(LocalSuggestions.forPrefix("a",en).size()<=3,"three completions maximum");
  System.out.println(n+"/"+n+" keyboard geometry, languages, privacy and completion checks passed");
 }
}
