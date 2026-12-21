package dev.draftlink;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;
import java.io.File;

final class UpdateUi {
    private final Activity activity;
    private boolean resumed,checking,downloading,requested,manualCheck,settings,installStaged;
    private Updates.Release pending;
    private Bridge bridge;
    private AlertDialog dialog;
    private String noticeTitle,noticeMessage;
    private final BroadcastReceiver installResult=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent intent){if(resumed)showInstallError();}
    };
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Runnable devPoll=()->{if(resumed && devBuild() && bridge!=null){checkDev(false);scheduleDev();}};
    private void scheduleDev(){timer.removeCallbacks(devPoll);if(resumed && devBuild() && bridge!=null)timer.postDelayed(devPoll,60000);}
    private boolean devBuild(){return activity.getPackageName().endsWith(".dev");}
    // On pre-33 Android the receiver is protected by the app's signature permission.
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    UpdateUi(Activity a){
        activity=a;
        if(Build.VERSION.SDK_INT>=33)a.registerReceiver(installResult,new IntentFilter(UpdateReceiver.RESULT),Context.RECEIVER_NOT_EXPORTED);
        else a.registerReceiver(installResult,new IntentFilter(UpdateReceiver.RESULT),
            a.getPackageName()+".permission.INTERNAL",null);
        if(!devBuild())Updates.schedule(a);
    }
    private void showInstallError(){
        String error=UpdateReceiver.takeError(activity);
        if(error!=null)popup(Language.t("No se pudo instalar la actualización"),error);
    }
    void start(Intent intent){
        if(devBuild()){
            if(Updates.UPDATE.equals(intent.getAction())){
                pending=Updates.staged(activity);
                if(pending!=null){if(resumed)begin();else installStaged=true;}
                else {requested=true;if(bridge!=null)checkDev(true);}
            }
            return;
        }
        boolean update=Updates.UPDATE.equals(intent.getAction());
        check(update,false);
    }
    void resume(){
        resumed=true;
        showInstallError();
        scheduleDev();
        if(installStaged && pending!=null){installStaged=false;begin();return;}
        if(noticeTitle!=null)popup(noticeTitle,noticeMessage);
        if(settings){
            settings=false;
            if(activity.getPackageManager().canRequestPackageInstalls())download();
            else message("Permite instalar actualizaciones desde RemoteQueue para continuar.");
        }else show();
    }
    void pause(){resumed=false;timer.removeCallbacks(devPoll);}
    void close(){if(dialog!=null)dialog.dismiss();pause();activity.unregisterReceiver(installResult);}
    void check(boolean manual){
        if(devBuild()){
            if(bridge==null){if(manual)checkSavedDev();return;}
            checkDev(manual);
            return;
        }
        check(manual,false);
    }
    void checkFromLobby(Bridge connection){
        bridge=connection;
        check(true);
    }
    private void checkSavedDev(){
        if(checking || downloading)return;
        String code=new PairStore(activity).load();
        if(code==null){message("Vincula el PC Dev para buscar actualizaciones por Wi-Fi.");return;}
        checking=true;
        Updates.worker.execute(()->{
            Updates.Release release=null;String error=null;
            try{release=Updates.local(activity,Bridge.findUpdate(code));}
            catch(Exception e){error="Comprueba que el PC Dev esté abierto y conectado a la misma red.";}
            Updates.Release result=release;String failure=error;
            activity.runOnUiThread(()->{
                checking=false;
                if(activity.isFinishing() || activity.isDestroyed())return;
                if(failure!=null){popup(Language.t("No se pudieron consultar las actualizaciones"),Language.t(failure));return;}
                pending=result;
                if(result==null){popup(Language.t("Actualizaciones"),Language.t("No hay una versión Dev más reciente en el PC."));return;}
                Updates.notifyUpdate(activity,result);show();
            });
        });
    }
    void connected(Bridge connection){
        bridge=connection;
        if(devBuild()){checkDev(false);scheduleDev();return;}
        Updates.worker.execute(()->{
            Updates.Release release=null;
            try{release=Updates.local(activity,connection);}catch(Exception ignored){}
            Updates.Release result=release;
            activity.runOnUiThread(()->{
                if(bridge!=connection || result==null || downloading || activity.isFinishing() || activity.isDestroyed())return;
                pending=result;
                if(!Updates.dismissed(activity,result.tag)){Updates.notifyUpdate(activity,result);show();}
            });
        });
    }
    private void checkDev(boolean manual){
        if(checking || downloading || bridge==null)return;
        checking=true;Bridge connection=bridge;
        Updates.worker.execute(()->{
            Updates.Release release=null;String error=null;
            try{release=Updates.local(activity,connection);}catch(Exception e){error=e.getMessage();}
            Updates.Release result=release;String failure=error;
            activity.runOnUiThread(()->{
                checking=false;
                if(bridge!=connection || activity.isFinishing() || activity.isDestroyed())return;
                boolean install=requested;requested=false;
                if(failure!=null){if(manual)popup("No se pudieron consultar las actualizaciones",failure);return;}
                pending=result;
                if(result==null){if(manual)popup("Actualizaciones","No hay una versión Dev más reciente en el PC.");return;}
                if(install){begin();return;}
                if(manual){Updates.notifyUpdate(activity,result);show();return;}
                if(!Updates.dismissed(activity,result.tag)){
                    Updates.Release saved=Updates.staged(activity);
                    if(saved!=null && saved.tag.equals(result.tag))return;
                    Updates.worker.execute(()->{
                        try{Updates.stage(activity,result);Updates.notifyUpdate(activity,result);}
                        catch(Exception ignored){}
                    });
                }
            });
        });
    }
    void disconnected(){bridge=null;timer.removeCallbacks(devPoll);if(pending!=null && pending.bridge!=null)pending=null;}
    private void check(boolean manual,boolean install){
        if(downloading)return;
        requested|=install;
        manualCheck|=manual;
        if(checking)return;
        checking=true;
        Bridge connection=bridge;
        Updates.worker.execute(()->{
            Updates.Release release=null;String error=null;
            try{
                if(connection!=null){
                    try{release=Updates.local(activity,connection);}catch(Exception ignored){}
                }
                if(release==null)release=Updates.latest(activity);
            }catch(Exception e){error=e.getMessage();}
            Updates.Release result=release;String failure=error;
            activity.runOnUiThread(()->{
                checking=false;
                boolean shouldInstall=requested;requested=false;
                boolean showResult=manualCheck;manualCheck=false;
                if(activity.isFinishing() || activity.isDestroyed())return;
                if(failure!=null){
                    if(showResult)popup("No se pudieron consultar las actualizaciones",failure);return;
                }
                pending=result;
                if(result==null){
                    if(showResult)popup("Actualizaciones","No hay una versión publicada más reciente.");return;
                }
                if(!showResult && Updates.dismissed(activity,result.tag))return;
                Updates.notifyUpdate(activity,result);
                if(shouldInstall){begin();return;}
                show();
            });
        });
    }
    private void popup(String title,String message){
        if(activity.isFinishing() || activity.isDestroyed())return;
        if(!resumed){noticeTitle=title;noticeMessage=message;return;}
        noticeTitle=null;noticeMessage=null;
        new AlertDialog.Builder(activity).setTitle(title).setMessage(message)
            .setPositiveButton(Language.t("Cerrar"),null).show();
    }
    private void show(){
        if(!resumed || pending==null || dialog!=null || downloading)return;
        if(Build.VERSION.SDK_INT>=33 && activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !activity.getSharedPreferences("updates",0).getBoolean("askedNotifications",false)){
            activity.getSharedPreferences("updates",0).edit().putBoolean("askedNotifications",true).apply();
            activity.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},12);
            return;
        }
        Updates.Release release=pending;
        dialog=new AlertDialog.Builder(activity).setTitle(Language.t("Hay una nueva versión disponible"))
            .setMessage(Language.t("RemoteQueue ")+release.tag)
            .setPositiveButton(Language.t("Actualizar"),(d,w)->begin())
            .setNegativeButton(Language.t("Cancelar"),(d,w)->dismiss(release)).create();
        dialog.setOnCancelListener(d->dismiss(release));
        dialog.setOnDismissListener(d->dialog=null);
        dialog.show();Rift.skin(dialog);
    }
    void permissionResult(){
        if(pending!=null)Updates.notifyUpdate(activity,pending);
        show();
    }
    private void dismiss(Updates.Release release){
        Updates.dismiss(activity,release.tag);pending=null;
    }
    private void begin(){
        if(!activity.getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(activity).setTitle(Language.t("Permiso de instalación"))
                .setMessage(Language.t("Android necesita que permitas instalar aplicaciones desde RemoteQueue."))
                .setNegativeButton(Language.t("Cancelar"),null).setPositiveButton(Language.t("Abrir ajustes"),(d,w)->{
                    settings=true;
                    activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:"+activity.getPackageName())));
                }).show();
            return;
        }
        download();
    }
    private void download(){
        if(pending==null || downloading)return;
        Updates.Release release=pending;
        downloading=true;message("Descargando y verificando la actualización…");
        Updates.worker.execute(()->{
            try{
                File file=Updates.verifiedStage(activity,release);
                if(file==null)file=Updates.download(activity,release);
                Updates.install(activity,file);
                activity.runOnUiThread(()->{downloading=false;pending=null;});
            }catch(Exception e){
                String error=e.getMessage()!=null?e.getMessage():e.getClass().getSimpleName();
                activity.runOnUiThread(()->{downloading=false;popup("No se pudo actualizar",error);});
            }
        });
    }
    private void message(String text){Toast.makeText(activity,text,Toast.LENGTH_LONG).show();}
}
