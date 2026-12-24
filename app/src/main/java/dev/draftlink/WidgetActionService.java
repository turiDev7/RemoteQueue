package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.concurrent.*;

/** Executes widget actions without opening an activity. */
public final class WidgetActionService extends Service {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());

    final class LocalBinder extends Binder {
        void execute(String game,String action,Runnable done){runAction(game,action,done);}
    }
    private final LocalBinder binder=new LocalBinder();
    private void runAction(String game,String action,Runnable done){
        boolean draftLock=action.startsWith("draftLock_") || action.startsWith("valLock_");
        if((!ConnectionWidget.LOL.equals(game) && !ConnectionWidget.VAL.equals(game)) ||
            (!draftLock && !java.util.Arrays.asList("search","cancel","accept","decline","invitationAccept","mode","stats","alerts","choose","confirm","reconnect","playAgain").contains(action))){
            done.run();return;
        }
        worker.execute(()->{
            String error=null;
            boolean newWatch=game.equals(ConnectionWidget.VAL) && action.equals("search") && !WidgetDemo.active(game) && ValorantAlerts.enabled(this) &&
                !ValorantAlerts.watching() && !MainActivity.connectionPreferences(this).getBoolean("appDisconnected",false);
            if(newWatch){ValorantAlerts.watch(this);if(!ValorantAlerts.start(this))ValorantAlerts.stop(this);}
            try{perform(game,action);}catch(Exception e){
                if(newWatch)ValorantAlerts.stop(this);
                error=Language.t("Acción no disponible o PC sin respuesta.");
            }
            String message=error;
            main.post(()->{
                if(message!=null)Toast.makeText(this,message,Toast.LENGTH_LONG).show();
                ConnectionWidget.updateAll(this);
                done.run();
            });
        });
    }
    @Override public IBinder onBind(Intent intent){return binder;}
    private void perform(String game,String action)throws Exception{
        if(action.equals("reconnect")){
            PairStore store=new PairStore(this);
            String code=store.load();if(code==null || store.revoked())throw new IllegalStateException();
            Bridge client=Bridge.reconnect(code);
            store.save(client.savedCode());
            MainActivity.connectionPreferences(this).edit().remove("appDisconnected").apply();
            QueueAlerts.connection=client;ConnectionMonitor.start(client);ConnectionService.start(this);return;
        }
        if(action.equals("stats")){WidgetSummary.toggleStats(this,game);return;}
        if(action.startsWith("valLock_") && game.equals(ConnectionWidget.VAL)){
            String[] parts=action.split("_",-1);
            if(parts.length!=3)throw new IllegalArgumentException();
            WidgetSummary.selectValorant(this,parts[1],parts[2],true);return;
        }
        if(action.startsWith("draftLock_") && game.equals(ConnectionWidget.LOL)){
            String[] parts=action.split("_");
            if(parts.length!=4)throw new IllegalArgumentException();
            WidgetSummary.lockLeagueChampion(this,parts[1],Integer.parseInt(parts[2]),Integer.parseInt(parts[3]));return;
        }
        if(action.equals("alerts")){
            WidgetSummary.toggleAlerts(this,game);return;
        }
        if(action.equals("mode")){WidgetSummary.nextMode(this,game);return;}
        if(action.equals("choose") || action.equals("confirm")){WidgetSummary.draftAction(this,game,action.equals("confirm"));return;}
        if(WidgetDemo.active(game)){WidgetDemo.perform(game,action);return;}
        if(MainActivity.connectionPreferences(this).getBoolean("appDisconnected",false))
            throw new IllegalStateException();
        if(game.equals(ConnectionWidget.LOL) && action.equals("search") &&
            getSystemService(NotificationManager.class).areNotificationsEnabled()){
            if(!QueueAlerts.backgroundEnabled(this))QueueAlerts.setBackgroundEnabled(this,true);
            QueueAlerts.startBackground(this);
        }
        Bridge bridge=QueueAlerts.connection;
        if(bridge==null){
            String code=new PairStore(this).load();if(code==null)throw new IllegalStateException();
            bridge=Bridge.reconnect(code);QueueAlerts.connection=bridge;
        }
        ConnectionMonitor.start(bridge);
        ConnectionService.start(this);
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject state=checked(bridge.send(val?"valAlertState":"readyStatus",null,null));
        String phase=state.optString("phase");
        if(action.equals("invitationAccept")){
            if(val || !phase.equals("None"))throw new IllegalStateException();
            String invitation=ConnectionWidget.pendingInvite(this);
            JSONObject invitations=bridge.send("state",null,null);
            org.json.JSONArray list=invitations.optJSONArray("invites");
            boolean available=false;
            for(int i=0;list!=null && i<list.length();i++){
                JSONObject item=list.optJSONObject(i);
                if(item!=null && item.optBoolean("allowed",true) && invitation.equals(item.optString("id")))available=true;
            }
            if(!available || invitation.isEmpty())throw new IllegalStateException();
            checked(bridge.send("reply",invitation,"accept"));
        }else if(action.equals("playAgain")){
            if(val || !phase.equals("EndOfGame"))throw new IllegalStateException();
            checked(bridge.send("playAgain",null,null));
        }else if(action.equals("search")){
            if(!val && phase.equals("None")){
                checked(bridge.send("lobby",ConnectionWidget.queue(this),null));
                for(int i=0;i<8;i++){
                    Thread.sleep(400);phase=checked(bridge.send("readyStatus",null,null)).optString("phase");
                    if(phase.equals("Lobby"))break;
                }
            }
            if(!phase.equals(val?"lobby":"Lobby"))throw new IllegalStateException();
            checked(bridge.send(val?"valQueue":"search",null,null));
            if(val){if(ValorantAlerts.enabled(this)){ValorantAlerts.watch(this);ValorantAlerts.start(this);}}
            else if(getSystemService(NotificationManager.class).areNotificationsEnabled()){
                if(!QueueAlerts.backgroundEnabled(this))QueueAlerts.setBackgroundEnabled(this,true);
                QueueAlerts.startBackground(this);
            }
        }else if(action.equals("cancel")){
            if(!phase.equals(val?"queue":"Matchmaking"))throw new IllegalStateException();
            checked(bridge.send(val?"valCancel":"cancel",null,null));
            if(val)ValorantAlerts.stop(this);
        }else{
            if(val || !phase.equals("ReadyCheck") || !state.optBoolean("pending"))throw new IllegalStateException();
            checked(bridge.send(action,null,"notification"));
            if(action.equals("accept"))QueueAlerts.notifyAccepted(this);
        }
        // The command has already succeeded. A failed refresh must not report it as failed.
        try{
            JSONObject after=checked(bridge.send(val?"valAlertState":"readyStatus",null,null));
            ConnectionWidget.publish(this,game,after.optString("phase"),0);
        }catch(Exception ignored){}
    }
    private JSONObject checked(JSONObject data){
        if(data==null || data.has("error"))throw new IllegalStateException();return data;
    }
    @Override public void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
