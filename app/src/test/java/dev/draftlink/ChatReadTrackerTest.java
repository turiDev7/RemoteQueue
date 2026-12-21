package dev.draftlink;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChatReadTrackerTest {
    @Test public void countsOnlyUnreadIncomingMessagesAndRestoresReadHistory()throws Exception{
        JSONArray messages=new JSONArray();
        for(int i=0;i<10;i++)messages.put(new JSONObject().put("id","m"+i).put("body","Hola"));
        messages.put(new JSONObject().put("id","mine").put("body","Hola").put("self",true));
        ChatReadTracker tracker=new ChatReadTracker(null);
        tracker.update(messages);
        assertEquals(10,tracker.unread());
        assertEquals("",ChatBadge.countLabel(0));
        assertEquals("8",ChatBadge.countLabel(8));
        assertEquals("9+",ChatBadge.countLabel(9));
        String saved=tracker.markRead();
        ChatReadTracker restored=new ChatReadTracker(saved);
        messages.put(new JSONObject().put("id","new").put("body","Nuevo"));
        restored.update(messages);
        assertEquals(1,restored.unread());
    }
    @Test public void repeatedMessagesWithoutIdsRemainDistinct()throws Exception{
        JSONObject message=new JSONObject().put("name","Luna").put("body","Hola");
        JSONArray messages=new JSONArray().put(message).put(message);
        ChatReadTracker tracker=new ChatReadTracker(null);
        tracker.update(messages);assertEquals(2,tracker.unread());
        tracker.markRead();tracker.update(messages);assertEquals(0,tracker.unread());
        messages.put(message);tracker.update(messages);assertEquals(1,tracker.unread());
    }
    @Test public void demoRepliesArriveAfterDelay()throws Exception{
        long[] time={1000};
        DemoChatReplies replies=new DemoChatReplies(()->time[0]);
        JSONArray chat=new JSONArray();
        replies.schedule(chat);replies.update(chat);assertEquals(0,chat.length());
        time[0]+=1800;replies.update(chat);assertEquals(1,chat.length());
        replies.update(chat);assertEquals(1,chat.length());
    }
}
