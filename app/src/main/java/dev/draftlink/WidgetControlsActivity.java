package dev.draftlink;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Toast;
import org.json.*;
import java.util.ArrayList;
import java.util.concurrent.*;

/** Selection dialogs launched explicitly from the home-screen widget. */
public final class WidgetControlsActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private String game;
    private boolean val;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);Language.init(this);
        game=getIntent().getStringExtra("game");
        if(!ConnectionWidget.LOL.equals(game) && !ConnectionWidget.VAL.equals(game)){finish();return;}
        val=game.equals(ConnectionWidget.VAL);
        String control=getIntent().getStringExtra("control");
        if("statsDialog".equals(control)){
            HistoryActivity.open(this,val,WidgetDemo.active(game));finish();return;
        }
        if(!"mode".equals(control) && !"invite".equals(control)){finish();return;}
        load(control);
    }

    private void load(String control){
        worker.execute(()->{
            try{
                boolean invite=control.equals("invite");
                JSONObject state=WidgetSummary.read(this,game,val?"valState":"state",null);
                String phase=state.optString("phase");
                if(val?!phase.equals("lobby"):(!phase.equals("Lobby") && !phase.equals("None")))
                    throw new IllegalStateException();
                JSONObject data=invite?WidgetSummary.read(this,game,val?"valFriends":"friends",null):state;
                runOnUiThread(()->{
                    if(isFinishing() || isDestroyed())return;
                    if(invite)showFriends(data,phase);else showModes(data);
                });
            }catch(Exception e){failure();}
        });
    }

    private void showModes(JSONObject state){
        ArrayList<String> names=new ArrayList<>(),keys=new ArrayList<>();
        int selected=-1;
        if(val){
            if(!state.optBoolean("owner")){failure();return;}
            JSONArray queues=state.optJSONArray("queues");
            for(int i=0;queues!=null && i<queues.length();i++){
                String key=queues.optString(i);
                if(key.equals(state.optString("queue")))selected=keys.size();
                keys.add(key);names.add(ValorantActivity.modeName(key));
            }
        }else{
            JSONArray unavailable=state.optJSONArray("unavailableModes");
            for(int id:WidgetSummary.QUEUES){
                boolean disabled=false;
                for(int i=0;unavailable!=null && i<unavailable.length();i++)if(unavailable.optInt(i)==id)disabled=true;
                if(disabled)continue;
                if(id==state.optInt("queue"))selected=keys.size();
                keys.add(String.valueOf(id));names.add(WidgetSummary.leagueMode(id));
            }
        }
        if(keys.isEmpty()){failure();return;}
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Cambiar modo"))
            .setSingleChoiceItems(names.toArray(new String[0]),selected,(d,index)->{
                d.dismiss();String key=keys.get(index);
                execute(()->{
                    if(val)WidgetSummary.selectValorantMode(this,key);
                    else WidgetSummary.selectLeagueMode(this,Integer.parseInt(key));
                });
            }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create();
        dialog.setOnCancelListener(d->finish());dialog.show();Rift.skin(dialog);
    }

    private void showFriends(JSONObject data,String phase){
        JSONArray friends=data.optJSONArray("friends");
        if(friends==null || friends.length()==0){
            Toast.makeText(this,Language.t("No hay amigos disponibles."),Toast.LENGTH_LONG).show();finish();return;
        }
        java.util.function.Consumer<JSONObject> choose=f->execute(()->{
            if(!val && phase.equals("None"))WidgetSummary.read(this,game,"lobby",ConnectionWidget.queue(this));
            WidgetSummary.read(this,game,val?"valInvite":"invite",f.optString("id"));
        });
        if(val)Picker.show(this,Language.t("Invitar a la sala"),friends,false,choose);
        else FriendsPicker.show(this,friends,data.optJSONArray("folders"),choose);
        // The pickers dismiss themselves on selection. Closing them returns to the launcher.
        // Finish on window focus return after a cancelled picker.
        pickerShown=true;
    }

    private boolean pickerShown,focusedOnce;
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(!focused && pickerShown)focusedOnce=true;
        if(focused && focusedOnce && pickerShown){pickerShown=false;focusedOnce=false;finish();}
    }
    interface Operation {void run()throws Exception;}
    private void execute(Operation operation){
        pickerShown=false;
        worker.execute(()->{
            try{
                operation.run();
                runOnUiThread(()->{
                    ConnectionWidget.updateAll(this);
                    Toast.makeText(this,Language.t("Acción completada"),Toast.LENGTH_SHORT).show();finish();
                });
            }catch(Exception e){failure();}
        });
    }
    private void failure(){
        runOnUiThread(()->{
            if(isFinishing() || isDestroyed())return;
            Toast.makeText(this,Language.t("Acción no disponible o PC sin respuesta."),Toast.LENGTH_LONG).show();finish();
        });
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
