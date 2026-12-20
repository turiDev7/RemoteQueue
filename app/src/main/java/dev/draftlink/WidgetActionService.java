package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.concurrent.*;

/** Executes widget actions without opening an activity. */
public final class WidgetActionService extends Service {
    private static final String CHANNEL="widget-actions";
    private static final int NOTICE=55;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL,"RemoteQueue",NotificationManager.IMPORTANCE_LOW));
        startForeground(NOTICE,new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("RemoteQueue")
            .setContentText(Language.t("Buscando partida")).setOnlyAlertOnce(true).build());
        String game=intent==null?null:intent.getStringExtra("game");
        String action=intent==null?null:intent.getStringExtra("action");
        if((!ConnectionWidget.LOL.equals(game) && !ConnectionWidget.VAL.equals(game)) ||
            !java.util.Arrays.asList("search","cancel","accept","decline").contains(action)){
            if(stopSelfResult(startId))stopForeground(STOP_FOREGROUND_REMOVE);
            return START_NOT_STICKY;
        }
        worker.execute(()->{
            String error=null;
            boolean newWatch=game.equals(ConnectionWidget.VAL) && action.equals("search") && !WidgetDemo.active(game) && ValorantAlerts.enabled(this) &&
                !ValorantAlerts.watching() && !getSharedPreferences("MainActivity",MODE_PRIVATE).getBoolean("appDisconnected",false);
            if(newWatch){ValorantAlerts.watch(this);if(!ValorantAlerts.start(this))ValorantAlerts.stop(this);}
            try{perform(game,action);}catch(Exception e){
                if(newWatch)ValorantAlerts.stop(this);
                error=Language.t("Acción no disponible o PC sin respuesta.");
            }
            String message=error;
            main.post(()->{
                if(message!=null)Toast.makeText(this,message,Toast.LENGTH_LONG).show();
                ConnectionWidget.updateAll(this);
                if(stopSelfResult(startId))stopForeground(STOP_FOREGROUND_REMOVE);
            });
        });
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent intent){return null;}
    private void perform(String game,String action)throws Exception{
        if(WidgetDemo.active(game)){WidgetDemo.perform(game,action);return;}
        if(getSharedPreferences("MainActivity",MODE_PRIVATE).getBoolean("appDisconnected",false))
            throw new IllegalStateException();
        if(game.equals(ConnectionWidget.LOL) && action.equals("search") &&
            getSystemService(NotificationManager.class).areNotificationsEnabled()){
            if(!QueueAlerts.backgroundChoiceMade(this))QueueAlerts.setBackgroundEnabled(this,true);
            QueueAlerts.startBackground(this);
        }
        Bridge bridge=QueueAlerts.connection;
        if(bridge==null){
            String code=new PairStore(this).load();if(code==null)throw new IllegalStateException();
            bridge=Bridge.reconnect(code);QueueAlerts.connection=bridge;
        }
        ConnectionMonitor.start(bridge);
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject state=checked(bridge.send(val?"valAlertState":"readyStatus",null,null));
        String phase=state.optString("phase");
        if(action.equals("search")){
            if(!val && phase.equals("None")){
                checked(bridge.send("lobby",ConnectionWidget.queue(this),null));
                for(int i=0;i<8;i++){
                    Thread.sleep(400);phase=checked(bridge.send("readyStatus",null,null)).optString("phase");
                    if(phase.equals("Lobby"))break;
                }
            }
            if(!phase.equals(val?"lobby":"Lobby"))throw new IllegalStateException();
            checked(bridge.send(val?"valQueue":"search",null,null));
            if(val && ValorantAlerts.enabled(this)){ValorantAlerts.watch(this);ValorantAlerts.start(this);}
            else if(getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()){
                if(!QueueAlerts.backgroundChoiceMade(this))QueueAlerts.setBackgroundEnabled(this,true);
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
