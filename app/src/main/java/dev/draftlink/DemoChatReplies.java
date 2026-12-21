package dev.draftlink;

import org.json.*;
import java.util.*;
import java.util.function.LongSupplier;

/** Delivers a local reply after a short delay in the demo chat. */
final class DemoChatReplies {
    private static final class Reply {
        final JSONArray chat;
        final long due;
        Reply(JSONArray chat,long due){this.chat=chat;this.due=due;}
    }
    private final LongSupplier clock;
    private final List<Reply> pending=new ArrayList<>();
    DemoChatReplies(LongSupplier clock){this.clock=clock;}
    void schedule(JSONArray chat){pending.add(new Reply(chat,clock.getAsLong()+1800));}
    void update(JSONArray chat)throws JSONException{
        Iterator<Reply> it=pending.iterator();
        while(it.hasNext()){
            Reply reply=it.next();
            if(reply.chat==chat && clock.getAsLong()>=reply.due){
                chat.put(new JSONObject().put("name","Luna#EUW").put("body",Language.t("¡Recibido!")));
                it.remove();
            }
        }
    }
}
