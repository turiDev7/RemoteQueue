package dev.draftlink;

import org.json.*;
import org.junit.Test;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;

public class ValorantDemoTest {
    @Test public void partyChatAndQueueClockStayLocal()throws Exception{
        assertTrue(demo.send("valPartyChatSend","Hola",null).getBoolean("ok"));
        demo.send("valQueue",null,null);
        time.addAndGet(4000);
        assertEquals(4000,demo.send("valState",null,null).getLong("queueElapsedMs"));
        assertEquals(3,demo.send("valPartyChat",null,null).getJSONArray("messages").length());
        assertTrue(demo.send("valPartyChatSend","En cola",null).getBoolean("ok"));
        time.addAndGet(11000);
        assertTrue(demo.send("valPartyChat",null,null).has("error"));
    }
    @Test public void widgetModeAndInviteStayLocal()throws Exception{
        assertTrue(demo.send("valQueueType","competitive",null).getBoolean("ok"));
        assertEquals("competitive",demo.send("valState",null,null).getString("queue"));
        assertTrue(demo.send("valInvite","friend2",null).getBoolean("ok"));
        assertEquals("Nova#EUW",demo.send("valState",null,null).getString("invited"));
        assertTrue(demo.send("valQueueType","invalid",null).has("error"));
    }
    @Test public void widgetSearchAndCancelUpdateTheDemoPhase()throws Exception{
        demo.send("valQueue",null,null);
        assertEquals("queue",demo.send("valState",null,null).getString("phase"));
        demo.send("valCancel",null,null);
        assertEquals("lobby",demo.send("valState",null,null).getString("phase"));
    }
    private final AtomicLong time=new AtomicLong(1000);
    private final ValorantDemo demo;
    public ValorantDemoTest()throws Exception{
        demo=new ValorantDemo("{\"agents\":["+
            "{\"id\":\"jett\",\"name\":\"Jett\",\"available\":true},"+
            "{\"id\":\"sage\",\"name\":\"Sage\",\"available\":true},"+
            "{\"id\":\"locked\",\"name\":\"Locked\",\"available\":false}],"+
            "\"weapons\":[{\"weapon\":\"vandal\",\"weaponName\":\"Vandal\",\"category\":\"Rifles\"}],"+
            "\"skins\":[{\"weapon\":\"vandal\",\"skin\":\"base\",\"chroma\":\"base\",\"name\":\"Base\",\"image\":\"sheet\",\"tile\":0,\"available\":true,\"equipped\":true},"+
            "{\"weapon\":\"vandal\",\"skin\":\"other\",\"chroma\":\"other\",\"name\":\"Other\",\"image\":\"sheet\",\"tile\":1,\"available\":true},"+
            "{\"weapon\":\"vandal\",\"chroma\":\"locked\",\"available\":false}]}",time::get);
    }
    @Test public void playsThroughQueueSelectionAndMatch()throws Exception{
        assertEquals("lobby",demo.send("valState",null,null).getString("phase"));
        demo.send("valQueueType","swiftplay",null);
        demo.send("valQueue",null,null);
        assertEquals("queue",demo.send("valState",null,null).getString("phase"));
        demo.send("valCancel",null,null);
        demo.send("valQueue",null,null);
        time.addAndGet(15000);
        assertEquals("select",demo.send("valState",null,null).getString("phase"));
        assertTrue(demo.send("valSelect","locked",null).has("error"));
        assertTrue(demo.send("valSelect","sage",null).has("error"));
        assertTrue(demo.send("valSelect","jett",null).has("error"));
        time.addAndGet(5000);
        assertTrue(demo.send("valSelect","jett",null).getBoolean("ok"));
        assertTrue(demo.send("valLock","jett",null).getBoolean("ok"));
        time.addAndGet(2000);
        assertEquals("game",demo.send("valState",null,null).getString("phase"));
        demo.send("valDemoFinish",null,null);
        JSONObject lobby=demo.send("valState",null,null);
        assertEquals("lobby",lobby.getString("phase"));
        assertEquals("swiftplay",lobby.getString("queue"));
    }
    @Test public void selectionIncludesMapProfilesAndCountdown()throws Exception{
        assertEquals(3,demo.send("valState",null,null).getJSONArray("members").length());
        demo.send("valQueue",null,null);
        time.addAndGet(15000);
        JSONObject selection=demo.send("valState",null,null);
        assertEquals("Ascent",selection.getJSONObject("map").getString("name"));
        assertEquals(5,selection.getJSONArray("team").length());
        assertFalse(selection.getJSONArray("team").getJSONObject(1).getString("cardImage").isEmpty());
        long remaining=selection.getLong("remaining");
        time.addAndGet(1000);
        assertEquals(remaining-1000000000L,demo.send("valState",null,null).getLong("remaining"));
    }
    @Test public void agentSelectChatIsLocalAndClosesOutsideSelection()throws Exception{
        assertTrue(demo.send("valPregameChat",null,null).has("error"));
        demo.send("valQueue",null,null);time.addAndGet(15000);
        JSONObject chat=demo.send("valPregameChat",null,null);
        assertEquals("demo-valorant-select-1",chat.getString("conversationId"));
        assertEquals("Sova#EUW",chat.getJSONArray("messages").getJSONObject(0).getString("name"));
        assertTrue(demo.send("valPregameChatSend","  Hola equipo  ",null).getBoolean("ok"));
        assertEquals("Hola equipo",demo.send("valPregameChat",null,null).getJSONArray("messages")
            .getJSONObject(1).getString("body"));
        time.addAndGet(5000);
        assertTrue(demo.send("valSelect","jett",null).getBoolean("ok"));
        assertTrue(demo.send("valLock","jett",null).getBoolean("ok"));
        time.addAndGet(2000);
        assertTrue(demo.send("valPregameChat",null,null).has("error"));
    }
    @Test public void widgetChoicesRespectTheCurrentSelectionAndMatch()throws Exception{
        assertEquals(0,WidgetSummary.valorantChoices(demo.send("valState",null,null)).length());
        demo.send("valQueue",null,null);time.addAndGet(15000);
        JSONObject state=demo.send("valState",null,null);
        assertFalse(state.getString("match").isEmpty());
        assertEquals(0,WidgetSummary.valorantChoices(state).length());
        time.addAndGet(5000);
        state=demo.send("valState",null,null);
        assertEquals(1,WidgetSummary.valorantChoices(state).length());
        assertEquals("jett",WidgetSummary.valorantChoices(state).getJSONObject(0).getString("id"));
        state.getJSONArray("team").getJSONObject(0).put("state","locked");
        assertEquals(0,WidgetSummary.valorantChoices(state).length());
    }
    @Test public void simulatesInvitesAndEquippingOwnedSkins()throws Exception{
        JSONArray friends=demo.send("valFriends",null,null).getJSONArray("friends");
        assertEquals(3,friends.length());
        assertTrue(friends.getJSONObject(0).getBoolean("inGame"));
        assertEquals(11,friends.getJSONObject(0).getInt("allyScore"));
        assertFalse(friends.getJSONObject(2).getBoolean("online"));
        demo.send("valInvite","friend1",null);
        assertEquals("Luna#EUW",demo.send("valState",null,null).getString("invited"));
        assertTrue(demo.send("valEquip","vandal","locked").has("error"));
        assertTrue(demo.send("valEquip","vandal","other").getBoolean("ok"));
        JSONArray skins=demo.send("valSkins",null,null).getJSONArray("skins");
        assertFalse(skins.getJSONObject(0).getBoolean("equipped"));
        assertTrue(skins.getJSONObject(1).getBoolean("equipped"));
    }
    @Test public void collectionTracksEquippedSkinAndListsOwnedFirst()throws Exception{
        JSONObject weapon=demo.send("valCollection",null,null).getJSONArray("weapons").getJSONObject(0);
        assertEquals("base",weapon.getString("chroma"));
        assertTrue(demo.send("valEquip","vandal","other").getBoolean("ok"));
        weapon=demo.send("valCollection",null,null).getJSONArray("weapons").getJSONObject(0);
        assertEquals("other",weapon.getString("chroma"));
        assertEquals(1,weapon.getInt("tile"));
        JSONArray options=demo.send("valWeaponSkins","vandal",null).getJSONArray("skins");
        assertEquals("other",options.getJSONObject(0).getString("chroma"));
        assertFalse(options.getJSONObject(2).getBoolean("available"));
    }
}
