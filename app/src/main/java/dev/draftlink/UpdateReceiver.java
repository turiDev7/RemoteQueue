package dev.draftlink;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;

public final class UpdateReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(Updates.CANCEL.equals(action)){
            Updates.dismiss(c,intent.getStringExtra("tag"));return;
        }
        if("dev.draftlink.INSTALL".equals(action)){
            int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
                Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if(confirm!=null)c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }else if(status!=PackageInstaller.STATUS_SUCCESS){
                String detail=intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                Toast.makeText(c,Language.t("No se pudo instalar la actualización")+
                    (detail==null?"":" · "+detail),Toast.LENGTH_LONG).show();
            }
            return;
        }
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
            c.getSystemService(NotificationManager.class).cancel(52);
            Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|
                Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            // Let the user reopen the app from the notification.
            if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("draftlink-updated","RemoteQueue actualizado",NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent tap=PendingIntent.getActivity(c,54,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            nm.notify(54,new Notification.Builder(c,"draftlink-updated").setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("RemoteQueue actualizado").setContentText("Abrir la nueva versión")
                .setContentIntent(tap).setAutoCancel(true).build());
        }
    }
}
