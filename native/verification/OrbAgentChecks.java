package org.ronininc.kingmaker.pixel;

public final class OrbAgentChecks {
    private static void check(String s,OrbAgent expected){
        if(OrbAgent.open(s)!=expected)throw new AssertionError(s);
    }
    public static void main(String[] args){
        check("Open Muse.",OrbAgent.MUSE);
        check("OPEN  GROK BOT",OrbAgent.GROK);
        check("open GrokBot",OrbAgent.GROK);
        check("open Grok",OrbAgent.GROK);
        check("open Kingmaker",OrbAgent.STUDIO);
        check("open Studio",OrbAgent.STUDIO);
        check("open Solomon",OrbAgent.STUDIO);
        check("open OroSolu Studio",OrbAgent.OROSOLU);
        check("open Muse then send this",null);
        check("open Grok Bot; send this",null);
        check("open Studio\nopen Muse",null);
        check("open Yordi",null);
        check("open Maps",null);
        check("Muse",null);
        check("open openbot",null);
        check(null,null);
        if(!OrbAgent.STUDIO.badges().equals(java.util.List.of("solomon","kingmaker","hermes","openbot")))throw new AssertionError("Studio roster");
        if(!OrbAgent.MUSE.badges().equals(java.util.List.of("muse")))throw new AssertionError("Muse roster");
        if(!OrbAgent.GROK.badges().equals(java.util.List.of("grok")))throw new AssertionError("Grok roster");
        if(!OrbAgent.STUDIO.matchesStudio("ronin")||OrbAgent.STUDIO.matchesStudio("orosolu")||OrbAgent.STUDIO.matchesStudio(null))throw new AssertionError("Ronin boundary");
        if(!OrbAgent.OROSOLU.matchesStudio("orosolu")||OrbAgent.OROSOLU.matchesStudio("ronin")||OrbAgent.OROSOLU.matchesStudio(""))throw new AssertionError("OroSolu boundary");
        if(OrbAgent.MUSE.matchesStudio("ronin")||OrbAgent.GROK.matchesStudio("orosolu"))throw new AssertionError("cloud boundary");
        if(!OrbAgent.ambiguousSwitch("open Muse and send this")||!OrbAgent.ambiguousSwitch("open Grok Bot; send this")||!OrbAgent.ambiguousSwitch("open Studio\nopen Muse"))throw new AssertionError("ambiguous switches must not dispatch");
        if(OrbAgent.ambiguousSwitch("open Maps")||OrbAgent.ambiguousSwitch("open Museum")||OrbAgent.ambiguousSwitch("open Muse"))throw new AssertionError("ordinary opens and exact switches unchanged");
        System.out.println("24 named orb routing, roster, workspace and ambiguity groups passed");
    }
}
