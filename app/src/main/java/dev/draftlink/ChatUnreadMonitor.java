package dev.draftlink;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.*;
import java.util.concurrent.*;

/** Polls the visible game's chat while its activity is active. */
final class ChatUnreadMonitor {
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final SharedPreferences prefs;
    private final Runnable changed;
    private final Runnable poll=()->refresh();
    private String channel="",open="",conversation="";
    private PartyChatDialog.Client client;
    private ChatReadTracker tracker;
    private boolean active,closed,loading;
    private int generation,count;
    ChatUnreadMonitor(Context context,String game,Runnable changed){
        prefs=context.getSharedPreferences("chat-read-"+game,Context.MODE_PRIVATE);
        this.changed=changed;
    }
    void select(String next,PartyChatDialog.Client nextClient){
        if(closed)return;
        next=next==null?"":next;
        if(channel.equals(next))return;
        channel=next;client=nextClient;open="";conversation="";tracker=null;
        count=0;generation++;timer.removeCallbacks(poll);changed.run();
        if(active && !channel.isEmpty())timer.post(poll);
    }
    void resume(){
        if(closed)return;
        active=true;timer.removeCallbacks(poll);
        if(!channel.isEmpty())timer.post(poll);
    }
    void pause(){active=false;generation++;timer.removeCallbacks(poll);}
    void close(){pause();closed=true;worker.shutdownNow();}
    int count(String target){return channel.equals(target)?count:0;}
    void opened(String target){
        if(!channel.equals(target))return;
        open=target;
        if(tracker!=null)saveRead();
        setCount(0);
    }
    void dismissed(String target){
        if(!open.equals(target))return;
        open="";
        timer.removeCallbacks(poll);
        if(active)timer.post(poll);
    }
    private void saveRead(){
        if(tracker!=null && !conversation.isEmpty())
            prefs.edit().putString(conversation,tracker.markRead()).apply();
    }
    private void setCount(int value){if(count!=value){count=value;changed.run();}}
    private void refresh(){
        if(!active || closed || channel.isEmpty() || client==null)return;
        if(loading){timer.removeCallbacks(poll);timer.postDelayed(poll,500);return;}
        loading=true;
        final int request=generation;
        final PartyChatDialog.Client source=client;
        final String target=channel;
        String action=target.equals("draft")?"chat":target.equals("valorant")?"valPartyChat":
            target.equals("valorant-pregame")?"valPregameChat":"lobbyChat";
        worker.execute(()->{
            JSONObject result=null;
            try{result=source.send(action,null,null);}catch(Exception ignored){}
            JSONObject data=result;
            timer.post(()->{
                loading=false;
                if(!active || closed || request!=generation)return;
                JSONArray messages=data==null?null:data.optJSONArray("messages");
                if(messages!=null){
                    String key=ChatReadTracker.digest(target+":"+data.optString("conversationId",target));
                    if(!key.equals(conversation)){
                        conversation=key;tracker=new ChatReadTracker(prefs.getString(key,"[]"));
                    }
                    tracker.update(messages);
                    if(open.equals(target)){saveRead();setCount(0);}
                    else setCount(tracker.unread());
                }
                timer.removeCallbacks(poll);timer.postDelayed(poll,2500);
            });
        });
    }
}
