package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class RankDisplayTest {
    @Test public void leagueDivisionsExcludePlaceholdersAndApexRanks(){
        assertEquals("II",RankDisplay.leagueDivision("GOLD","II"));
        assertEquals("",RankDisplay.leagueDivision("MASTER","NA"));
        assertEquals("",RankDisplay.leagueDivision("GRANDMASTER","I"));
        assertEquals("",RankDisplay.leagueDivision("SILVER","NA"));
    }
    @Test public void iconsMatchKnownRanksOnly(){
        assertEquals("ranks/lol-master.png",RankDisplay.icon(false,"MASTER"));
        assertEquals("ranks/val-14.png",RankDisplay.icon(true,"14"));
        assertNull(RankDisplay.icon(false,"NONE"));
        assertNull(RankDisplay.icon(true,"0"));
        assertNull(RankDisplay.icon(true,"28"));
    }
}
