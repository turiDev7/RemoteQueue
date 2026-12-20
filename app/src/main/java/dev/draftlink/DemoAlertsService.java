package dev.draftlink;

import android.app.Service;
import android.content.*;
import android.os.IBinder;

/** Keeps a short simulated queue running while the demo is in the background. */
public final class DemoAlertsService extends Service {
    private static boolean requested;
    private static final ServiceConnection binding=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder service){}
        @Override public void onServiceDisconnected(ComponentName name){requested=false;}
    };

    static void start(Context c){
        if(requested)return;
        try{
            requested=c.getApplicationContext().bindService(new Intent(c,DemoAlertsService.class),binding,Context.BIND_AUTO_CREATE);
        }catch(RuntimeException e){
            requested=false;
            android.util.Log.w("DraftLink","No se pudo iniciar el aviso de demo",e);
        }
    }
    static void stop(Context c){
        if(requested){requested=false;c.getApplicationContext().unbindService(binding);}
    }
    @Override public IBinder onBind(Intent intent){return new android.os.Binder();}
}
