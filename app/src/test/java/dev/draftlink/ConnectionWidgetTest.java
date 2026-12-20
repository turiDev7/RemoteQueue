package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectionWidgetTest {
    @Test public void actionsFollowEachGamesPhase(){
        assertEquals("search",ConnectionWidget.primary("lol","Lobby"));
        assertEquals("cancel",ConnectionWidget.primary("lol","Matchmaking"));
        assertEquals("accept",ConnectionWidget.primary("lol","ReadyCheck"));
        assertEquals("open",ConnectionWidget.primary("lol","ChampSelect"));
        assertEquals("search",ConnectionWidget.primary("valorant","lobby"));
        assertEquals("cancel",ConnectionWidget.primary("valorant","queue"));
        assertEquals("open",ConnectionWidget.primary("valorant","select"));
    }
}
