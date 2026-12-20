package dev.draftlink;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class DraftTurnAlertsTest {
    @Test public void onlyActionableTurnsProduceAlerts()throws Exception{
        JSONObject state=new JSONObject().put("phase","ChampSelect").put("turn","ban").put("actionId",12);
        assertEquals("ban:12",DraftTurnAlerts.key(state,false));
        state.put("turn","pick").put("actionId",13);
        assertEquals("pick:13",DraftTurnAlerts.key(state,false));
        state.put("turn","intent");
        assertEquals("",DraftTurnAlerts.key(state,false));
        state.put("turn","pick").put("actionId",-1);
        assertEquals("",DraftTurnAlerts.key(state,false));
        state.put("phase","InProgress");
        assertEquals("",DraftTurnAlerts.key(state,false));
    }
    @Test public void readyCheckRequiresPendingResponse()throws Exception{
        JSONObject state=new JSONObject().put("phase","ReadyCheck").put("pending",true);
        assertEquals("accept",DraftTurnAlerts.key(state,false));
        state.put("pending",false).put("readyPending",true);
        assertEquals("",DraftTurnAlerts.key(state,false));
        assertEquals("accept",DraftTurnAlerts.key(state,true));
    }
}
