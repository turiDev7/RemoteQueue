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
            for(int i=0;i<matches.length();i++){
                JSONObject match=matches.getJSONObject(i),self=match.getJSONArray("players").getJSONObject(0);
                match.put("name",valorant?"Sova":"Orianna");
                self.put("champion",match.optString("name"));
                if(valorant){String id="320b2a48-4d9b-a075-30f1-1f93a9b638fa";
                    match.put("agentId",id);self.put("agentId",id);}
                else{match.put("championId",61);self.put("championId",61);}
            }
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
        int[] champions={103,99,222,64,86};
        String[] agents={"569fdd95-4d10-43ab-ca70-79becc718b46","add6443a-41bd-e414-f6ad-e58d267f4e95",
            "8e253930-4c05-31dd-1b6c-968525494517","320b2a48-4d9b-a075-30f1-1f93a9b638fa","f94c3b30-42be-e959-889c-5aa313dba261"};
        JSONArray matches=new JSONArray();int end=Math.min(12,start+(valorant?5:10));
        for(int i=start;i<end;i++){
            JSONObject item=new JSONObject().put("name",names[i%names.length]).put("mode",valorant?"competitive":"420")
                .put("date",now-(i+1)*86400000L).put("win",i%3!=1).put("kills",12+i%8)
                .put("deaths",5+i%6).put("assists",7+i%5);
            if(valorant)item.put("map",new String[]{"Ascent","Haven","Bind"}[i%3]);
            if(valorant)item.put("agentId",agents[i%5]);else item.put("championId",champions[i%5]);
            JSONArray players=new JSONArray();
            String[] aliases={"TURIGAR","Luna","Draco","Niebla","Nova","Atlas","Vega","Echo","Sol","Orion"};
            for(int j=0;j<10;j++){
                int character=(i+j)%5;
                JSONObject p=new JSONObject().put("name",aliases[j]).put("champion",names[character])
                    .put("team",j<5?"1":"2").put("self",j==0).put("ally",j<5)
                    .put("kills",j==0?item.optInt("kills"):3+(i+j)%15)
                    .put("deaths",j==0?item.optInt("deaths"):2+(i+j*2)%12)
                    .put("assists",j==0?item.optInt("assists"):1+(i+j*3)%10);
                if(valorant)p.put("agentId",agents[character]).put("score",120+i*30+j*75);
                else p.put("championId",champions[character]).put("cs",50+i*3+j*9);
                players.put(p);
            }
            item.put("players",players);
            matches.put(item);
        }
        return new JSONObject().put("matches",matches).put("next",end).put("hasMore",end<12);
    }
    private StatsDemo(){}
}
