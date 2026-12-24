package dev.draftlink;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.widget.RemoteViews;
import java.util.Date;
import org.json.JSONObject;
import static dev.draftlink.ConnectionPolicy.State;

public final class ConnectionWidget extends AppWidgetProvider {
    static final String OPEN_GAME="dev.draftlink.OPEN_GAME",TOGGLE="dev.draftlink.WIDGET_TOGGLE",SOUND="dev.draftlink.WIDGET_SOUND";
    static final String LOL="lol",VAL="valorant";
    static int layoutLevel(int width,int height){
        if(width>=220 && height>=250)return 2;
        if(width>=150 && height>=90)return 1;
        return 0;
    }
    static int textSize(int base,int width,int height){
        if(width>=240 && height>=220)return base+2;
        if(width>=190 && height>=175)return base+1;
        return base;
    }
    static void alertControl(RemoteViews view,boolean enabled){
        view.setImageViewResource(R.id.widget_alerts,enabled?R.drawable.notification_on:R.drawable.notification_off);
        view.setContentDescription(R.id.widget_alerts,Language.t("Notificaciones")+" · "+
            Language.t(enabled?"Activados":"Desactivados"));
    }
    private static void sizeSummaryText(RemoteViews view,int width,int height){
        int unit=android.util.TypedValue.COMPLEX_UNIT_SP;
        view.setTextViewTextSize(R.id.widget_game,unit,textSize(14,width,height));
        view.setTextViewTextSize(R.id.widget_status,unit,textSize(10,width,height));
        view.setTextViewTextSize(R.id.widget_primary,unit,textSize(12,width,height));
        for(int item:new int[]{R.id.widget_stats,R.id.widget_change_mode,R.id.widget_invite,R.id.widget_mode})
            view.setTextViewTextSize(item,unit,textSize(11,width,height));
        int memberSize=width>=320?10:9;
        for(int item:WidgetLobby.nameIds())
            view.setTextViewTextSize(item,unit,memberSize);
    }
    static boolean showConnectionActions(State state){return state==State.CONNECTED || state==State.CHECKING;}
    static boolean inGame(String game,String phase){
        return (LOL.equals(game) && "InProgress".equals(phase)) || (VAL.equals(game) && "game".equals(phase));
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget-actions",0);}
    static String game(Context c){return prefs(c).getString("game",LOL);}
    static void selectGame(Context c,String game){
        if(!game.equals(LOL) && !game.equals(VAL))return;
        prefs(c).edit().putString("game",game).apply();LeagueWidgetDraft.start(c);updateAll(c);
    }
    static int queue(Context c){return prefs(c).getInt("lolQueue",420);}
    static String phase(Context c,String game){return prefs(c).getString(game+"Phase","");}
    static void publishInvitations(Context c,org.json.JSONArray invites){
        String id="",name="";
        for(int i=0;invites!=null && i<invites.length();i++){
            org.json.JSONObject invite=invites.optJSONObject(i);
            if(invite!=null && invite.optBoolean("allowed",true) && !invite.optString("id").isEmpty()){
                id=invite.optString("id");name=invite.optString("name");break;
            }
        }
        android.content.SharedPreferences p=prefs(c);
        if(id.equals(p.getString("pendingInviteId","")) && name.equals(p.getString("pendingInviteName","")))return;
        p.edit().putString("pendingInviteId",id).putString("pendingInviteName",name).apply();
        updateAll(c);
    }
    static String pendingInvite(Context c){return prefs(c).getString("pendingInviteId","");}
    private static boolean searching(String phase){return "Matchmaking".equals(phase) || "queue".equals(phase);}
    static synchronized boolean observeQueue(Context c,String game,JSONObject state){
        if(!searching(state.optString("phase")))return false;
        long now=android.os.SystemClock.elapsedRealtime();
        long elapsed=state.optLong("queueElapsedMs",-1);
        SharedPreferences p=prefs(c);
        String key=game+"QueueBase";
        long old=p.getLong(key,0);
        long base=elapsed>=0?Math.max(1,now-elapsed):(old>0 && old<=now?old:now);
        if(old>0 && old<=now && Math.abs(old-base)<2000)return false;
        p.edit().putLong(key,base).apply();
        return true;
    }
    static void markDemo(Context c,String game){prefs(c).edit().putString("demoGame",game).apply();selectGame(c,game);}
    static void clearPhase(Context c,String game){prefs(c).edit().remove(game+"Phase").remove(game+"QueueBase").remove("demoGame").apply();updateAll(c);}
    static void resetDemo(Context c){
        String game=prefs(c).getString("demoGame","");
        if(!game.isEmpty())clearPhase(c,game);
    }
    static void publish(Context c,String game,String phase,int queue){
        SharedPreferences p=prefs(c);
        if(phase.isEmpty() || (phase.equals(p.getString(game+"Phase","")) && (queue==0 || queue==p.getInt("lolQueue",420))))return;
        SharedPreferences.Editor edit=p.edit().putString(game+"Phase",phase);
        if(!searching(phase))edit.remove(game+"QueueBase");
        if(game.equals(LOL) && (phase.equals("Lobby") || phase.equals("Matchmaking")))
            edit.remove("pendingInviteId").remove("pendingInviteName");
        else if(p.getLong(game+"QueueBase",0)<=0)
            edit.putLong(game+"QueueBase",android.os.SystemClock.elapsedRealtime());
        if(!phase.equals("ChampSelect") && !phase.equals("select"))WidgetSummary.clearChoice(c,game);
        if(game.equals(LOL) && queue!=0)edit.putInt("lolQueue",queue);
        edit.apply();updateAll(c);
    }
    static String primary(String game,String phase){
        if(game.equals(LOL) && (phase.isEmpty() || phase.equals("None")))return "open";
        if(game.equals(LOL) && phase.equals("EndOfGame"))return "playAgain";
        if(phase.equals("Matchmaking") || phase.equals("queue"))return "cancel";
        if(game.equals(LOL) && phase.equals("ReadyCheck"))return "accept";
        if(phase.isEmpty() || phase.equals("None") || phase.equals("Lobby") || phase.equals("lobby"))return "search";
        return "open";
    }
    static String actionLabel(String action){
        switch(action){case "search":return Language.t("Buscar partida");case "cancel":return Language.t("Cancelar búsqueda");
            case "playAgain":return Language.t("Volver a la sala");
            case "accept":return Language.t("Aceptar");case "decline":return Language.t("Rechazar");
            case "invitationAccept":return Language.t("Aceptar invitación");
            case "reconnect":return Language.t("Reconectar");default:return Language.t("Abrir");}
    }
    private static void soundControl(Context c,RemoteViews view,String game){
        alertControl(view,WidgetSummary.alerts(c,game));
        view.setOnClickPendingIntent(R.id.widget_alerts,action(c,game,"alerts"));
        boolean enabled=MatchSound.enabled(c);
        view.setImageViewResource(R.id.widget_sound,enabled?R.drawable.widget_sound_on:R.drawable.widget_sound_off);
        view.setContentDescription(R.id.widget_sound,Language.t(enabled?"Silenciar sonido":"Activar sonido"));
        Intent toggle=new Intent(c,WidgetActionReceiver.class).setAction(SOUND);
        view.setOnClickPendingIntent(R.id.widget_sound,PendingIntent.getBroadcast(c,0,toggle,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
    }
    private static void openAppOnBackground(Context c,RemoteViews view,int id){
        Intent open=Intent.makeMainActivity(new ComponentName(c,MainActivity.class))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        view.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,id,open,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
    }
    private static void openDraftBackground(RemoteViews view,PendingIntent open){
        view.setOnClickPendingIntent(R.id.widget_root,open);
    }
    private static void openAppControl(Context c,RemoteViews view,String game){
        view.setContentDescription(R.id.widget_open_app,Language.t("Abrir app"));
        view.setOnClickPendingIntent(R.id.widget_open_app,action(c,game,"open"));
    }
    static PendingIntent memberAction(Context c,String game,String target){
        Intent intent=new Intent(c,WidgetControlsActivity.class)
            .setData(new Uri.Builder().scheme("remotequeue-widget").authority(game).appendPath("member").appendPath(target).build())
            .putExtra("game",game).putExtra("control","member").putExtra("target",target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        return PendingIntent.getActivity(c,0,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent action(Context c,String game,String action){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        if(action.equals("roles") || action.equals("roster") || action.equals("mode") || action.equals("invite") || action.equals("statsDialog") || action.equals("draftChoose") || action.equals("draftBoard") || action.equals("skins") ||
            action.equals("more") || action.equals("runes") || action.equals("swaps") || action.equals("valChoose") || action.equals("valBoard")){
            Intent controls=new Intent(c,WidgetControlsActivity.class).setData(Uri.parse("remotequeue-widget://"+game+"/"+action))
                .putExtra("game",game).putExtra("control",action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            return PendingIntent.getActivity(c,0,controls,flags);
        }
        if(action.equals("open")){
            Intent open=(game.equals(VAL) && WidgetDemo.active(game)
                ?new Intent(c,ValorantActivity.class).putExtra("demo",true)
                :new Intent(c,MainActivity.class).setAction(OPEN_GAME).putExtra("game",game))
                .setData(Uri.parse("remotequeue-widget://"+game+"/open"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            return PendingIntent.getActivity(c,0,open,flags);
        }
        Intent intent=new Intent(c,WidgetActionReceiver.class).setData(Uri.parse("remotequeue-widget://"+game+"/"+action))
            .putExtra("game",game).putExtra("action",action);
        return PendingIntent.getBroadcast(c,0,intent,flags);
    }
    static String label(State state){
        switch(state){
            case CONNECTED:return Language.t("Conectado");
            case CHECKING:return Language.t("Comprobando…");
            case NO_NETWORK:return Language.t("Sin red");
            case UNREACHABLE:return Language.t("PC sin respuesta");
            case REVOKED:return Language.t("Vinculación caducada");
            case DEMO:return Language.t("Demo local");
            case IDLE:return Language.t("Sin conexión activa");
            default:return Language.t("Sin vincular");
        }
    }
    static String time(Context context,long stamp){
        return stamp<=0?Language.t("Sin verificar"):DateFormat.getTimeFormat(context).format(new Date(stamp));
    }
    static void updateAll(Context context){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        WidgetRank.start(context);
        ValorantWidgetDraft.start(context);
        for(int id:manager.getAppWidgetIds(new ComponentName(context,ConnectionWidget.class)))update(context,manager,id);
    }
    private static void update(Context context,AppWidgetManager manager,int id){
        Language.init(context);
        Bundle options=manager.getAppWidgetOptions(id);
        int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,110);
        int height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,48);
        if(context.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT)
            height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
        else width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width);
        int level=layoutLevel(width,height);
        boolean summary=level>=1;
        boolean expanded=summary;
        State state=ConnectionMonitor.state();
        String game=game(context),phase=phase(context,game),primary=primary(game,phase);
        boolean disconnected=!WidgetDemo.active(game) && !showConnectionActions(state);
        if(summary && game.equals(LOL) && phase.equals("ChampSelect") && !disconnected){
            renderLeagueDraft(context,manager,id,level);return;
        }
        if(summary && game.equals(VAL) && phase.equals("select") && !disconnected){
            renderValorantDraft(context,manager,id);return;
        }
        RemoteViews view=new RemoteViews(context.getPackageName(),summary?R.layout.connection_widget_summary:R.layout.connection_widget_compact);
        openAppControl(context,view,game);
        long queueBase=prefs(context).getLong(game+"QueueBase",0);
        boolean queueClock=!disconnected && searching(phase) && queueBase>0 &&
            queueBase<=android.os.SystemClock.elapsedRealtime();
        view.setViewVisibility(R.id.widget_queue_clock,queueClock?View.VISIBLE:View.GONE);
        if(queueClock)view.setChronometer(R.id.widget_queue_clock,queueBase,null,true);
        soundControl(context,view,game);
        view.setViewVisibility(R.id.widget_more,game.equals(VAL)?View.VISIBLE:View.GONE);
        if(game.equals(VAL))view.setOnClickPendingIntent(R.id.widget_more,action(context,game,"more"));
        WidgetRank.render(context,view,game);
        view.setTextViewText(R.id.widget_status,state==State.CONNECTED?"● "+Language.t("Conectado"):label(state));
        if(state!=State.CONNECTED)view.setTextColor(R.id.widget_status,0xffb6c7d1);
        if(WidgetDemo.active(game(context)))view.setTextViewText(R.id.widget_status,Language.t("Demo local"));
        PairStore saved=new PairStore(context);
        if(disconnected)primary=saved.load()!=null && !saved.revoked()?"reconnect":"open";
        if(game.equals(LOL) && (phase.isEmpty() || phase.equals("None")) && !disconnected)
            primary=pendingInvite(context).isEmpty()?"open":"invitationAccept";
        if(summary){
            sizeSummaryText(view,width,height);
            boolean rosterVisible=!disconnected && (phase.equals("Lobby") || phase.equals("Matchmaking") || phase.equals("lobby") || phase.equals("queue"));
            boolean editRoles=game.equals(LOL) && phase.equals("Lobby") && LeagueRolePreferences.supported(queue(context));
            WidgetLobby.render(context,view,game,rosterVisible && height>=145,editRoles?action(context,game,"roles"):null);
            if(rosterVisible){
                view.setOnClickPendingIntent(R.id.widget_members,action(context,game,"roster"));
                view.setOnClickPendingIntent(R.id.widget_status,action(context,game,"roster"));
                if(height<145){
                    String role=WidgetLobby.localRole(game);
                    if(!role.isEmpty()){
                        view.setTextViewText(R.id.widget_status,"★ "+Language.t("Tú"));
                        WidgetLobby.localIcons(context,view,game);
                    }
                }
            }
            WidgetSummary.render(context,view,game,phase);
            if(rosterVisible && height>=145 && height<185){
                view.setViewVisibility(R.id.widget_rank_strip,View.GONE);
                String rank=WidgetRank.label(context,game);
                view.setViewVisibility(R.id.widget_mode,rank.isEmpty()?View.GONE:View.VISIBLE);
                if(!rank.isEmpty())view.setTextViewText(R.id.widget_mode,rank);
            }
            if(height<115)view.setViewVisibility(R.id.widget_rank_strip,View.GONE);
            if(height<210){
                view.setViewVisibility(R.id.widget_match_one,View.GONE);
                view.setViewVisibility(R.id.widget_match_two,View.GONE);
            }
            if(height<115){
                String rank=rosterVisible?WidgetRank.label(context,game):"";
                view.setViewVisibility(R.id.widget_mode,rank.isEmpty()?View.GONE:View.VISIBLE);
                if(!rank.isEmpty())view.setTextViewText(R.id.widget_mode,rank);
            }
            view.setTextViewText(R.id.widget_change_mode,Language.t("Modo")+" ▾");
            view.setTextViewText(R.id.widget_invite,"＋ "+Language.t("Invitar"));
            boolean lobby=phase.equals("Lobby") || phase.equals("lobby");
            view.setViewVisibility(R.id.widget_lobby_actions,!disconnected && lobby?View.VISIBLE:View.GONE);
            if(disconnected)view.setTextViewText(R.id.widget_mode,Language.t("Sin conexión activa"));
            view.setOnClickPendingIntent(R.id.widget_change_mode,lobby && !disconnected?action(context,game,"mode"):null);
            view.setOnClickPendingIntent(R.id.widget_invite,lobby && !disconnected?action(context,game,"invite"):null);
            view.setOnClickPendingIntent(R.id.widget_alerts,action(context,game,"alerts"));
            view.setTextViewText(R.id.widget_stats,Language.t("Historial"));
            Intent history=HistoryActivity.intent(context,game.equals(VAL),WidgetDemo.active(game))
                .setData(Uri.parse("remotequeue-widget://"+game+"/history"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            view.setOnClickPendingIntent(R.id.widget_stats,PendingIntent.getActivity(context,id,history,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
            if(height<250){
                for(int item:new int[]{R.id.widget_rank_icon,R.id.widget_rank,R.id.widget_match_one,R.id.widget_match_two})
                    view.setViewVisibility(item,View.GONE);
            }
            if(!disconnected && (phase.equals("Matchmaking") || phase.equals("queue")))view.setTextViewText(R.id.widget_status,Language.t("Buscando partida"));
            else if(!disconnected && phase.equals("ReadyCheck"))view.setTextViewText(R.id.widget_status,Language.t("¡Partida encontrada!"));
        }
        if(!summary && !disconnected && (phase.equals("Lobby") || phase.equals("Matchmaking") || phase.equals("lobby") || phase.equals("queue"))){
            String role=WidgetLobby.localRole(game);
            if(!role.isEmpty()){
                view.setTextViewText(R.id.widget_status,"★ "+Language.t("Tú"));
                WidgetLobby.localIcons(context,view,game);
            }
            view.setOnClickPendingIntent(R.id.widget_status,action(context,game,"roster"));
        }
        if(!summary && queueClock)view.setTextViewText(R.id.widget_status,Language.t("En cola"));
        if(!summary && !disconnected && (phase.equals("Lobby") || phase.equals("Matchmaking") || phase.equals("lobby") || phase.equals("queue"))){
            if(WidgetRank.label(context,game).isEmpty())view.setViewVisibility(R.id.widget_rank_strip,View.GONE);
        }
        if(!disconnected && inGame(game,phase)){
            view.setTextViewText(R.id.widget_status,Language.t("En partida"));
            view.setTextColor(R.id.widget_status,0xff78d7bc);
        }
        view.setTextViewText(R.id.widget_game,(game.equals(LOL)?(width>=200 && expanded?"League of Legends":"LoL"):"VALORANT")+
            (WidgetDemo.active(game)?"":"  ⇄"));
        Intent toggle=new Intent(context,ConnectionWidget.class).setAction(TOGGLE);
        view.setOnClickPendingIntent(R.id.widget_game,PendingIntent.getBroadcast(context,id,toggle,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        boolean ready=!disconnected && game.equals(LOL) && phase.equals("ReadyCheck");
        boolean draft=summary && !disconnected && phase.equals("ChampSelect");
        if(draft){
            view.setTextViewText(R.id.widget_status,WidgetSummary.choice(context,game));
            view.setTextViewText(R.id.widget_primary,Language.t(game.equals(LOL)?"Elegir campeón":"Siguiente agente"));
            view.setOnClickPendingIntent(R.id.widget_primary,action(context,game,game.equals(LOL)?"draftChoose":"choose"));
            view.setTextViewText(R.id.widget_decline,Language.t("Confirmar"));
            view.setOnClickPendingIntent(R.id.widget_decline,action(context,game,"confirm"));
        }
        else{
        view.setTextViewText(R.id.widget_primary,expanded?(primary.equals("search")?(width<210?"":"▶ ")+Language.t("Buscar"):
            primary.equals("cancel")?Language.t("Cancelar"):actionLabel(primary)):
            primary.equals("search")?"▶":primary.equals("cancel")?"■":primary.equals("accept")?"✓":primary.equals("reconnect") || primary.equals("playAgain")?"↻":"↗");
        view.setContentDescription(R.id.widget_primary,actionLabel(primary));
        view.setOnClickPendingIntent(R.id.widget_primary,action(context,game,primary));
        view.setTextViewText(R.id.widget_decline,expanded?actionLabel("decline"):"×");
        view.setContentDescription(R.id.widget_decline,actionLabel("decline"));
        view.setViewVisibility(R.id.widget_decline,ready?View.VISIBLE:View.GONE);
        view.setOnClickPendingIntent(R.id.widget_decline,action(context,game,"decline"));
        }
        if(draft)view.setViewVisibility(R.id.widget_decline,View.VISIBLE);
        if(!summary && game.equals(LOL) && phase.equals("ChampSelect") && !disconnected){
            int role=LeagueWidgetDraft.localRole();
            view.setTextViewText(R.id.widget_status,role<0?Language.t("Champ Select"):Language.t("Tú"));
            if(role>=0)WidgetRoleIcons.render(context,view,R.id.widget_local_first,LeagueRolePreferences.ROLES[role],true);
            view.setOnClickPendingIntent(R.id.widget_status,action(context,game,"draftBoard"));
            view.setTextViewText(R.id.widget_primary,"▾");
            view.setContentDescription(R.id.widget_primary,Language.t("Elegir campeón"));
            view.setOnClickPendingIntent(R.id.widget_primary,action(context,game,"draftChoose"));
            view.setViewVisibility(R.id.widget_decline,View.GONE);
        }
        if(!summary && game.equals(VAL) && phase.equals("select") && !disconnected){
            view.setTextViewText(R.id.widget_status,Language.t("Elección de agente"));
            view.setTextViewText(R.id.widget_primary,"▾");
            view.setContentDescription(R.id.widget_primary,Language.t("Elegir agente"));
            view.setOnClickPendingIntent(R.id.widget_primary,action(context,game,"valChoose"));
        }
        openAppOnBackground(context,view,id);
        manager.updateAppWidget(id,view);
    }
    private static void renderLeagueDraft(Context c,AppWidgetManager manager,int id,int level){
        RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.connection_widget_draft);
        openAppControl(c,view,LOL);
        soundControl(c,view,LOL);
        WidgetRank.render(c,view,LOL);
        view.setTextViewText(R.id.widget_game,"League of Legends  ⇄");
        view.setViewVisibility(R.id.widget_draft_tools,View.VISIBLE);
        view.setTextViewText(R.id.widget_runes,"✎  "+Language.t("Runas equipadas"));
        view.setOnClickPendingIntent(R.id.widget_runes,action(c,LOL,"runes"));
        int incoming=LeagueWidgetDraft.incomingSwaps();
        view.setTextViewText(R.id.widget_swaps,"⇄  "+Language.t("Intercambios")+(incoming>0?" · "+incoming:""));
        view.setOnClickPendingIntent(R.id.widget_swaps,action(c,LOL,"swaps"));
        boolean skins=level>=2 && LeagueWidgetDraft.locked()>0;
        view.setViewVisibility(R.id.widget_skins,skins?View.VISIBLE:View.GONE);
        if(skins){
            view.setTextViewText(R.id.widget_runes,"✎");
            view.setContentDescription(R.id.widget_runes,Language.t("Runas equipadas"));
            view.setTextViewText(R.id.widget_swaps,"⇄"+(incoming>0?" · "+incoming:""));
            view.setContentDescription(R.id.widget_swaps,Language.t("Intercambios"));
            view.setTextViewText(R.id.widget_skins,Language.t("Aspectos"));
            view.setOnClickPendingIntent(R.id.widget_skins,action(c,LOL,"skins"));
        }
        String turn=LeagueWidgetDraft.turn();
        String label=turn.equals("ban")?"Fase de vetos":turn.equals("pick")?"Tu elección":
            turn.equals("intent")?"Fase de preselección":"Esperando turno";
        int role=LeagueWidgetDraft.localRole();
        view.setTextViewText(R.id.widget_status,Language.t(label)+(role<0?"":" · ★ "+Language.t("Tú")));
        if(role>=0)WidgetRoleIcons.render(c,view,R.id.widget_local_first,LeagueRolePreferences.ROLES[role],true);
        android.graphics.Bitmap board=LeagueWidgetDraft.board();
        if(board!=null)view.setImageViewBitmap(R.id.widget_draft_board,board);
        view.setContentDescription(R.id.widget_draft_board,LeagueWidgetDraft.description());
        PendingIntent openDraft=action(c,LOL,"open");
        view.setOnClickPendingIntent(R.id.widget_draft_board,openDraft);
        view.setOnClickPendingIntent(R.id.widget_status,openDraft);
        boolean choose=turn.equals("ban") || turn.equals("pick") || turn.equals("intent");
        view.setTextViewText(R.id.widget_primary,Language.t(turn.equals("ban")?"Banear":"Elegir campeón"));
        PendingIntent chooseChampion=action(c,LOL,"draftChoose");
        view.setOnClickPendingIntent(R.id.widget_primary,choose?chooseChampion:null);
        view.setViewVisibility(R.id.widget_primary,choose?View.VISIBLE:View.GONE);
        boolean lock=(turn.equals("ban") || turn.equals("pick")) && LeagueWidgetDraft.hover()>0;
        view.setTextViewText(R.id.widget_decline,Language.t(turn.equals("ban")?"Banear":"Fijar")+
            (lock?" · "+LeagueWidgetDraft.selectedName():""));
        view.setViewVisibility(R.id.widget_decline,lock?View.VISIBLE:View.GONE);
        view.setOnClickPendingIntent(R.id.widget_decline,lock?(turn.equals("ban")?chooseChampion:
            action(c,LOL,"draftLock_"+turn+"_"+LeagueWidgetDraft.actionId()+"_"+LeagueWidgetDraft.hover())):null);
        view.setOnClickPendingIntent(R.id.widget_game,openDraft);
        openDraftBackground(view,openDraft);
        manager.updateAppWidget(id,view);
    }
    private static void renderValorantDraft(Context c,AppWidgetManager manager,int id){
        RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.connection_widget_draft);
        openAppControl(c,view,VAL);
        PendingIntent openDraft=action(c,VAL,"open");
        soundControl(c,view,VAL);WidgetRank.render(c,view,VAL);
        view.setViewVisibility(R.id.widget_more,View.VISIBLE);
        view.setOnClickPendingIntent(R.id.widget_more,action(c,VAL,"more"));
        view.setTextViewText(R.id.widget_game,"VALORANT  ⇄");
        view.setTextViewText(R.id.widget_status,Language.t("Elección de agente"));
        JSONObject draftState=ValorantWidgetDraft.state();
        if(draftState!=null && draftState.optJSONObject("map")!=null){
            String map=draftState.optJSONObject("map").optString("name");
            if(!map.isEmpty())view.setTextViewText(R.id.widget_status,map);
        }
        long deadline=ValorantWidgetDraft.deadline();
        if(deadline>0 && android.os.Build.VERSION.SDK_INT>=24){
            view.setViewVisibility(R.id.widget_val_clock,View.VISIBLE);
            view.setChronometerCountDown(R.id.widget_val_clock,true);
            view.setChronometer(R.id.widget_val_clock,deadline,null,true);
        }
        android.graphics.Bitmap board=ValorantWidgetDraft.board();
        if(board!=null)view.setImageViewBitmap(R.id.widget_draft_board,board);
        view.setContentDescription(R.id.widget_draft_board,ValorantWidgetDraft.description());
        view.setOnClickPendingIntent(R.id.widget_draft_board,openDraft);
        view.setOnClickPendingIntent(R.id.widget_status,openDraft);
        JSONObject self=WidgetSummary.valorantSelf(ValorantWidgetDraft.state());
        boolean locked=self!=null && self.optString("state").equalsIgnoreCase("locked");
        String agent=self==null?"":self.optString("agent");
        JSONObject state=ValorantWidgetDraft.state();
        String match=state==null?"":state.optString("match");
        boolean confirm=!locked && !agent.isEmpty();
        view.setTextViewText(R.id.widget_primary,Language.t("Elegir agente"));
        view.setViewVisibility(R.id.widget_primary,locked?View.GONE:View.VISIBLE);
        view.setOnClickPendingIntent(R.id.widget_primary,action(c,VAL,"valChoose"));
        view.setTextViewText(R.id.widget_decline,Language.t("Fijar agente"));
        view.setViewVisibility(R.id.widget_decline,confirm?View.VISIBLE:View.GONE);
        view.setOnClickPendingIntent(R.id.widget_decline,confirm?action(c,VAL,"valLock_"+match+"_"+agent):null);
        view.setOnClickPendingIntent(R.id.widget_game,openDraft);
        openDraftBackground(view,openDraft);
        manager.updateAppWidget(id,view);
    }
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        WidgetRank.start(context);
        ValorantWidgetDraft.start(context);
        LeagueWidgetDraft.start(context);
        for(int id:ids)update(context,manager,id);
    }
    @Override public void onDisabled(Context context){LeagueWidgetDraft.stop();ValorantWidgetDraft.stop();WidgetRank.stop();}
    @Override public void onReceive(Context context,Intent intent){
        if(TOGGLE.equals(intent.getAction())){
            if(!WidgetDemo.active(game(context)))selectGame(context,game(context).equals(LOL)?VAL:LOL);
            return;
        }
        super.onReceive(context,intent);
    }
    @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,Bundle options){
        WidgetRank.start(context);
        ValorantWidgetDraft.start(context);
        update(context,manager,id);
    }
}
