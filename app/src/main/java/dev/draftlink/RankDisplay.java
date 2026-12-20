package dev.draftlink;

import java.util.Locale;

final class RankDisplay {
    static String leagueDivision(String tier,String division){
        if(tier.equals("MASTER") || tier.equals("GRANDMASTER") || tier.equals("CHALLENGER"))return "";
        return division.matches("I|II|III|IV")?division:"";
    }
    static String icon(boolean valorant,String tier){
        if(valorant){
            try{
                int n=Integer.parseInt(tier);
                return n>=3 && n<=27?"ranks/val-"+n+".png":null;
            }catch(NumberFormatException ignored){return null;}
        }
        String normalized=tier.toLowerCase(Locale.ROOT);
        if(!normalized.matches("iron|bronze|silver|gold|platinum|emerald|diamond|master|grandmaster|challenger"))return null;
        return "ranks/lol-"+normalized+".png";
    }
    private RankDisplay(){}
}
