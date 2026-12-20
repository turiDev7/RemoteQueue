package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONObject;
import java.util.concurrent.*;

/** Watches an explicitly started matchmaking search while the app is in the background. */
public final class ValorantAlerts extends Service {
    private static final String MATCH="remotequeue-val-match-media";
    private static final int MATCH_ID=49;
    private static boolean bound;
    private static final ServiceConnection binding=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder service){}
        @Override public void onServiceDisconnected(ComponentName name){bound=false;}
    };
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
    private static PendingIntent open(Context c){
        return PendingIntent.getActivity(c,MATCH_ID,new Intent(c,ValorantActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static void channels(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(MATCH,Language.t("Partida encontrada"),NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null,null);m.createNotificationChannel(channel);
    }
    static void watchNotificationSettings(Context c){
        channels(c);
        QueueAlerts.notificationSettings(c,MATCH);
    }
    static synchronized void found(Context c,String match){
        if(match==null || match.isEmpty())return;
        android.content.SharedPreferences prefs=c.getSharedPreferences("valorant-alerts",0);
        if(match.equals(prefs.getString("lastMatch","")))return;
        prefs.edit().putString("lastMatch",match).apply();
        MatchSound.play(c);
        if(RemoteQueueApp.visible())return;
        NotificationManager m=c.getSystemService(NotificationManager.class);
        if(!m.areNotificationsEnabled())return;
        channels(c);
        m.notify(MATCH_ID,new Notification.Builder(c,MATCH).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t("¡Partida encontrada!"))
            .setContentText(Language.t("Selecciona tu agente.")).setContentIntent(open(c))
            .setTimeoutAfter(60000).setAutoCancel(true).build());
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
            .setContentText(Language.t("Demo · Acción simulada")).setContentIntent(open).setTimeoutAfter(60000).setAutoCancel(true).build());
    }
    static boolean start(Context c){
        if(!enabled(c) || !c.getSystemService(NotificationManager.class).areNotificationsEnabled())return false;
        if(bound)return true;
        try{
            bound=c.getApplicationContext().bindService(new Intent(c,ValorantAlerts.class),binding,Context.BIND_AUTO_CREATE);
            return bound;
        }
        catch(RuntimeException e){android.util.Log.w("DraftLink","No se pudieron iniciar los avisos de VALORANT",e);return false;}
    }
    static void stop(Context c){
        watching=false;
        c.getSharedPreferences("valorant-alerts",0).edit().putBoolean("watching",false).apply();
        if(bound){c.getApplicationContext().unbindService(binding);bound=false;}
    }
    @Override public void onCreate(){
        super.onCreate();
        if(watching && enabled(this) && !MainActivity.connectionPreferences(this).getBoolean("appDisconnected",false)){
            running=true;startedAt=SystemClock.elapsedRealtime();timer.post(tick);
        }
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
    @Override public IBinder onBind(Intent intent){return new Binder();}
    @Override public void onDestroy(){
        running=false;timer.removeCallbacksAndMessages(null);worker.shutdownNow();
        super.onDestroy();
    }
}
