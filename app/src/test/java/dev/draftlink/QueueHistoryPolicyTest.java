package dev.draftlink;

import org.junit.Test;
import static org.junit.Assert.*;

public class QueueHistoryPolicyTest {
    @Test public void returnsToGameWhenQueueEndsOrMatchIsReady(){
        assertFalse(QueueHistoryPolicy.shouldReturn(false,"Matchmaking",false));
        assertFalse(QueueHistoryPolicy.shouldReturn(true,"queue",false));
        assertFalse(QueueHistoryPolicy.shouldReturn(true,"",false));
        assertTrue(QueueHistoryPolicy.shouldReturn(false,"ReadyCheck",true));
        assertTrue(QueueHistoryPolicy.shouldReturn(true,"select",false));
        assertTrue(QueueHistoryPolicy.shouldReturn(false,"Lobby",false));
    }
}
