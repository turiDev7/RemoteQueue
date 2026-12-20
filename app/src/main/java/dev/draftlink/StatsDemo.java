package dev.draftlink;

import org.json.*;

final class StatsDemo {
    static JSONObject rank(boolean valorant,String target)throws JSONException{
        JSONObject result=rank(valorant);
        if(!target.isEmpty()){
            JSONObject first=result.getJSONArray("ranks").getJSONObject(0);
            first.put("tier",valorant?"18":"DIAMOND").put("points",67);
            if(!valorant)first.put("division","III").put("wins",31).put("losses",22);
        }
        return result;
    }
    static JSONObject history(boolean valorant,int start,long now,String target)throws JSONException{
        JSONObject result=history(valorant,start,now);
        if(!target.isEmpty()){
            JSONArray matches=result.getJSONArray("matches");
            for(int i=0;i<matches.length();i++)matches.getJSONObject(i).put("name",valorant?"Sova":"Orianna");
        }
        return result;
    }
    static JSONObject rank(boolean valorant)throws JSONException{
        JSONArray ranks=new JSONArray();
        if(valorant)ranks.put(new JSONObject().put("queue","competitive").put("tier","14").put("points",42));
        else{
            ranks.put(new JSONObject().put("queue","RANKED_SOLO_5x5").put("tier","GOLD").put("division","II")
                .put("points",42).put("wins",18).put("losses",14));
            ranks.put(new JSONObject().put("queue","RANKED_FLEX_SR").put("tier","SILVER").put("division","I")
                .put("points",75).put("wins",8).put("losses",7));
        }
        return new JSONObject().put("ranks",ranks);
    }
    static JSONObject history(boolean valorant,int start,long now)throws JSONException{
        String[] names=valorant?new String[]{"Sage","Jett","Omen","Sova","Raze"}:
            new String[]{"Ahri","Lux","Jinx","Vi","Garen"};
        JSONArray matches=new JSONArray();int end=Math.min(12,start+(valorant?5:10));
        for(int i=start;i<end;i++){
            JSONObject item=new JSONObject().put("name",names[i%names.length]).put("mode",valorant?"competitive":"420")
                .put("date",now-(i+1)*86400000L).put("win",i%3!=1).put("kills",12+i%8)
                .put("deaths",5+i%6).put("assists",7+i%5);
            if(valorant)item.put("map",new String[]{"Ascent","Haven","Bind"}[i%3]);
            matches.put(item);
        }
        return new JSONObject().put("matches",matches).put("next",end).put("hasMore",end<12);
    }
    private StatsDemo(){}
}
