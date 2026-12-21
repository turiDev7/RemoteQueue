package dev.draftlink;

import org.json.*;
import java.util.*;
import java.util.function.LongSupplier;

/** Delivers a local reply after a short delay in the demo chat. */
final class DemoChatReplies {
    private static final class Reply {
        final JSONArray chat;
        final long due;
        final String name;
        Reply(JSONArray chat,long due,String name){this.chat=chat;this.due=due;this.name=name;}
    }
    private final LongSupplier clock;
    private final List<Reply> pending=new ArrayList<>();
    DemoChatReplies(LongSupplier clock){this.clock=clock;}
    void schedule(JSONArray chat){schedule(chat,"Luna#EUW");}
    void schedule(JSONArray chat,String name){pending.add(new Reply(chat,clock.getAsLong()+1800,name));}
    void update(JSONArray chat)throws JSONException{
        Iterator<Reply> it=pending.iterator();
        while(it.hasNext()){
            Reply reply=it.next();
            if(reply.chat==chat && clock.getAsLong()>=reply.due){
                chat.put(new JSONObject().put("name",reply.name).put("body",Language.t("¡Recibido!")));
                it.remove();
            }
        }
    }
}
