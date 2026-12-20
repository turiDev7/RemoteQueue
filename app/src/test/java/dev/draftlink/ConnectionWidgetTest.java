package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectionWidgetTest {
    @Test public void leagueWidgetFiltersBansAndModeChoices()throws Exception{
        org.json.JSONObject state=new org.json.JSONObject("{turn:'pick',choices:[1,2],banTeams:{ally:[{championId:2}]}}");
        org.json.JSONArray catalog=new org.json.JSONArray("[{id:1,available:true},{id:2,available:true},{id:3,available:true}]");
        org.json.JSONArray choices=WidgetSummary.leagueChoices(state,catalog);
        assertEquals(1,choices.length());
        assertEquals(1,choices.getJSONObject(0).getInt("id"));
        state.put("turn","ban");state.remove("choices");
        catalog.getJSONObject(2).put("available",false);
        assertEquals(2,WidgetSummary.leagueChoices(state,catalog).length());
    }
    @Test public void checkingDoesNotReplaceActionsWithReconnect(){
        assertTrue(ConnectionWidget.showConnectionActions(ConnectionPolicy.State.CONNECTED));
        assertTrue(ConnectionWidget.showConnectionActions(ConnectionPolicy.State.CHECKING));
        assertFalse(ConnectionWidget.showConnectionActions(ConnectionPolicy.State.UNREACHABLE));
        assertFalse(ConnectionWidget.showConnectionActions(ConnectionPolicy.State.NO_NETWORK));
        assertFalse(ConnectionWidget.showConnectionActions(ConnectionPolicy.State.IDLE));
    }
    @Test public void choosesControlsForAvailableSpace(){
        assertEquals(0,ConnectionWidget.layoutLevel(110,48));
        assertEquals(1,ConnectionWidget.layoutLevel(160,90));
        assertEquals(1,ConnectionWidget.layoutLevel(160,160));
        assertEquals(1,ConnectionWidget.layoutLevel(240,190));
        assertEquals(2,ConnectionWidget.layoutLevel(240,280));
    }
    @Test public void actionsFollowEachGamesPhase(){
        assertEquals("search",ConnectionWidget.primary("lol","Lobby"));
        assertEquals("cancel",ConnectionWidget.primary("lol","Matchmaking"));
        assertEquals("accept",ConnectionWidget.primary("lol","ReadyCheck"));
        assertEquals("playAgain",ConnectionWidget.primary("lol","EndOfGame"));
        assertEquals("open",ConnectionWidget.primary("lol","ChampSelect"));
        assertEquals("search",ConnectionWidget.primary("valorant","lobby"));
        assertEquals("cancel",ConnectionWidget.primary("valorant","queue"));
        assertEquals("open",ConnectionWidget.primary("valorant","select"));
    }
}
