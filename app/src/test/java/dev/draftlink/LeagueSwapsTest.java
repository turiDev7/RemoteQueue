package dev.draftlink;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class LeagueSwapsTest {
    @Test public void demoRequestsAndIncomingResponsesUseTheCurrentDraft()throws Exception{
        Demo demo=new Demo("{}","{}");demo.send("practice",null,null);
        JSONObject state=demo.send("widgetDraft",null,null);
        assertTrue(LeagueSwaps.options(state).stream().anyMatch(s->s.action.equals("position") && s.id==101 && s.permits("request")));
        demo.send("position",101,"request");
        assertFalse(LeagueSwaps.options(demo.send("widgetDraft",null,null)).stream().anyMatch(s->s.action.equals("position") && s.id==101));
        demo.send("demoSwap","order",null);
        state=demo.send("widgetDraft",null,null);
        assertEquals(1,LeagueSwaps.incomingCount(state));
        LeagueSwaps.Swap received=LeagueSwaps.options(state).stream().filter(LeagueSwaps.Swap::received).findFirst().get();
        assertTrue(received.permits("accept"));assertTrue(received.permits("decline"));assertFalse(received.permits("request"));
        demo.send("order",received.id,"accept");
        assertEquals(0,LeagueSwaps.incomingCount(demo.send("widgetDraft",null,null)));
        assertEquals(0,demo.send("state",null,null).getJSONObject("firstPick").getInt("cellId"));
    }
    @Test public void rejectsStaleAndMismatchedActions()throws Exception{
        JSONObject state=new JSONObject().put("phase","ChampSelect").put("localCell",0)
            .put("positionSwaps",new JSONArray().put(new JSONObject().put("id",10).put("cellId",1).put("state","SENT")));
        boolean[] sent={false};
        try{
            LeagueSwaps.send(new LeagueSwaps.ContextReader(){
                public JSONObject state(){return state;}
                public void send(String action,int id,String reply){sent[0]=true;}
            },"position",10,"request");
            fail("A sent request must not be repeated");
        }catch(IllegalStateException expected){}
        assertFalse(sent[0]);
    }
}
