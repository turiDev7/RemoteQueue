package dev.draftlink;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class LeagueDemoTest {
    @Test public void simulatedBanClearsHover()throws Exception{
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("practice",null,null);
        demo.send("ban",30,1);
        demo.send("hover",103,-1);
        assertEquals(103,demo.send("state",null,null).getInt("hover"));
        demo.send("demoBanHover",null,null);
        JSONObject state=demo.send("state",null,null);
        assertEquals(0,state.getInt("hover"));
        assertEquals(103,state.getJSONObject("banTeams").getJSONArray("enemy").getJSONObject(0).getInt("championId"));
        assertTrue(demo.send("hover",103,-1).has("error"));
    }
    @Test public void draftChatDemoUsesPlayerAlias()throws Exception{
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("practice",null,null);
        demo.send("chatSend","Hola",null);
        time[0]+=1800;
        JSONArray messages=demo.send("chat",null,null).getJSONArray("messages");
        assertEquals("Raptor",messages.getJSONObject(messages.length()-1).getString("name"));
    }
    @Test public void lobbyChatRemainsAvailableInQueue()throws Exception{
        Demo demo=new Demo("{}","{}");
        assertTrue(demo.send("lobbyChatSend","Hola",null).getBoolean("ok"));
        demo.send("search",null,null);
        assertEquals(2,demo.send("lobbyChat",null,null).getJSONArray("messages").length());
        assertTrue(demo.send("lobbyChatSend","En cola",null).getBoolean("ok"));
        assertTrue(demo.send("lobbyChatSend"," ",null).has("error"));
        demo.send("cancel",null,null);
        demo.send("practice",null,null);
        assertTrue(demo.send("lobbyChat",null,null).has("error"));
    }
    @Test public void lobbyRolesCanBeChangedBeforeQueueOnly()throws Exception{
        Demo demo=new Demo("{}","{}");
        String[] swapped=LeagueRolePreferences.select("MIDDLE","TOP",0,0);
        assertArrayEquals(new String[]{"TOP","MIDDLE"},swapped);
        assertFalse(LeagueRolePreferences.valid("TOP","TOP"));
        assertTrue(demo.send("roles",swapped[0],swapped[1]).getBoolean("ok"));
        assertEquals("TOP",demo.send("state",null,null).getString("first"));
        demo.send("search",null,null);
        assertTrue(demo.send("roles","JUNGLE","UTILITY").has("error"));
        demo.send("cancel",null,null);
        assertTrue(demo.send("roles","JUNGLE","UTILITY").getBoolean("ok"));
    }
    @Test public void widgetDraftSharesDemoTurnAndBans()throws Exception{
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("practice",null,null);
        assertEquals("ban",demo.send("widgetDraft",null,null).getString("turn"));
        JSONObject compact=LeagueWidgetDraft.compact(demo.send("widgetDraft",null,null));
        assertEquals(0,compact.getInt("localCell"));
        JSONArray team=compact.getJSONArray("team");
        for(int i=0;i<team.length();i++){
            JSONObject player=team.getJSONObject(i);
            assertEquals(player.getInt("cellId")==0?2:player.getInt("cellId")==1?1:
                player.getInt("cellId")==2?0:player.getInt("cellId")==3?3:4,
                LeagueWidgetDraft.roleIndex(player.getString("role")));
        }
        assertEquals(-1,LeagueWidgetDraft.roleIndex("NONE"));
        demo.send("hover",30,1);
        demo.send("ban",30,1);
        time[0]+=1600;
        JSONObject state=demo.send("widgetDraft",null,null);
        assertEquals(30,state.getJSONObject("banTeams").getJSONArray("ally").getJSONObject(0).getInt("championId"));
        assertEquals(5,state.getJSONObject("banTeams").getJSONArray("enemy").length());
    }
    @Test public void widgetModeAndInviteStayLocal()throws Exception{
        Demo demo=new Demo("{}","{}");
        assertTrue(demo.send("lobby",440,null).getBoolean("ok"));
        assertEquals(440,demo.send("state",null,null).getInt("queue"));
        assertTrue(demo.send("invite","1",null).getBoolean("ok"));
        assertEquals("Luna#EUW",demo.send("state",null,null).getString("invitedFriend"));
        assertTrue(demo.send("invite","missing",null).has("error"));
    }
    @Test public void widgetSearchAndCancelUpdateTheDemoPhase() throws Exception {
        Demo demo=new Demo("{}","{}");
        assertTrue(demo.send("search",null,"widget").optBoolean("ok"));
        assertEquals("Matchmaking",demo.send("state",null,null).getString("phase"));
        demo.send("cancel",null,"widget");
        assertEquals("Lobby",demo.send("state",null,null).getString("phase"));
    }
    @Test public void demoShowsBothTeamsCompletedBans() throws Exception {
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("practice",null,null);
        demo.send("ban",30,null);
        time[0]+=1600;
        JSONObject bans=demo.send("state",null,null).getJSONObject("banTeams");
        assertEquals(5,bans.getJSONArray("ally").length());
        assertEquals(5,bans.getJSONArray("enemy").length());
    }
    @Test public void demoChromasFollowTheEquippedSkin() throws Exception {
        long[] time={1000};
        Demo demo=new Demo("{}","{\"164\":[{\"id\":164000},{\"id\":164002}]}","{}",()->time[0]);
        demo.send("practice",null,null);
        demo.send("ban",30,null);
        time[0]+=6000;
        for(int i=0;i<8;i++){
            if("pick".equals(demo.send("state",null,null).optString("turn")))break;
            time[0]+=2500;
        }
        demo.send("pick",164,null);
        assertFalse(demo.send("state",null,null).optBoolean("canChooseChroma"));
        assertTrue(demo.send("skin",164002,null).optBoolean("ok"));
        assertTrue(demo.send("state",null,null).optBoolean("canChooseChroma"));
        assertTrue(demo.send("skin",164003,null).optBoolean("ok"));
        assertTrue(demo.send("state",null,null).optBoolean("canChooseChroma"));
        assertTrue(demo.send("skin",164004,null).has("error"));
        demo.send("skin",164000,null);
        assertFalse(demo.send("state",null,null).optBoolean("canChooseChroma"));
    }
    @Test public void demoMovesFromAramSelectionThroughLoadingIntoGame() throws Exception {
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("lobby",450,null);
        demo.send("accept",null,null);
        demo.send("pick",30,null);
        assertEquals("ChampSelect",demo.send("state",null,null).getString("phase"));
        time[0]+=2500;
        assertEquals("GameStart",demo.send("state",null,null).getString("phase"));
        time[0]+=4000;
        assertEquals("InProgress",demo.send("state",null,null).getString("phase"));
    }
    @Test public void demoReportsFirstPickOnlyForOrderedDrafts() throws Exception {
        Demo demo=new Demo("{}","{}");
        demo.send("practice",null,null);
        JSONObject first=demo.send("state",null,null).getJSONObject("firstPick");
        assertEquals("ally",first.getString("side"));
        assertEquals(1,first.getInt("cellId"));
        JSONArray order=demo.send("state",null,null).getJSONArray("pickOrder");
        assertEquals(10,order.length());
        assertTrue(DraftPickOrder.forCell(new JSONObject().put("pickOrder",order),1).getBoolean("first"));
        assertEquals("upcoming",order.getJSONObject(0).getString("status"));
        demo.send("lobby",450,null);
        demo.send("practice",null,null);
        assertFalse(demo.send("state",null,null).has("firstPick"));
    }
    @Test public void demoFinishesWithLocalPlayerAndAllyTogetherAndOneEnemyPending() throws Exception {
        long[] time={1000};
        Demo demo=new Demo("{}","{}","{}",()->time[0]);
        demo.send("practice",null,null);
        demo.send("ban",30,null);
        assertEquals("planning",demo.send("state",null,null).getString("draftStage"));
        time[0]+=6000;
        int[] expectedCells={1,5,6,2,3,7,8};
        int[] previous=new int[10];
        for(int cell:expectedCells){
            JSONObject state=demo.send("state",null,null);
            assertEquals("waiting",state.getString("turn"));
            JSONArray active=state.getJSONArray("activeActions");
            assertEquals(1,active.length());
            assertEquals(cell,active.getJSONObject(0).getInt("cellId"));
            JSONObject current=DraftPickOrder.forCell(state,cell);
            assertEquals("current",current.getString("status"));
            assertFalse(DraftPickOrder.label(current).isEmpty());
            for(String side:new String[]{"team","enemy"}){
                JSONArray players=state.getJSONArray(side);
                for(int i=0;i<players.length();i++){
                    JSONObject player=players.getJSONObject(i);
                    assertEquals(previous[player.getInt("cellId")],player.getInt("championId"));
                }
            }
            time[0]+=2500;
            JSONObject next=demo.send("state",null,null);
            for(String side:new String[]{"team","enemy"}){
                JSONArray players=next.getJSONArray(side);
                for(int i=0;i<players.length();i++){
                    JSONObject player=players.getJSONObject(i);
                    previous[player.getInt("cellId")]=player.getInt("championId");
                }
            }
            assertTrue(previous[cell]>0);
        }
        JSONObject last=demo.send("state",null,null);
        assertEquals("pick",last.getString("turn"));
        assertEquals(0,last.getJSONArray("activeActions").getJSONObject(0).getInt("cellId"));
        assertEquals(4,last.getJSONArray("activeActions").getJSONObject(1).getInt("cellId"));
        assertEquals(0,last.getJSONArray("team").getJSONObject(4).getInt("cellId"));
        assertEquals(4,last.getJSONArray("team").getJSONObject(3).getInt("cellId"));
        assertEquals(0,last.getJSONArray("enemy").getJSONObject(4).getInt("championId"));
        demo.send("pick",30,null);
        JSONObject pending=demo.send("state",null,null);
        assertEquals(30,pending.getInt("locked"));
        assertEquals(9,pending.getJSONArray("activeActions").getJSONObject(0).getInt("cellId"));
        time[0]+=2500;
        assertEquals("finalization",demo.send("state",null,null).getString("draftStage"));
    }
    @Test public void aramKeepsInitialChoicesInsteadOfSequentialDraft() throws Exception {
        for(int queue:new int[]{450,2400}){
            long[] time={1000};
            Demo demo=new Demo("{}","{}","{}",()->time[0]);
            demo.send("lobby",queue,null);
            demo.send("practice",null,null);
            time[0]+=60000;
            JSONObject state=demo.send("state",null,null);
            assertTrue(state.getBoolean("benchEnabled"));
            assertEquals(3,state.getJSONArray("choices").length());
            assertEquals(0,state.getInt("locked"));
            assertTrue(demo.send("pick",64,null).has("error"));
            demo.send("pick",30,null);
            JSONObject picked=demo.send("state",null,null);
            assertEquals(30,picked.getInt("locked"));
            assertFalse(picked.has("choices"));
            assertTrue(picked.getBoolean("benchEnabled"));
        }
    }
    @Test public void demoReportsTheEquippedRunePage() throws Exception {
        Demo demo=new Demo("{}","{}");
        demo.send("practice",null,null);
        assertEquals("Valor · Superior",demo.send("state",null,null).getJSONObject("page").getString("name"));
        demo.send("runes",2,null);
        assertEquals("Precisión · ADC",demo.send("state",null,null).getJSONObject("page").getString("name"));
    }
    @Test public void widgetRuneEditsAndNewPagesStayInTheDemo() throws Exception {
        Demo demo=new Demo("{}","{}");
        demo.send("practice",null,null);
        JSONObject build=new JSONObject().put("primaryStyleId",8000).put("subStyleId",8400)
            .put("selectedPerkIds",new JSONArray("[8005,8009,9104,8014,8446,8429,5005,5008,5011]"));
        demo.send("savePage",1,build);
        assertEquals(8000,demo.send("state",null,null).getJSONObject("page").getInt("primaryStyleId"));
        demo.send("createPage","Mi página",build);
        JSONObject page=demo.send("state",null,null).getJSONObject("page");
        assertEquals("Mi página",page.getString("name"));
        assertEquals(9,page.getJSONArray("selectedPerkIds").length());
    }
    @Test public void swiftplayUsesLobbySelectionsAndSkipsDraft() throws Exception {
        Demo demo=new Demo("{champions:[{id:103,name:'Ahri'}]}","{}");
        demo.send("lobby",480,null);
        assertEquals(2,demo.send("state",null,null).getJSONArray("quickSlots").length());
        demo.send("quickSlot",0,new JSONObject().put("field","championId").put("value",22));
        assertEquals(22,demo.send("state",null,null).getJSONArray("quickSlots").getJSONObject(0).getInt("championId"));
        demo.send("accept",null,null);
        assertEquals("InProgress",demo.send("state",null,null).getString("phase"));
    }
    @Test public void classicKeepsItsOwnRosterAndPreferences() throws Exception {
        Demo demo=new Demo("{champions:[]}","{}","{champions:[{id:60001,name:'Annie'}],spells:[]}");
        demo.send("lobby",4310,null);
        demo.send("classicRoles",new JSONArray().put("TOP").put("MIDDLE").put("JUNGLE"),null);
        assertEquals("JUNGLE",demo.send("state",null,null).getString("third"));
        assertEquals(60001,demo.send("catalog",null,null).getJSONArray("champions").getJSONObject(0).getInt("id"));
    }
    @Test public void demoFavoritesIncludeOffRoleChampions() throws Exception {
        Demo demo=new Demo("{}","{}");
        JSONObject favorites=demo.send("championFavorites",null,null).getJSONObject("favorites");
        assertTrue(ChampionFavorites.contains(favorites,30,"BOTTOM"));
        assertTrue(ChampionFavorites.matches(favorites,30,"BOTTOM",new JSONArray().put("JUNGLE")));
        assertFalse(ChampionFavorites.contains(favorites,30,"TOP"));
        assertFalse(ChampionFavorites.matches(favorites,30,"TOP",new JSONArray().put("JUNGLE")));
        assertTrue(ChampionFavorites.contains(favorites,30,""));
        assertEquals(favorites.toString(),demo.send("catalog",null,null).getJSONObject("favorites").toString());
    }
    @Test public void lobbyManagementRemovesGuestsAndTransfersLeadership() throws Exception {
        Demo demo=new Demo("{}","{}");
        JSONObject state=demo.send("state",null,null);
        String first=state.getJSONArray("members").getJSONObject(1).getString("manage");
        String second=state.getJSONArray("members").getJSONObject(2).getString("manage");
        demo.send("kick",first,null);
        assertEquals(4,demo.send("state",null,null).getJSONArray("members").length());
        assertTrue(demo.send("kick",first,null).has("error"));
        demo.send("promote",second,null);
        state=demo.send("state",null,null);
        assertFalse(state.getBoolean("canChangePrivacy"));
        assertTrue(state.getJSONArray("members").getJSONObject(1).getBoolean("leader"));
        assertFalse(state.getJSONArray("members").getJSONObject(1).has("manage") &&
            !state.getJSONArray("members").getJSONObject(1).optString("manage").isEmpty());
        assertTrue(demo.send("kick",second,null).has("error"));
        demo.send("leave",null,null);
        demo.send("lobby",420,null);
        assertEquals(2,demo.send("state",null,null).getJSONArray("members").length());
        assertEquals(2,LeagueLobbySize.capacity(420));
        assertEquals(5,LeagueLobbySize.capacity(440));
        assertTrue(demo.send("invite","1",null).has("error"));
    }
    @Test public void dodgeSimulatesQueueWait() throws Exception {
        Demo demo=new Demo("{}","{}");
        demo.send("practice",null,null);
        demo.send("dodge",null,null);
        JSONObject state=demo.send("state",null,null);
        assertTrue(state.getInt("dodgePenaltySeconds")>0);
        assertTrue(demo.send("search",null,null).has("error"));
        demo.send("skipPenalty",null,null);
        assertEquals(0,demo.send("state",null,null).getInt("dodgePenaltySeconds"));
        assertFalse(demo.send("search",null,null).has("error"));
    }
    @Test public void draftProvidesBothTeamsAndSupportsSwaps() throws Exception {
        Demo demo=new Demo("{}", "{}");
        demo.send("practice",null,null);
        JSONObject state=demo.send("state",null,null);
        assertEquals(5,state.getJSONArray("team").length());
        assertEquals(5,state.getJSONArray("enemy").length());
        assertEquals(4,state.getJSONArray("positionSwaps").length());
        assertEquals(4,state.getJSONArray("pickOrderSwaps").length());
        assertEquals(0,state.getJSONObject("banTeams").getJSONArray("ally").length());
        assertEquals(0,state.getJSONObject("banTeams").getJSONArray("enemy").length());

        demo.send("ban",103,null);
        demo.send("hover",64,null);
        state=demo.send("state",null,null);
        JSONObject self=state.getJSONArray("team").getJSONObject(4);
        assertEquals(0,self.getInt("championId"));
        assertEquals(64,state.getInt("hover"));
        assertTrue(state.has("banTeams"));

        demo.send("demoSwap","position",null);
        JSONArray swaps=demo.send("state",null,null).getJSONArray("positionSwaps");
        assertEquals("RECEIVED",swaps.getJSONObject(0).getString("state"));
        demo.send("position",101,"accept");
        state=demo.send("state",null,null);
        assertEquals("JUNGLE",state.getJSONArray("team").getJSONObject(4).getString("assignedPosition"));
        demo.send("demoSwap","order",null);
        demo.send("order",201,"accept");
        assertEquals("AVAILABLE",demo.send("state",null,null).getJSONArray("pickOrderSwaps").getJSONObject(0).getString("state"));
    }
}
