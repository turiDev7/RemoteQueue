package dev.draftlink;

import android.Manifest;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;

/** Keeps the PC link available while the user is outside the app. */
public final class ConnectionService extends Service {
    private static final String CHANNEL="pc-connection";
    private static final int NOTICE=48;
    private static final int PERMISSION_REQUEST=84;

    static void start(Context context){
        if(MainActivity.connectionPreferences(context).getBoolean("appDisconnected",false))return;
        try{
            Intent intent=new Intent(context,ConnectionService.class);
            if(Build.VERSION.SDK_INT>=26)context.startForegroundService(intent);
            else context.startService(intent);
        }catch(RuntimeException e){
            android.util.Log.w("DraftLink","No se pudo iniciar el servicio de conexión",e);
        }
    }
    static void stop(Context context){context.stopService(new Intent(context,ConnectionService.class));}
    static void requestPermission(Activity activity){
        if(Build.VERSION.SDK_INT<33 || activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)return;
        android.content.SharedPreferences prefs=activity.getSharedPreferences("connection-service",0);
        if(prefs.getBoolean("permissionAsked",false))return;
        prefs.edit().putBoolean("permissionAsked",true).apply();
        activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},PERMISSION_REQUEST);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(MainActivity.connectionPreferences(this).getBoolean("appDisconnected",false)){
            stopSelf(startId);return START_NOT_STICKY;
        }
        NotificationManager manager=getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL,Language.t("Conexión al PC"),NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);channel.enableVibration(false);
            manager.createNotificationChannel(channel);
        }
        Intent open=new Intent(this,MainActivity.class).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        Notification notice=builder.setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("RemoteQueue").setContentText(Language.t("Manteniendo la conexión al PC"))
            .setContentIntent(tap).setOngoing(true).setOnlyAlertOnce(true)
            .setSound(null).setPriority(Notification.PRIORITY_LOW).setCategory(Notification.CATEGORY_SERVICE).build();
        startForeground(NOTICE,notice);
        ConnectionMonitor.restoreSaved();
        LeagueWidgetDraft.start(this);
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){
        if(!WidgetDemo.active(ConnectionWidget.LOL))LeagueWidgetDraft.stop();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
