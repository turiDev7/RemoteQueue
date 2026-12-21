package dev.draftlink;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectionAndStatsTest {
    @Test public void demoProfilesHaveTheirOwnRanksAndHistory()throws Exception{
        for(boolean valorant:new boolean[]{false,true}){
            assertEquals(67,StatsDemo.rank(valorant,"guest").getJSONArray("ranks").getJSONObject(0).getInt("points"));
            assertEquals(valorant?"Sova":"Orianna",StatsDemo.history(valorant,0,1000000000L,"guest")
                .getJSONArray("matches").getJSONObject(0).getString("name"));
        }
    }
    @Test public void retriesBackOffAndRemainBounded(){
        assertEquals(5000,ConnectionPolicy.retryDelay(0));
        assertEquals(5000,ConnectionPolicy.retryDelay(1));
        assertEquals(10000,ConnectionPolicy.retryDelay(2));
        assertEquals(20000,ConnectionPolicy.retryDelay(3));
        assertEquals(30000,ConnectionPolicy.retryDelay(100));
    }
    @Test public void bothDemosHaveRanksAndPaginatedLocalHistory()throws Exception{
        for(boolean valorant:new boolean[]{false,true}){
            assertTrue(StatsDemo.rank(valorant).getJSONArray("ranks").length()>0);
            JSONObject first=StatsDemo.history(valorant,0,1000000000L);
            assertTrue(first.getBoolean("hasMore"));
            JSONObject last=first;
            while(last.getBoolean("hasMore"))last=StatsDemo.history(valorant,last.getInt("next"),1000000000L);
            assertFalse(last.getBoolean("hasMore"));
            assertEquals(12,last.getInt("next"));
            assertTrue(first.getJSONArray("matches").getJSONObject(0).has("kills"));
            JSONObject match=first.getJSONArray("matches").getJSONObject(0);
            assertTrue(match.has(valorant?"agentId":"championId"));
            assertEquals(10,match.getJSONArray("players").length());
            assertTrue(match.getJSONArray("players").getJSONObject(0).getBoolean("self"));
            assertFalse(match.getJSONArray("players").getJSONObject(9).getBoolean("ally"));
        }
    }
}
