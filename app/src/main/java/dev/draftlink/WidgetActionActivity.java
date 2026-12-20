package dev.draftlink;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.concurrent.*;

public final class WidgetActionActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle state){
        super.onCreate(state);Language.init(this);
        String game=getIntent().getStringExtra("game"),action=getIntent().getStringExtra("action");
        if((!ConnectionWidget.LOL.equals(game) && !ConnectionWidget.VAL.equals(game)) || action==null){finish();return;}
        if(action.equals("open")){
            if(WidgetDemo.active(game)){
                Intent launch=getPackageManager().getLaunchIntentForPackage(getPackageName());
                if(launch!=null)startActivity(launch);
                finish();return;
            }
            startActivity(new Intent(this,MainActivity.class).setAction(ConnectionWidget.OPEN_GAME).putExtra("game",game)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();return;
        }
        if(!java.util.Arrays.asList("search","cancel","accept","decline").contains(action)){finish();return;}
        worker.execute(()->{
            String error=null;
            try{perform(game,action);}catch(Exception e){error=Language.t("Acción no disponible o PC sin respuesta.");}
            String message=error;
            runOnUiThread(()->{
                if(message!=null)Toast.makeText(this,message,Toast.LENGTH_LONG).show();
                ConnectionWidget.updateAll(this);finish();
            });
        });
    }
    private void perform(String game,String action)throws Exception{
        if(WidgetDemo.active(game)){WidgetDemo.perform(game,action);return;}
        if(getSharedPreferences("MainActivity",MODE_PRIVATE).getBoolean("appDisconnected",false))
            throw new IllegalStateException();
        Bridge bridge=QueueAlerts.connection;
        if(bridge==null){
            String code=new PairStore(this).load();if(code==null)throw new IllegalStateException();
            bridge=Bridge.reconnect(code);QueueAlerts.connection=bridge;ConnectionMonitor.start(bridge);
        }
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject state=checked(bridge.send(val?"valAlertState":"readyStatus",null,null));
        String phase=state.optString("phase");
        if(action.equals("search")){
            if(!val && phase.equals("None")){
                checked(bridge.send("lobby",ConnectionWidget.queue(this),null));
                for(int i=0;i<8;i++){
                    Thread.sleep(400);phase=checked(bridge.send("readyStatus",null,null)).optString("phase");
                    if(phase.equals("Lobby"))break;
                }
            }
            if(!phase.equals(val?"lobby":"Lobby"))throw new IllegalStateException();
            checked(bridge.send(val?"valQueue":"search",null,null));
            if(val)ValorantAlerts.watch();
            else if(getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()){
                if(!QueueAlerts.backgroundChoiceMade(this))QueueAlerts.setBackgroundEnabled(this,true);
                QueueAlerts.startBackground(this);
            }
        }else if(action.equals("cancel")){
            if(!phase.equals(val?"queue":"Matchmaking"))throw new IllegalStateException();
            checked(bridge.send(val?"valCancel":"cancel",null,null));
            if(val)ValorantAlerts.stop(this);
        }else{
            if(val || !phase.equals("ReadyCheck") || !state.optBoolean("pending"))throw new IllegalStateException();
            checked(bridge.send(action,null,"notification"));
            if(action.equals("accept"))QueueAlerts.notifyAccepted(this);
        }
        JSONObject after=checked(bridge.send(val?"valAlertState":"readyStatus",null,null));
        ConnectionWidget.publish(this,game,after.optString("phase"),0);
    }
    private JSONObject checked(JSONObject data){
        if(data==null || data.has("error"))throw new IllegalStateException();return data;
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
