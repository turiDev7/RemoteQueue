package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONObject;
import java.util.concurrent.*;

/** Watches an explicitly started matchmaking search while the app is in the background. */
public final class ValorantAlerts extends Service {
    private static final String WATCH="remotequeue-val-search", MATCH="remotequeue-val-match";
    private static final int WATCH_ID=48,MATCH_ID=49;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Runnable tick=this::poll;
    private boolean running;
    private static volatile boolean watching;
    static boolean watching(){return watching;}
    static void watch(){watching=true;}
    static void suspend(Context c){
        c.stopService(new Intent(c,ValorantAlerts.class));
        c.getSystemService(NotificationManager.class).cancel(MATCH_ID);
    }
    private static PendingIntent open(Context c){
        return PendingIntent.getActivity(c,MATCH_ID,new Intent(c,ValorantActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static void channels(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(WATCH,Language.t("Búsqueda de partida"),NotificationManager.IMPORTANCE_LOW));
        m.createNotificationChannel(new NotificationChannel(MATCH,Language.t("Partida encontrada"),NotificationManager.IMPORTANCE_HIGH));
    }
    static void watchNotificationSettings(Context c){
        channels(c);
        QueueAlerts.notificationSettings(c,WATCH);
    }
    static synchronized void found(Context c,String match){
        if(RemoteQueueApp.visible() || match==null || match.isEmpty())return;
        NotificationManager m=c.getSystemService(NotificationManager.class);
        if(!m.areNotificationsEnabled())return;
        android.content.SharedPreferences prefs=c.getSharedPreferences("valorant-alerts",0);
        if(match.equals(prefs.getString("lastMatch","")))return;
        channels(c);
        m.notify(MATCH_ID,new Notification.Builder(c,MATCH).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t("¡Partida encontrada!"))
            .setContentText(Language.t("Selecciona tu agente.")).setContentIntent(open(c))
            .setAutoCancel(true).build());
        prefs.edit().putString("lastMatch",match).apply();
    }
    static boolean start(Context c){
        if(!c.getSystemService(NotificationManager.class).areNotificationsEnabled())return false;
        try{c.startForegroundService(new Intent(c,ValorantAlerts.class));return true;}
        catch(RuntimeException e){return false;}
    }
    static void stop(Context c){watching=false;c.stopService(new Intent(c,ValorantAlerts.class));}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(RemoteQueueApp.visible()){stopSelf(startId);return START_NOT_STICKY;}
        try{
            channels(this);
            startForeground(WATCH_ID,new Notification.Builder(this,WATCH)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("RemoteQueue").setContentText(Language.t("Buscando partida"))
                .setContentIntent(open(this)).setOngoing(true).build());
            if(!running){running=true;timer.post(tick);}
        }catch(RuntimeException e){stopSelf(startId);}
        return START_NOT_STICKY;
    }
    private void poll(){
        Bridge client=QueueAlerts.connection;
        if(!running || client==null){stopSelf();return;}
        worker.execute(()->{
            JSONObject reply=null;
            try{reply=client.send("valAlertState",null,null);}catch(Exception ignored){}
            JSONObject state=reply;
            timer.post(()->{
                if(!running)return;
                if(state!=null)ConnectionWidget.publish(this,ConnectionWidget.VAL,state.optString("phase"),0);
                if(client.isRevoked()){
                    QueueAlerts.revokeConnection(this,client);watching=false;stopSelf();return;
                }
                if(state!=null && "select".equals(state.optString("phase"))){
                    found(this,state.optString("match"));watching=false;stopSelf();return;
                }
                if(state!=null && "lobby".equals(state.optString("phase"))){watching=false;stopSelf();return;}
                timer.postDelayed(tick,3000);
            });
        });
    }
    @Override public android.os.IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){
        running=false;timer.removeCallbacksAndMessages(null);worker.shutdownNow();
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
