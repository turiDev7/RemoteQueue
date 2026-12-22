package dev.draftlink;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.*;
import java.util.ArrayList;
import java.util.concurrent.*;

/** Selection dialogs launched explicitly from the home-screen widget. */
public final class WidgetControlsActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private String game;
    private boolean val;
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean openingPicker;
    private final Runnable refreshBoard=new Runnable(){
        @Override public void run(){
            if(boardImage==null || isFinishing())return;
            boardImage.setImageBitmap(LeagueWidgetDraft.board());
            boardImage.setContentDescription(LeagueWidgetDraft.description());
            if(boardDialog!=null && boardDialog.getButton(AlertDialog.BUTTON_POSITIVE)!=null)
                boardDialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(
                    java.util.Arrays.asList("ban","pick","intent").contains(LeagueWidgetDraft.turn()));
            timer.postDelayed(this,1000);
        }
    };
    private android.widget.ImageView boardImage;
    private AlertDialog boardDialog;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);Language.init(this);
        game=getIntent().getStringExtra("game");
        if(!ConnectionWidget.LOL.equals(game) && !ConnectionWidget.VAL.equals(game)){finish();return;}
        val=game.equals(ConnectionWidget.VAL);
        String control=getIntent().getStringExtra("control");
        if("statsDialog".equals(control)){
            HistoryActivity.open(this,val,WidgetDemo.active(game));finish();return;
        }
        if("roster".equals(control)){showLobbyRoster();return;}
        if("member".equals(control)){showMemberActions(getIntent().getStringExtra("target"));return;}
        if("roles".equals(control) && !val){loadRoles();return;}
        if("draftChoose".equals(control) && !val){loadChampions();return;}
        if("draftBoard".equals(control) && !val){showDraftBoard();return;}
        if("runes".equals(control) && !val){loadRunes();return;}
        if("skins".equals(control) && !val){loadSkins();return;}
        if("swaps".equals(control) && !val){loadSwaps();return;}
        if(val && "more".equals(control)){valorantMenu();return;}
        if(val && "valChoose".equals(control)){loadValorantAgents("");return;}
        if(val && "valBoard".equals(control)){showValorantBoard();return;}
        if(val && "collection".equals(control)){loadValorantCollection();return;}
        if(!"mode".equals(control) && !"invite".equals(control)){finish();return;}
        load(control);
    }
    private interface DataAction {void show(JSONObject data);}
    private void loadSkins(){
        data("state",null,state->{
            int champion=state.optInt("locked");
            if(!state.optString("phase").equals("ChampSelect") || champion<=0){failure();return;}
            data("skins",champion,result->{
                JSONArray list=result.optJSONArray("skins");
                ArrayList<JSONObject> skins=new ArrayList<>();
                for(int i=0;list!=null && i<list.length();i++){
                    JSONObject skin=list.optJSONObject(i);
                    if(skin!=null && skin.optBoolean("available",true))skins.add(skin);
                }
                if(skins.isEmpty()){failure();return;}
                String[] names=new String[skins.size()];
                for(int i=0;i<names.length;i++)names[i]=skins.get(i).optString("name");
                closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Aspectos"))
                    .setItems(names,(d,i)->chooseSkin(skins.get(i),champion,state.optInt("skin")))
                    .setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
            });
        });
    }
    private void chooseSkin(JSONObject skin,int champion,int selected){
        int base=skin.optInt("id");
        ArrayList<Integer> ids=new ArrayList<>();
        ArrayList<String> names=new ArrayList<>();
        ids.add(base);names.add(skin.optString("name"));
        JSONArray colors=skin.optJSONArray("chromas");
        for(int i=0;colors!=null && i<colors.length();i++){
            JSONObject color=colors.optJSONObject(i);
            if(color!=null && color.optBoolean("available")){
                ids.add(color.optInt("id"));names.add(color.optString("name"));
            }
        }
        // The client only accepts a chroma for the currently equipped skin.
        if(ids.size()>1 && ids.contains(selected)){
            closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Chromas"))
                .setSingleChoiceItems(names.toArray(new String[0]),ids.indexOf(selected),(d,i)->{
                    d.dismiss();int id=ids.get(i);
                    execute(()->WidgetSummary.read(this,game,"skin",id,champion));
                }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
        }else execute(()->WidgetSummary.read(this,game,"skin",base,champion));
    }
    private void data(String command,Object arg,DataAction action){
        worker.execute(()->{
            try{
                JSONObject result=WidgetSummary.read(this,game,command,arg);
                runOnUiThread(()->{if(!isFinishing() && !isDestroyed())action.show(result);});
            }catch(Exception e){failure();}
        });
    }
    private void closeOnCancel(AlertDialog dialog){
        dialog.setOnCancelListener(d->finish());dialog.show();Rift.skin(dialog);
    }
    private void showMemberActions(String target){
        data("state",null,state->{
            if(target==null || target.isEmpty() || !state.optString("phase").equals("Lobby")){failure();return;}
            JSONArray members=state.optJSONArray("members");
            JSONObject member=null;
            for(int i=0;members!=null && i<members.length();i++){
                JSONObject p=members.optJSONObject(i);
                if(p!=null && !p.optBoolean("self") && !p.optBoolean("leader") && target.equals(p.optString("manage")))member=p;
            }
            if(member==null){failure();return;}
            String name=member.optString("name",Language.t("Aliado"));
            String[] labels={Language.t("Expulsar"),Language.t("Dar liderazgo")};
            closeOnCancel(new AlertDialog.Builder(this).setTitle(name).setItems(labels,(d,i)->{
                boolean kick=i==0;
                String message=String.format(java.util.Locale.ROOT,Language.t(kick?"¿Expulsar a %s de la sala?":"¿Dar el liderazgo a %s?"),name);
                closeOnCancel(new AlertDialog.Builder(this).setTitle(labels[i]).setMessage(message)
                    .setPositiveButton(Language.t("Confirmar"),(dialog,w)->execute(()->WidgetSummary.read(this,game,kick?"kick":"promote",target)))
                    .setNegativeButton(Language.t("Cancelar"),(dialog,w)->finish()).create());
            }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
        });
    }
    private void showLobbyRoster(){
        data(val?"valState":"widgetDraft",null,state->{
            try{
                JSONArray list=WidgetLobby.roster(game,state);
                StringBuilder message=new StringBuilder();
                for(int i=0;i<list.length();i++){
                    JSONObject p=list.getJSONObject(i);
                    if(i>0)message.append("\n\n");
                    String name=p.optString("name");
                    if(name.isEmpty())name=Language.t("Aliado");
                    message.append(name);
                    if(p.optBoolean("self") && !name.equals(Language.t("Tú")))
                        message.append(" · ").append(Language.t("Tú"));
                    if(p.optBoolean("leader"))message.append(" ♛");
                    if(!val)message.append("\n").append(Language.t("Preferencias")).append(" · ").append(WidgetLobby.preferences(p));
                }
                if(list.length()==0)message.append(Language.t("Sin asignar"));
                AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(Language.t("Equipo de la sala"))
                    .setMessage(message.toString()).setPositiveButton(Language.t("Cerrar"),(d,w)->finish());
                if(!val && list.length()>0){
                    LinearLayout roster=new LinearLayout(this);
                    AlertDialog[] shown=new AlertDialog[1];
                    roster.setOrientation(LinearLayout.VERTICAL);
                    roster.setPadding(dp(16),dp(8),dp(16),dp(8));
                    for(int i=0;i<list.length();i++){
                        JSONObject p=list.getJSONObject(i);
                        LinearLayout row=new LinearLayout(this);
                        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                        android.widget.TextView name=Rift.text(this,(p.optBoolean("self")?"★ ":"")+p.optString("name")+
                            (p.optBoolean("leader")?" ♛":""),15,Rift.GOLD);
                        String target=p.optString("manage");
                        if(!target.isEmpty())name.setOnClickListener(v->{
                            if(shown[0]!=null)shown[0].dismiss();
                            showMemberActions(target);
                        });
                        row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                        for(int slot=0;slot<2;slot++){
                            String role=p.optString(slot==0?"first":"second");
                            int index=WidgetRoleIcons.index(role);
                            if(index<0)continue;
                            View icon=LeagueRolePicker.badge(this,index,slot==0,false);
                            icon.setContentDescription(Language.t(slot==0?"Posición principal":"Posición secundaria")+
                                " · "+WidgetLobby.role(role));
                            row.addView(icon,dp(32),dp(32));
                        }
                        roster.addView(row,-1,dp(40));
                    }
                    dialog.setMessage(null).setView(roster);
                    if(state.optString("phase").equals("Lobby") && LeagueRolePreferences.supported(ConnectionWidget.queue(this)))
                        dialog.setNeutralButton(Language.t("Cambiar posiciones"),(d,w)->loadRoles());
                    shown[0]=dialog.create();closeOnCancel(shown[0]);return;
                }
                if(!val && state.optString("phase").equals("Lobby") &&
                    LeagueRolePreferences.supported(ConnectionWidget.queue(this)))
                    dialog.setNeutralButton(Language.t("Cambiar posiciones"),(d,w)->loadRoles());
                closeOnCancel(dialog.create());
            }catch(JSONException e){failure();}
        });
    }
    private void loadRoles(){
        data("state",null,state->{
            if(!state.optString("phase").equals("Lobby") || !LeagueRolePreferences.supported(state.optInt("queue"))){
                failure();return;
            }
            showRoles(state.optString("first"),state.optString("second"),state.optJSONArray("priorityRoles"));
        });
    }
    private void showRoles(String first,String second,JSONArray priority){
        LeagueRolePicker picker=new LeagueRolePicker(this,first,second,0,priority);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Cambiar posiciones")).setView(picker)
            .setPositiveButton(Language.t("Guardar"),(d,w)->{
                String a=picker.first(),b=picker.second();
                execute(()->WidgetSummary.setLeagueRoles(this,a,b));
            })
            .setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create();
        closeOnCancel(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(LeagueRolePreferences.valid(first,second));
        picker.onChange(()->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(picker.valid()));
    }
    private void valorantMenu(){
        java.util.ArrayList<String> labels=new java.util.ArrayList<>(),actions=new java.util.ArrayList<>();
        for(String[] item:new String[][]{{"Colección de aspectos","collection"},{"Historial y rango","statsDialog"},
            {"Perfiles del equipo","profiles"},{"Ajustar aviso permanente","settings"},
            {"Abrir app","open"},{"Desconectar app","disconnect"}}){
            if(item[1].equals("settings") && WidgetDemo.active(game))continue;
            labels.add(Language.t(item[0]));actions.add(item[1]);
        }
        String phase=ConnectionWidget.phase(this,game);
        if(phase.isEmpty() || phase.equals("lobby")){
            labels.add(0,Language.t("Cambiar modo"));actions.add(0,"mode");
            labels.add(1,Language.t("Invitar a la sala"));actions.add(1,"invite");
        }
        if(WidgetDemo.active(game) && ConnectionWidget.phase(this,game).equals("game")){
            labels.add(Language.t("Finalizar partida de prueba"));actions.add("finishDemo");
        }
        closeOnCancel(new AlertDialog.Builder(this).setTitle("VALORANT")
            .setItems(labels.toArray(new String[0]),(d,i)->{
                switch(actions.get(i)){
                    case "collection":loadValorantCollection();break;
                    case "statsDialog":HistoryActivity.open(this,true,WidgetDemo.active(game));finish();break;
                    case "profiles":loadValorantProfiles();break;
                    case "mode":case "invite":load(actions.get(i));break;
                    case "settings":ValorantAlerts.watchNotificationSettings(this);finish();break;
                    case "finishDemo":execute(()->WidgetSummary.read(this,game,"valDemoFinish",null));break;
                    case "disconnect":confirmDisconnect();break;
                    default:
                        android.content.Intent open=getPackageManager().getLaunchIntentForPackage(getPackageName());
                        if(open!=null)startActivity(open);
                        finish();
                }
            }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
    }
    private void loadValorantProfiles(){
        data("valState",null,state->{
            JSONArray members=state.optJSONArray("members");
            java.util.ArrayList<JSONObject> profiles=new java.util.ArrayList<>();
            for(int i=0;members!=null && i<members.length();i++){
                JSONObject p=members.optJSONObject(i);
                if(p!=null && !p.optString("profile").isEmpty() && !p.optString("id").equals(state.optString("self")))profiles.add(p);
            }
            if(profiles.isEmpty()){failure();return;}
            String[] names=new String[profiles.size()];
            for(int i=0;i<names.length;i++)names[i]=profiles.get(i).optString("name",Language.t("Aliado"));
            closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Perfiles del equipo"))
                .setItems(names,(d,i)->{
                    JSONObject p=profiles.get(i);
                    HistoryActivity.openProfile(this,true,WidgetDemo.active(game),p.optString("profile"),names[i]);finish();
                }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
        });
    }
    private void confirmDisconnect(){
        closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Desconectar app"))
            .setMessage(Language.t("La sala se conserva."))
            .setPositiveButton(Language.t("Desconectar"),(d,w)->{
                if(WidgetDemo.active(game)){
                    android.widget.Toast.makeText(this,Language.t("Sal de la demo desde la app."),android.widget.Toast.LENGTH_LONG).show();
                    finish();return;
                }
                MainActivity.connectionPreferences(this).edit().putBoolean("appDisconnected",true).apply();
                QueueAlerts.stopBackground(this);ValorantAlerts.stop(this);QueueAlerts.connection=null;
                ConnectionMonitor.stop();ConnectionService.stop(this);ConnectionWidget.clearPhase(this,game);finish();
            }).setNegativeButton(Language.t("Cancelar"),(d,w)->finish()).create());
    }
    private void showValorantBoard(){
        ValorantWidgetDraft.start(this);
        android.widget.ImageView image=new android.widget.ImageView(this);
        image.setAdjustViewBounds(true);image.setMinimumHeight((int)(100*getResources().getDisplayMetrics().density));
        image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        boardDialog=new AlertDialog.Builder(this).setTitle(Language.t("Elección de agente")).setView(image)
            .setPositiveButton(Language.t("Elegir agente"),(d,w)->loadValorantAgents(""))
            .setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create();
        boardDialog.setOnCancelListener(d->{timer.removeCallbacks(refreshValorantBoard);finish();});
        boardImage=image;boardDialog.show();Rift.skin(boardDialog);timer.post(refreshValorantBoard);
    }
    private final Runnable refreshValorantBoard=new Runnable(){
        public void run(){
            if(boardImage==null || isFinishing() || boardDialog==null || !boardDialog.isShowing())return;
            boardImage.setImageBitmap(ValorantWidgetDraft.board());
            boardImage.setContentDescription(ValorantWidgetDraft.description());timer.postDelayed(this,1000);
        }
    };
    private void loadValorantAgents(String role){
        timer.removeCallbacks(refreshValorantBoard);
        data("valState",null,state->{
            try{
                JSONArray choices=WidgetSummary.valorantChoices(state);
                java.util.List<JSONObject> items=ValorantAgents.filter(choices,role);
                if(items.isEmpty()){failure();return;}
                String match=state.optString("match");
                closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Elegir agente"))
                    .setAdapter(valorantRows(items,true,false),(d,i)->{
                        String agent=items.get(i).optString("id");
                        dataSelection(match,agent,false);
                    }).setNeutralButton(Language.t("Filtrar por rol"),(d,w)->chooseValorantRole())
                    .setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
            }catch(Exception e){failure();}
        });
    }
    private void chooseValorantRole(){
        String[] roles=ValorantAgents.ROLES;
        String[] names={"Todos","Duelista","Iniciador","Controlador","Centinela"};
        for(int i=0;i<names.length;i++)names[i]=Language.t(names[i]);
        closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Filtrar por rol"))
            .setItems(names,(d,i)->loadValorantAgents(roles[i]))
            .setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
    }
    private void dataSelection(String match,String agent,boolean lock){
        pickerShown=false;
        worker.execute(()->{
            try{
                WidgetSummary.selectValorant(this,match,agent,lock);
                runOnUiThread(()->{
                    ConnectionWidget.updateAll(this);
                    if(lock){finish();return;}
                    closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Fijar agente"))
                        .setMessage(Language.t("¿Confirmar agente?"))
                        .setPositiveButton(Language.t("Fijar"),(d,w)->dataSelection(match,agent,true))
                        .setNegativeButton(Language.t("Más tarde"),(d,w)->finish()).create());
                });
            }catch(Exception e){failure();}
        });
    }
    private void loadValorantCollection(){
        data("valCollection",null,r->showValorantItems(r.optJSONArray("weapons"),true,null));
    }
    private void showValorantItems(JSONArray items,boolean weapons,String weapon){
        if(items==null || items.length()==0){failure();return;}
        java.util.ArrayList<JSONObject> rows=new java.util.ArrayList<>();
        for(int i=0;i<items.length();i++)if(items.optJSONObject(i)!=null)rows.add(items.optJSONObject(i));
        if(!weapons)rows.sort((a,b)->{
            int available=Boolean.compare(b.optBoolean("available"),a.optBoolean("available"));
            return available!=0?available:Boolean.compare(b.optBoolean("equipped"),a.optBoolean("equipped"));
        });
        closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t(weapons?"Colección de aspectos":"Aspectos"))
            .setAdapter(valorantRows(rows,false,weapons),(d,i)->{
                JSONObject row=rows.get(i);
                if(weapons)data("valWeaponSkins",row.optString("weapon"),r->showValorantItems(r.optJSONArray("skins"),false,row.optString("weapon")));
                else if(!row.optBoolean("available") || row.optBoolean("equipped"))showValorantItems(items,false,weapon);
                else execute(()->WidgetSummary.read(this,game,"valEquip",weapon,row.optString("chroma")));
            }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
    }
    private android.widget.BaseAdapter valorantRows(java.util.List<JSONObject> rows,boolean agents,boolean weapons){
        return new android.widget.BaseAdapter(){
            public int getCount(){return rows.size();}
            public Object getItem(int i){return rows.get(i);}
            public long getItemId(int i){return i;}
            public android.view.View getView(int i,android.view.View old,android.view.ViewGroup parent){
                JSONObject item=rows.get(i);
                android.widget.LinearLayout row;
                if(old==null){
                    row=new android.widget.LinearLayout(WidgetControlsActivity.this);
                    row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(4),dp(8),dp(4));
                    android.widget.ImageView icon=new android.widget.ImageView(WidgetControlsActivity.this);
                    icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);row.addView(icon,dp(64),dp(54));
                    android.widget.TextView label=new android.widget.TextView(WidgetControlsActivity.this);
                    label.setPadding(dp(8),0,0,0);row.addView(label,new android.widget.LinearLayout.LayoutParams(0,-2,1));
                }else row=(android.widget.LinearLayout)old;
                WidgetValorantImages.load((android.widget.ImageView)row.getChildAt(0),item);
                String label=weapons?item.optString("weaponName")+" · "+item.optString("name"):item.optString("name");
                if(agents && !item.optString("role").isEmpty())label+=" · "+item.optString("role");
                if(!agents && !weapons)label=(item.optBoolean("available")?"":"🔒 ")+label+(item.optBoolean("equipped")?" ✓":"");
                ((android.widget.TextView)row.getChildAt(1)).setText(label);return row;
            }
        };
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private void showDraftBoard(){
        LeagueWidgetDraft.start(this);
        boardImage=new android.widget.ImageView(this);
        boardImage.setAdjustViewBounds(true);
        boardImage.setMinimumHeight((int)(180*getResources().getDisplayMetrics().density));
        boardImage.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        android.widget.LinearLayout content=new android.widget.LinearLayout(this);
        content.setOrientation(android.widget.LinearLayout.VERTICAL);content.addView(boardImage,-1,-2);
        int incoming=LeagueWidgetDraft.incomingSwaps();
        android.widget.TextView swaps=Rift.text(this,Language.t("Intercambios")+(incoming>0?" · "+incoming:""),15,Rift.GOLD);
        swaps.setGravity(android.view.Gravity.CENTER);Rift.buttonStyle(swaps,false);
        content.addView(swaps,-1,dp(42));
        boardDialog=new AlertDialog.Builder(this).setTitle("Champ Select").setView(content)
            .setPositiveButton(Language.t("Elegir campeón"),(d,w)->{openingPicker=true;loadChampions();})
            .setNeutralButton(Language.t("Runas equipadas"),(d,w)->{openingPicker=true;loadRunes();})
            .setNegativeButton(Language.t("Cerrar"),null).create();
        boardDialog.setOnDismissListener(d->{timer.removeCallbacks(refreshBoard);if(!openingPicker)finish();});
        swaps.setOnClickListener(v->{openingPicker=true;boardDialog.dismiss();loadSwaps();});
        boardDialog.show();Rift.skin(boardDialog);timer.post(refreshBoard);
    }
    private void loadSwaps(){
        data("state",null,state->{
            if(!state.optString("phase").equals("ChampSelect")){failure();return;}
            java.util.List<LeagueSwaps.Swap> swaps=LeagueSwaps.options(state);
            if(swaps.isEmpty()){
                Toast.makeText(this,Language.t("No hay intercambios disponibles con este jugador."),Toast.LENGTH_LONG).show();finish();return;
            }
            String[] labels=new String[swaps.size()];
            for(int i=0;i<swaps.size();i++){
                LeagueSwaps.Swap swap=swaps.get(i);
                String type=Language.t(swap.action.equals("position")?"Cambiar de rol":"Cambiar pick order");
                String name=Language.t("Invocador")+" "+(swap.cell+1),role="";
                JSONArray team=state.optJSONArray("team");
                for(int j=0;team!=null && j<team.length();j++){
                    JSONObject p=team.optJSONObject(j);if(p==null || p.optInt("cellId",-1)!=swap.cell)continue;
                    if(!p.optString("name").isEmpty())name=p.optString("name");
                    int index=LeagueWidgetDraft.roleIndex(p.optString("assignedPosition"));
                    if(index>=0)role=LeagueWidgetDraft.roleLabel(index);
                }
                labels[i]=(swap.received()?Language.t("Solicitud de intercambio de "+(swap.action.equals("position")?"rol":"pick order")):type)
                    +" · "+name+(role.isEmpty()?"":" · "+role);
            }
            closeOnCancel(new AlertDialog.Builder(this).setTitle(Language.t("Intercambios"))
                .setItems(labels,(d,i)->{
                    LeagueSwaps.Swap swap=swaps.get(i);
                    if(swap.received())closeOnCancel(new AlertDialog.Builder(this).setTitle(labels[i])
                        .setPositiveButton(Language.t("Aceptar"),(a,b)->sendSwap(swap,"accept"))
                        .setNegativeButton(Language.t("Rechazar"),(a,b)->sendSwap(swap,"decline"))
                        .setNeutralButton(Language.t("Cancelar"),(a,b)->loadSwaps()).create());
                    else closeOnCancel(new AlertDialog.Builder(this).setTitle(labels[i])
                        .setPositiveButton(Language.t("Confirmar"),(a,b)->sendSwap(swap,"request"))
                        .setNegativeButton(Language.t("Cancelar"),(a,b)->loadSwaps()).create());
                }).setNegativeButton(Language.t("Cerrar"),(d,w)->finish()).create());
        });
    }
    private void sendSwap(LeagueSwaps.Swap swap,String response){
        execute(()->LeagueSwaps.send(new LeagueSwaps.ContextReader(){
            public JSONObject state()throws Exception{return WidgetSummary.read(WidgetControlsActivity.this,game,"state",null);}
            public void send(String action,int id,String reply)throws Exception{
                WidgetSummary.read(WidgetControlsActivity.this,game,action,id,reply);
            }
        },swap.action,swap.id,response));
    }
    private JSONObject runeCatalog,runeCurrent;
    private JSONArray runePages;
    private boolean runeCanCreate,runeTransition;
    private void loadRunes(){
        worker.execute(()->{
            try{
                JSONObject state=WidgetSummary.read(this,game,"state",null);
                if(state.optBoolean("classic")){
                    runOnUiThread(()->closeOnCancel(new AlertDialog.Builder(this)
                        .setMessage(Language.t("Runas y maestrías en el cliente Classic"))
                        .setPositiveButton(Language.t("Cerrar"),(d,w)->finish()).create()));return;
                }
                JSONObject pages=WidgetSummary.read(this,game,"pages",null);
                JSONObject catalog=WidgetSummary.read(this,game,"catalog",null);
                JSONObject active=state.optJSONObject("page");
                JSONArray list=pages.optJSONArray("pages");JSONObject selected=null;
                for(int i=0;active!=null && list!=null && i<list.length();i++){
                    JSONObject p=list.optJSONObject(i);
                    if(p!=null && p.optInt("id",-1)==active.optInt("id",-2)){selected=p;break;}
                }
                JSONObject current=selected;
                runOnUiThread(()->{
                    if(isFinishing() || isDestroyed())return;
                    runeCatalog=catalog;runePages=list;runeCurrent=current;runeCanCreate=pages.optBoolean("canCreate");
                    showRunePreview();
                });
            }catch(Exception e){failure();}
        });
    }
    private void showRunePreview(){
        android.widget.LinearLayout root=new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);root.setPadding(dp(12),dp(8),dp(12),dp(8));
        if(runeCurrent!=null){
            android.widget.TextView title=Rift.text(this,runeCurrent.optString("name"),18,Rift.GOLD);
            title.setGravity(android.view.Gravity.CENTER);root.addView(title);
            JSONArray ids=runeCurrent.optJSONArray("selectedPerkIds");
            android.widget.LinearLayout row=null;
            for(int i=0;ids!=null && i<ids.length();i++){
                if(i%3==0){row=new android.widget.LinearLayout(this);root.addView(row);}
                int id=ids.optInt(i);
                android.widget.LinearLayout cell=new android.widget.LinearLayout(this);
                cell.setOrientation(android.widget.LinearLayout.VERTICAL);cell.setGravity(android.view.Gravity.CENTER);
                android.widget.ImageView icon=Rift.image(this,"rune",id);cell.addView(icon,dp(34),dp(34));
                String name=Picker.name(runeCatalog.optJSONArray("perks"),id);
                android.widget.TextView label=Rift.text(this,name,10,Rift.IVORY);label.setGravity(android.view.Gravity.CENTER);
                label.setMaxLines(2);cell.addView(label,-1,-2);cell.setContentDescription(name);
                row.addView(cell,new android.widget.LinearLayout.LayoutParams(0,dp(70),1));
            }
        }else root.addView(Rift.text(this,Language.t("Página equipada sin nombre"),15,Rift.IVORY));
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.addView(root);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(Language.t("Runas equipadas")).setView(scroll)
            .setNeutralButton(Language.t("Cambiar página de runas"),(d,w)->showRunePages())
            .setNegativeButton(Language.t("Cerrar"),(d,w)->finish());
        if(runeCurrent!=null && runeCurrent.optBoolean("editable"))
            builder.setPositiveButton(Language.t("Editar página de runas"),(d,w)->editRunes(runeCurrent));
        else if(runeCanCreate)builder.setPositiveButton(Language.t("Crear página de runas"),(d,w)->createRunes());
        closeOnCancel(builder.create());
    }
    private void showRunePages(){
        if(runePages==null){failure();return;}
        String[] names=new String[runePages.length()];int selected=-1;
        for(int i=0;i<names.length;i++){
            JSONObject p=runePages.optJSONObject(i);names[i]=p==null?"":p.optString("name");
            if(p!=null && runeCurrent!=null && p.optInt("id")==runeCurrent.optInt("id"))selected=i;
        }
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(Language.t("Páginas de runas"))
            .setSingleChoiceItems(names,selected,(d,i)->{
                JSONObject p=runePages.optJSONObject(i);d.dismiss();if(p==null){failure();return;}
                runeCommand("runes",p.optInt("id"),null);
            }).setNegativeButton(Language.t("Cancelar"),(d,w)->showRunePreview());
        if(runeCanCreate)builder.setNeutralButton(Language.t("Crear página de runas"),(d,w)->createRunes());
        closeOnCancel(builder.create());
    }
    private void runeCommand(String command,Object arg,Object build){
        worker.execute(()->{
            try{
                WidgetSummary.read(this,game,command,arg,build);
                runOnUiThread(()->{if(!isFinishing() && !isDestroyed())loadRunes();});
            }catch(Exception e){failure();}
        });
    }
    private void editRunes(JSONObject page){
        runeTransition=false;
        Runes editor=new Runes(this,runeCatalog,page,runePages,runeCanCreate?()->{
            runeTransition=true;createRunes();
        }:null,(selected,build)->{
            runeTransition=true;runeCommand("savePage",selected.optInt("id"),build);
        });
        editor.onClosed(()->{if(!runeTransition)finish();});
    }
    private void createRunes(){
        android.widget.EditText name=new android.widget.EditText(this);name.setSingleLine();
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        name.setHint(Language.t("Nombre de la página"));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Crear página de runas")).setView(name)
            .setNegativeButton(Language.t("Cancelar"),(d,w)->showRunePreview())
            .setPositiveButton(Language.t("Confirmar"),null).create();
        dialog.setOnCancelListener(d->showRunePreview());dialog.show();Rift.skin(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()){name.setError(Language.t("Nombre de la página"));return;}
            try{
                JSONObject seed=runeCurrent==null?new JSONObject():new JSONObject(runeCurrent.toString());
                seed.put("name",title);dialog.dismiss();runeTransition=false;
                Runes editor=new Runes(this,runeCatalog,seed,build->{runeTransition=true;runeCommand("createPage",title,build);});
                editor.onClosed(()->{if(!runeTransition)finish();});
            }catch(JSONException e){failure();}
        });
    }
    private void loadChampions(){
        worker.execute(()->{
            try{
                JSONObject state=WidgetSummary.read(this,game,"state",null);
                String turn=state.optString("turn");int id=state.optInt("actionId",-1);
                if(!state.optString("phase").equals("ChampSelect") ||
                    !java.util.Arrays.asList("ban","pick","intent").contains(turn))throw new IllegalStateException();
                JSONObject catalog=WidgetSummary.read(this,game,"catalog",null);
                JSONArray choices=WidgetSummary.leagueChoices(state,catalog.optJSONArray("champions"));
                if(choices.length()==0)throw new IllegalStateException();
                runOnUiThread(()->{
                    if(isFinishing() || isDestroyed())return;
                    boolean[] selected={false};
                    AlertDialog picker=Picker.showChampions(this,turn.equals("ban")?"Banear":"Elegir campeón",choices,
                        catalog.optJSONObject("favorites"),turn.equals("ban"),champ->{
                            selected[0]=true;
                            Runnable select=()->execute(()->WidgetSummary.selectLeagueChampion(this,turn,id,
                                champ.optInt("id"),state.optBoolean("aram")));
                            if(state.optBoolean("aram"))new AlertDialog.Builder(this)
                                .setMessage(Language.t("Fijar")+" · "+Language.displayName(champ))
                                .setPositiveButton(Language.t("Fijar"),(d,w)->select.run())
                                .setNegativeButton(Language.t("Cancelar"),(d,w)->finish())
                                .setOnCancelListener(d->finish()).show();
                            else select.run();
                        });
                    picker.setOnDismissListener(d->{if(!selected[0])finish();});
                });
            }catch(Exception e){failure();}
        });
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
        if(val)ValorantFriendsPicker.show(this,data,
            callback->ValorantFriendsPicker.refresh(()->WidgetSummary.read(this,game,"valFriends",null),callback),choose);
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
    @Override protected void onDestroy(){timer.removeCallbacks(refreshBoard);worker.shutdownNow();super.onDestroy();}
}
