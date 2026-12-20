package dev.draftlink;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;

/** Shares the currently open offline demo with the home-screen widget. */
final class WidgetDemo {
    private static volatile Demo league;
    private static volatile ValorantDemo valorant;
    private static volatile boolean leagueAlerts;
    private static volatile boolean valorantAlerts=true;
    private static LeagueAlertPhase.Kind lastNotice=LeagueAlertPhase.Kind.NONE;
    private static boolean valorantNotified;
    private static boolean valorantSoundSelect;
    static void leagueAlerts(boolean enabled){leagueAlerts=enabled;lastNotice=LeagueAlertPhase.Kind.NONE;}
    static boolean leagueAlerts(){return leagueAlerts;}
    static JSONObject send(String game,String action,Object a,Object b)throws Exception{
        if(!active(game))throw new IllegalStateException();
        return game.equals(ConnectionWidget.LOL)?league.send(action,a,b):valorant.send(action,a,b);
    }
    static boolean valorantAlerts(){return valorantAlerts;}
    static void valorantAlerts(boolean enabled){valorantAlerts=enabled;valorantNotified=false;}
    private static final Handler timer=new Handler(Looper.getMainLooper());
    private static final Runnable refresh=new Runnable(){
        @Override public void run(){
            Context c=context;
            if(c==null)return;
            try{
                JSONObject state=league!=null?league.send("state",null,null):
                    valorant!=null?valorant.send("valState",null,null):null;
                if(state!=null){
                    String phase=state.optString("phase");
                    if(valorant!=null){
                        boolean select=phase.equals("select");
                        if(select && !valorantSoundSelect)MatchSound.play(c);
                        valorantSoundSelect=select;
                    }
                    boolean watching=league!=null?leagueAlerts && (phase.equals("Matchmaking") || phase.equals("ChampSelect")):valorantAlerts && phase.equals("queue");
                    if(league!=null && (RemoteQueueApp.visible() || leagueAlerts))DraftTurnAlerts.update(c,state,true);
                    if(watching)DemoAlertsService.start(c);else DemoAlertsService.stop(c);
                    ConnectionWidget.publish(c,league!=null?ConnectionWidget.LOL:ConnectionWidget.VAL,state.optString("phase"),0);
                    if(!RemoteQueueApp.visible()){
                        if(league!=null && leagueAlerts){
                            LeagueAlertPhase.Kind kind=LeagueAlertPhase.forPhase(state.optString("phase"),true);
                            if(kind!=lastNotice){QueueAlerts.demoNotice(c,kind);lastNotice=kind;}
                        }else if(valorant!=null && valorantAlerts){
                            boolean select="select".equals(state.optString("phase"));
                            if(select && !valorantNotified)ValorantAlerts.demoFound(c);
                            valorantNotified=select;
                        }
                    }else{lastNotice=LeagueAlertPhase.Kind.NONE;valorantNotified=false;}
                }
            }catch(Exception ignored){}
            if(league!=null || valorant!=null)timer.postDelayed(this,1000);
        }
    };
    private static Context context;
    static void initialize(Context c){ConnectionWidget.resetDemo(c);}
    static void attach(Context c,Demo demo){
        context=c.getApplicationContext();league=demo;valorant=null;
        ConnectionWidget.markDemo(c,ConnectionWidget.LOL);LeagueWidgetDraft.start(c);restart();
    }
    static void attach(Context c,ValorantDemo demo){
        context=c.getApplicationContext();valorant=demo;league=null;
        ConnectionWidget.markDemo(c,ConnectionWidget.VAL);restart();
    }
    private static void restart(){timer.removeCallbacks(refresh);timer.post(refresh);}
    static void detach(Object demo){
        if(demo==null || (demo!=league && demo!=valorant))return;
        String game=demo==league?ConnectionWidget.LOL:ConnectionWidget.VAL;
        if(demo==league && context!=null)DraftTurnAlerts.clear(context,true);
        league=null;valorant=null;timer.removeCallbacks(refresh);
        if(context!=null)DemoAlertsService.stop(context);
        leagueAlerts=false;valorantAlerts=true;lastNotice=LeagueAlertPhase.Kind.NONE;valorantNotified=false;valorantSoundSelect=false;
        if(context!=null){ConnectionWidget.clearPhase(context,game);context=null;}
        if(game.equals(ConnectionWidget.LOL) && QueueAlerts.connection==null)LeagueWidgetDraft.stop();
    }
    static boolean active(String game){return game.equals(ConnectionWidget.LOL)?league!=null:valorant!=null;}
    static void perform(String game,String action)throws Exception{
        if(!active(game))throw new IllegalStateException();
        if(league!=null && action.equals("search"))leagueAlerts(true);
        JSONObject result=league!=null?league.send(action,null,"widget"):
            valorant.send(action.equals("search")?"valQueue":"valCancel",null,null);
        if(result.has("error"))throw new IllegalStateException();
        restart();
    }
}
