package dev.draftlink;

import org.json.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Available position and pick-order exchanges for the current draft. */
final class LeagueSwaps {
    static final class Swap {
        final String action,status;
        final int id,cell;
        Swap(String action,int id,int cell,String status){
            this.action=action;this.id=id;this.cell=cell;this.status=status;
        }
        boolean received(){return status.equals("RECEIVED") || status.equals("PENDING_RECEIVED");}
        boolean available(){return status.equals("AVAILABLE");}
        boolean permits(String response){
            return available() && response.equals("request") || received() &&
                (response.equals("accept") || response.equals("decline"));
        }
    }
    static List<Swap> options(JSONObject state){
        List<Swap> result=new ArrayList<>();
        if(state==null)return result;
        for(String key:new String[]{"positionSwaps","pickOrderSwaps"}){
            String action=key.equals("positionSwaps")?"position":"order";
            JSONArray list=state.optJSONArray(key);
            for(int i=0;list!=null && i<list.length();i++){
                JSONObject entry=list.optJSONObject(i);if(entry==null)continue;
                int id=entry.optInt("id",-1),cell=entry.optInt("cellId",-1);
                if(id<0 || cell<0 || cell==state.optInt("localCell",-2))continue;
                Swap swap=new Swap(action,id,cell,entry.optString("state").toUpperCase(Locale.ROOT));
                if(swap.available() || swap.received())result.add(swap);
            }
        }
        return result;
    }
    static int incomingCount(JSONObject state){
        int count=0;for(Swap s:options(state))if(s.received())count++;return count;
    }
    static void send(ContextReader reader,String action,int id,String response)throws Exception{
        JSONObject state=reader.state();
        if(!state.optString("phase").equals("ChampSelect"))throw new IllegalStateException();
        for(Swap s:options(state))if(s.action.equals(action) && s.id==id && s.permits(response)){
            reader.send(action,id,response);return;
        }
        throw new IllegalStateException();
    }
    interface ContextReader {
        JSONObject state()throws Exception;
        void send(String action,int id,String response)throws Exception;
    }
    private LeagueSwaps(){}
}
