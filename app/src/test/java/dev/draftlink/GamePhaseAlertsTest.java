package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class GamePhaseAlertsTest {
    @Test public void onlyConfirmedSelectionAndGamePhasesAnnounce(){
        assertEquals("select",GamePhaseAlerts.phase(false,"ChampSelect"));
        assertEquals("game",GamePhaseAlerts.phase(false,"InProgress"));
        assertEquals("",GamePhaseAlerts.phase(false,"GameStart"));
        assertEquals("",GamePhaseAlerts.phase(false,"ReadyCheck"));
        assertEquals("select",GamePhaseAlerts.phase(true,"select"));
        assertEquals("game",GamePhaseAlerts.phase(true,"game"));
        for(String phase:new String[]{"queue","lobby",""})assertEquals("",GamePhaseAlerts.phase(true,phase));
    }
}
