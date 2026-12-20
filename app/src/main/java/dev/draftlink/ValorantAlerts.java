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
    private long startedAt;
    private static volatile boolean watching;
    static boolean enabled(Context c){return c.getSharedPreferences("valorant-alerts",0).getBoolean("enabled",true);}
    static void setEnabled(Context c,boolean enabled){
        c.getSharedPreferences("valorant-alerts",0).edit().putBoolean("enabled",enabled).apply();
        if(!enabled)stop(c);
    }
    static void initialize(Context c){watching=c.getSharedPreferences("valorant-alerts",0).getBoolean("watching",false);}
    static boolean watching(){return watching;}
    static void watch(Context c){
        watching=true;
        c.getSharedPreferences("valorant-alerts",0).edit().putBoolean("watching",true).apply();
    }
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
    static void demoFound(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        if(!m.areNotificationsEnabled())return;
        channels(c);
        Intent launch=c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if(launch==null)return;
        PendingIntent open=PendingIntent.getActivity(c,MATCH_ID,launch,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        m.notify(MATCH_ID,new Notification.Builder(c,MATCH).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t("¡Partida encontrada!"))
            .setContentText(Language.t("Demo · Acción simulada")).setContentIntent(open).setAutoCancel(true).build());
    }
    static boolean start(Context c){
        if(!enabled(c) || !c.getSystemService(NotificationManager.class).areNotificationsEnabled())return false;
        try{c.startForegroundService(new Intent(c,ValorantAlerts.class));return true;}
        catch(RuntimeException e){android.util.Log.w("DraftLink","No se pudieron iniciar los avisos de VALORANT",e);return false;}
    }
    static void stop(Context c){
        watching=false;
        c.getSharedPreferences("valorant-alerts",0).edit().putBoolean("watching",false).apply();
        c.stopService(new Intent(c,ValorantAlerts.class));
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(!watching || !enabled(this) || getSharedPreferences("MainActivity",0).getBoolean("appDisconnected",false)){
            stopSelf(startId);return START_NOT_STICKY;
        }
        try{
            channels(this);
            startForeground(WATCH_ID,new Notification.Builder(this,WATCH)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("RemoteQueue").setContentText(Language.t("Buscando partida"))
                .setContentIntent(open(this)).setOngoing(true).build());
            if(!running){running=true;startedAt=SystemClock.elapsedRealtime();timer.post(tick);}
        }catch(RuntimeException e){stopSelf(startId);}
        return START_STICKY;
    }
    private void poll(){
        Bridge client=QueueAlerts.connection;
        if(!running)return;
        worker.execute(()->{
            Bridge current=client==null?QueueAlerts.restoreConnection(this):client;
            JSONObject reply=null;
            try{if(current!=null)reply=current.send("valAlertState",null,null);}catch(Exception ignored){}
            JSONObject state=reply;
            timer.post(()->{
                if(!running)return;
                if(state!=null)ConnectionWidget.publish(this,ConnectionWidget.VAL,state.optString("phase"),0);
                if(current!=null && current.isRevoked()){
                    QueueAlerts.revokeConnection(this,current);stop(this);return;
                }
                if(state!=null && "select".equals(state.optString("phase"))){
                    found(this,state.optString("match"));stop(this);return;
                }
                if(state!=null && "lobby".equals(state.optString("phase")) &&
                    SystemClock.elapsedRealtime()-startedAt>20000){stop(this);return;}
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
