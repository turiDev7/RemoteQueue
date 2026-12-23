package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectionWidgetTest {
    @Test public void leagueSoloRankAppearsFirstWithoutChangingValorant()throws Exception{
        org.json.JSONArray ranks=new org.json.JSONArray("[{queue:'RANKED_FLEX_SR'},{queue:'RANKED_SOLO_5x5'}]");
        assertEquals("RANKED_SOLO_5x5",HistoryActivity.orderedRanks(ranks,false).getJSONObject(0).getString("queue"));
        assertEquals("RANKED_FLEX_SR",HistoryActivity.orderedRanks(ranks,false).getJSONObject(1).getString("queue"));
        assertSame(ranks,HistoryActivity.orderedRanks(ranks,true));
    }
    @Test public void widgetIconsRecognizeAllPreferencesAndUnknownRoles(){
        String[] roles={"top","JUNGLE","middle","BOTTOM","utility","fill"};
        for(int i=0;i<roles.length;i++)assertEquals(i,WidgetRoleIcons.index(roles[i]));
        assertEquals(-1,WidgetRoleIcons.index(""));
        assertEquals(-1,WidgetRoleIcons.index(null));
        assertEquals(-1,WidgetRoleIcons.index("unknown"));
    }
    @Test public void widgetTextGrowsOnlyWhenThereIsRoom(){
        assertEquals(12,ConnectionWidget.textSize(12,150,90));
        assertEquals(13,ConnectionWidget.textSize(12,200,180));
        assertEquals(14,ConnectionWidget.textSize(12,260,240));
        assertEquals(12,ConnectionWidget.textSize(12,160,300));
    }
    @Test public void modeButtonUsesSelectedModeAndShortensItForNarrowWidgets(){
        assertEquals(WidgetSummary.leagueMode(420),WidgetSummary.modeButtonLabel("lol",420,"",false));
        assertEquals(Language.t("Solo/Dúo"),WidgetSummary.modeButtonLabel("lol",420,"",true));
        assertEquals(ValorantActivity.modeName("competitive"),WidgetSummary.modeButtonLabel("valorant",420,"competitive",false));
        assertEquals("Comp.",WidgetSummary.modeButtonLabel("valorant",420,"competitive",true));
        assertEquals("TDM",WidgetSummary.modeButtonLabel("valorant",420,"hurm",false));
    }
    @Test public void widgetRecognizesClientRoleCasingAndBothPreferences()throws Exception{
        String[] roles={"top","jungle","middle","bottom","utility"};
        for(int i=0;i<roles.length;i++){
            assertEquals(i,LeagueWidgetDraft.roleIndex(roles[i]));
            assertEquals(i,LeagueWidgetDraft.roleIndex(roles[i].toUpperCase(java.util.Locale.ROOT)));
        }
        org.json.JSONObject player=new org.json.JSONObject().put("first","MIDDLE").put("second","UTILITY");
        assertEquals(LeagueWidgetDraft.roleLabel(2)+" / "+LeagueWidgetDraft.roleLabel(4),WidgetLobby.preferences(player));
        org.json.JSONObject state=new org.json.JSONObject().put("localCell",2)
            .put("team",new org.json.JSONArray().put(new org.json.JSONObject()
                .put("cellId",2).put("championId",0).put("pickHover",64).put("assignedPosition","middle")));
        org.json.JSONObject slot=LeagueWidgetDraft.compact(state).getJSONArray("team").getJSONObject(0);
        assertEquals(64,slot.getInt("id"));
        assertEquals(2,LeagueWidgetDraft.roleIndex(slot.getString("role")));
    }
    @Test public void inGameRequiresConfirmedGamePhase(){
        assertTrue(ConnectionWidget.inGame("lol","InProgress"));
        assertTrue(ConnectionWidget.inGame("valorant","game"));
        for(String phase:new String[]{"Lobby","ChampSelect","GameStart","Reconnect","EndOfGame","Matchmaking",""}){
            assertFalse(ConnectionWidget.inGame("lol",phase));
        }
        for(String phase:new String[]{"lobby","queue","select",""})
            assertFalse(ConnectionWidget.inGame("valorant",phase));
    }
    @Test public void lobbyRosterTracksSelfAndPreferencesOnlyInLobby()throws Exception{
        org.json.JSONObject league=new org.json.JSONObject("{phase:'Matchmaking',members:[{name:'Local',self:true,first:'MIDDLE',second:'TOP'},{name:'Ally',first:'JUNGLE'}]}");
        org.json.JSONArray roster=WidgetLobby.roster("lol",league);
        assertEquals(2,roster.length());
        assertTrue(roster.getJSONObject(0).getBoolean("self"));
        assertEquals("MIDDLE",roster.getJSONObject(0).getString("first"));
        league.put("phase","ChampSelect");
        assertEquals(0,WidgetLobby.roster("lol",league).length());
        org.json.JSONObject val=new org.json.JSONObject("{phase:'lobby',self:'me',members:[{id:'me',name:'Local'},{id:'other',name:'Ally'}]}");
        roster=WidgetLobby.roster("valorant",val);
        assertTrue(roster.getJSONObject(0).getBoolean("self"));
        assertFalse(roster.getJSONObject(1).getBoolean("self"));
        assertEquals("",roster.getJSONObject(0).getString("first"));
    }
    @Test public void memberManagementIsAvailableOnlyForOtherMembersInLobby()throws Exception{
        org.json.JSONObject state=new org.json.JSONObject("{phase:'Lobby',members:[{name:'Local',self:true,manage:'self'},{name:'Ally',manage:'guest'},{name:'Other'}]}");
        org.json.JSONArray roster=WidgetLobby.roster("lol",state);
        assertEquals("",roster.getJSONObject(0).getString("manage"));
        assertEquals("guest",roster.getJSONObject(1).getString("manage"));
        assertEquals("",roster.getJSONObject(2).getString("manage"));
        state.put("phase","Matchmaking");
        assertEquals("",WidgetLobby.roster("lol",state).getJSONObject(1).getString("manage"));
    }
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
