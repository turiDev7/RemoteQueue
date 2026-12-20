package dev.draftlink;

import android.content.*;
import android.os.IBinder;

/** Keeps the local service bound until a widget action has completed. */
public final class WidgetActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(ConnectionWidget.SOUND.equals(intent.getAction())){
            MatchSound.setEnabled(context,!MatchSound.enabled(context));
            ConnectionWidget.updateAll(context);return;
        }
        String game=intent.getStringExtra("game"),action=intent.getStringExtra("action");
        if(game==null || action==null)return;
        Context app=context.getApplicationContext();
        PendingResult pending=goAsync();
        ServiceConnection connection=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName name,IBinder service){
                try{
                    ((WidgetActionService.LocalBinder)service).execute(game,action,()->app.unbindService(this));
                }finally{pending.finish();}
            }
            @Override public void onServiceDisconnected(ComponentName name){}
        };
        try{
            if(!app.bindService(new Intent(app,WidgetActionService.class),connection,Context.BIND_AUTO_CREATE))pending.finish();
        }catch(RuntimeException e){pending.finish();}
    }
}
