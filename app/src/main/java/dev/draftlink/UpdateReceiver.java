package dev.draftlink;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;

public final class UpdateReceiver extends BroadcastReceiver {
    static final String RESULT="dev.draftlink.INSTALL_RESULT";
    static String takeError(Context c){
        SharedPreferences prefs=c.getSharedPreferences("updates",0);
        String error=prefs.getString("installError",null);
        if(error!=null)prefs.edit().remove("installError").apply();
        return error;
    }
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(Updates.CANCEL.equals(action)){
            Updates.dismiss(c,intent.getStringExtra("tag"));return;
        }
        if("dev.draftlink.INSTALL".equals(action)){
            int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
                Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
                try{
                    if(confirm==null)throw new IllegalStateException("Android no proporcionó la confirmación");
                    c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                }catch(RuntimeException e){reportError(c,e.toString());}
            }else if(status!=PackageInstaller.STATUS_SUCCESS){
                String detail=intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                String error="Android ("+status+")"+(detail==null?"":" · "+detail);
                reportError(c,error);
            }else{
                c.getSharedPreferences("updates",0).edit().remove("installError").apply();
            }
            return;
        }
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
            // Replacing the APK stops the old process and its heartbeat.
            String code=new PairStore(c).load();
            if(code!=null){
                PendingResult pending=goAsync();
                new Thread(()->{
                    try{new Bridge(code).send("suspend",null,null);}catch(Exception ignored){}
                    finally{pending.finish();}
                },"update-link-release").start();
            }
            c.getSharedPreferences("staged-update",0).edit().clear().commit();
            new java.io.File(c.getCacheDir(),"staged-update.apk").delete();
            DevUpdateJob.schedule(c);
            ConnectionWidget.updateAll(c);
            c.getSystemService(NotificationManager.class).cancel(52);
            Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|
                Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            // Let the user reopen the app from the notification.
            if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("draftlink-updated","RemoteQueue actualizado",NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent tap=PendingIntent.getActivity(c,54,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            nm.notify(54,new Notification.Builder(c,"draftlink-updated").setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(Language.t("RemoteQueue actualizado")).setContentText(Language.t("Abrir la nueva versión"))
                .setContentIntent(tap).setAutoCancel(true).build());
        }
    }
    private static void reportError(Context c,String error){
        c.getSharedPreferences("updates",0).edit().putString("installError",error).apply();
        c.sendBroadcast(new Intent(RESULT).setPackage(c.getPackageName()));
    }
}
