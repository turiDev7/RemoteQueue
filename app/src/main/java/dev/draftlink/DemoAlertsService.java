package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.IBinder;

/** Keeps a short simulated queue running while the demo is in the background. */
public final class DemoAlertsService extends Service {
    private static volatile boolean requested;
    private static final String CHANNEL="demo-search";

    static void start(Context c){
        if(requested || !c.getSystemService(NotificationManager.class).areNotificationsEnabled())return;
        try{
            requested=true;
            c.startForegroundService(new Intent(c,DemoAlertsService.class));
        }catch(RuntimeException e){
            requested=false;
            android.util.Log.w("DraftLink","No se pudo iniciar el aviso de demo",e);
        }
    }
    static void stop(Context c){
        if(requested){requested=false;c.stopService(new Intent(c,DemoAlertsService.class));}
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL,Language.t("Búsqueda de partida"),NotificationManager.IMPORTANCE_LOW));
        startForeground(56,new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("RemoteQueue")
            .setContentText(Language.t("Demo · Acción simulada")).setOngoing(true).build());
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onTimeout(int startId){stopSelf();}
    @Override public void onTimeout(int startId,int type){stopSelf();}
    @Override public void onDestroy(){requested=false;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
