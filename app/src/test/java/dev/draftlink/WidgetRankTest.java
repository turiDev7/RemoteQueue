package dev.draftlink;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class WidgetRankTest {
    @Test public void choosesTheRequestedRankedQueue()throws Exception{
        JSONObject data=StatsDemo.rank(false);
        assertEquals("GOLD",WidgetRank.select(data,false,420).getString("tier"));
        assertEquals("SILVER",WidgetRank.select(data,false,440).getString("tier"));
        assertNull(WidgetRank.select(data,false,450));
        assertNull(WidgetRank.select(data,false,400));
        assertEquals("competitive",WidgetRank.select(StatsDemo.rank(true),true,0).getString("queue"));
        assertNull(WidgetRank.select(new JSONObject(),false,420));
    }
    @Test public void calculatesWinRateOnlyWhenResultsExist()throws Exception{
        assertEquals("48.4%",WidgetRank.winRate(new JSONObject().put("wins",15).put("losses",16)));
        assertEquals("",WidgetRank.winRate(new JSONObject().put("wins",0).put("losses",0)));
        assertEquals("",WidgetRank.winRate(new JSONObject().put("wins",10)));
    }
}
