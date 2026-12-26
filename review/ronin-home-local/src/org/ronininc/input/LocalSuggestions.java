package org.ronininc.input;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small hand-written starter vocabulary, processed against the current composition only.
 * No network, editor reads, history or automatic replacement. Tap a suggestion to choose it. */
final class LocalSuggestions {
    private static final String EN="about after again all already also always and answer another apple are ask back because before best better build business call can change check close code come computer connect could day device do done download each email even every example file find first for from get give go good great have hello help here home how idea image information into just keep keyboard know last later learn left let like local look make many may mean message model more most move my name need new next no not now of off okay on one only open other our out over page people phone please right work point read ready really remember report reply return run same save search see send set should show some start step still stop take talk task test than thank thanks that the their them then there these they thing think this time today tomorrow tool turn two up update use user very voice want was way we well were what when where which who why will with without word world would write yes you your you're";
    private static final String ES="abajo abrir ahora algo alguien aquí arriba así ayuda bien buen bueno buscar cada cambiar casa cerrar claro como cómo con conectar cosa cuenta cuando cuánto cuidar dar datos decir día dónde dos el ella ellos empezar encontrar enviar equipo era eres es esa ese eso esta está estamos este esto fecha fin gracias grande hacer hablar hasta hay hola hoy idea imagen imprimir información ir justo la las leer les lista llegar llevar lo los lugar más me mejor mensaje mi mira misma modelo momento mucho muy nada necesita nuevo nunca o otra otro para palabra pasar pensar pero poco poder por porque pregunta primero problema prueba pues puede quiero real recibir recordar respuesta saber salir siempre sin si sí sobre solo también tarea tiempo tipo todo trabajo tres tú tu un una usar vamos ver verdad vez vida voz ya yo";
    private static final String FR="avec bon bonne bonjour beaucoup ça ceci cela chercher chez chose comme comment comprendre compte connexion dans demander deux dire donc écrire encore envoyer est être faire fichier jour lire maintenant maison merci message moi monde nouveau nous oui ouvrir parler penser petit plus pourquoi prendre problème question réponse rien savoir seulement service sur tâche téléphone temps test texte toujours tout très une utilisateur venir voir vous vouloir";
    private static final String DE="aber alles also anfangen antwort app arbeiten auch auf aus bei bitte brauchen computer danke dann das dein deine dem den der die doch dort du ein eine finden fragen für gehen gut haben hallo heute hier ich immer ist ja jetzt kann kein klicken kommen laut lesen machen mehr mein meine mensch mit morgen nach name nein neue nicht noch nur oder öffnen richtig sagen schreiben sehen sein sind so sprechen starten suchen tag tastatur telefon testen text heute und uns verstehen viel vom vor warum was weil weiter welche werden wie wieder wir wo zeit zu zusammen";
    private static String wordList(KeyboardPolicy.Language language){
        switch(language){case ES:return ES;case FR:return FR;case DE:return DE;default:return EN;}
    }
    static List<String> forPrefix(String prefix,KeyboardPolicy.Language language){
        ArrayList<String> out=new ArrayList<>();
        if(prefix==null||prefix.isEmpty()||prefix.codePointCount(0,prefix.length())>32)return out;
        String lower=prefix.toLowerCase(language.locale());
        if(!lower.codePoints().allMatch(cp->Character.isLetter(cp)||cp=='\''))return out;
        for(String word:wordList(language).split(" ")){
            if(word.startsWith(lower)&&!word.equals(lower)){
                String result=caseLike(word,prefix,language.locale());
                if(!out.contains(result))out.add(result);
                if(out.size()==3)break;
            }
        }
        return out;
    }
    private static String caseLike(String word,String prefix,Locale locale){
        if(prefix.length()>1&&prefix.equals(prefix.toUpperCase(locale)))return word.toUpperCase(locale);
        if(Character.isUpperCase(prefix.codePointAt(0)))
            return word.substring(0,1).toUpperCase(locale)+word.substring(1);
        return word;
    }
    private LocalSuggestions(){}
}
