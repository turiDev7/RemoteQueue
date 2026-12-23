package dev.draftlink;

import android.content.*;
import android.graphics.BitmapFactory;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;

/** Small, local widget controls and cached summaries for both games. */
final class WidgetSummary {
    static final int[] QUEUES={480,400,420,440,4310,2400,450,1700,1750};
    private static final String[] NAMES={"Swiftplay","Draft Pick","Solo/Dúo","Flexible","Classic 5v5","ARAM: Mayhem","ARAM","Arena clásica","Arena 3x6"};
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget-summary",0);}
    static void clearChoice(Context c,String game){prefs(c).edit().remove(game+"Choice").apply();}
    static String choice(Context c,String game){return prefs(c).getString(game+"Choice",Language.t(game.equals(ConnectionWidget.LOL)?"Selección de campeón":"Elección de agente"));}
    static boolean rememberMode(Context c,String mode){
        if(mode==null || mode.isEmpty() || mode.equals(valorantMode(c)))return false;
        prefs(c).edit().putString("valorantMode",mode).apply();return true;
    }
    static String valorantMode(Context c){return prefs(c).getString("valorantMode","");}
    static String leagueMode(int id){
        for(int i=0;i<QUEUES.length;i++)if(QUEUES[i]==id)return Language.t(NAMES[i]);
        return Language.t("Sin elegir");
    }
    static String modeButtonLabel(String game,int leagueQueue,String valorantQueue,boolean compact){
        if(game.equals(ConnectionWidget.LOL)){
            if(!compact)return leagueMode(leagueQueue);
            switch(leagueQueue){
                case 480:return "Swiftplay";case 400:return "Draft";case 420:return Language.t("Solo/Dúo");
                case 440:return Language.t("Flex");case 4310:return "Classic";case 2400:return "Mayhem";
                case 450:return "ARAM";case 1700:return "Arena";case 1750:return "Arena 3x6";
                default:return Language.t("Sin elegir");
            }
        }
        String queue=valorantQueue==null || valorantQueue.isEmpty()?"unrated":valorantQueue;
        String fullName=ValorantActivity.modeName(queue);
        if(!compact && fullName.length()<=14)return fullName;
        switch(queue.toLowerCase(java.util.Locale.ROOT)){
            case "unrated":return Language.t("Sin clasificación").equals("Unrated")?"Unrated":"Sin clasif.";
            case "competitive":return "Comp.";case "swiftplay":return "Swiftplay";case "spikerush":return "Spike Rush";
            case "deathmatch":return "DM";case "ggteam":return "Escalada";case "hurm":return "TDM";
            case "premier":return "Premier";case "skirmish2v2":return "2v2";case "training":return "Práctica";
            case "custom":return "Custom";case "abilitydraftarena":return "Gauntlet";case "dodgeball":return "Knockout";
            case "fortcollins":return "Retake";case "valaram":return "One Site";
            default:return ValorantActivity.modeName(queue);
        }
    }
    static boolean alerts(Context c,String game){
        if(WidgetDemo.active(game))return game.equals(ConnectionWidget.LOL)?WidgetDemo.leagueAlerts():WidgetDemo.valorantAlerts();
        return game.equals(ConnectionWidget.LOL)?QueueAlerts.backgroundEnabled(c):ValorantAlerts.enabled(c);
    }
    static void toggleAlerts(Context c,String game){
        if(!alerts(c,game) && !c.getSystemService(android.app.NotificationManager.class).areNotificationsEnabled())
            throw new IllegalStateException();
        if(WidgetDemo.active(game)){
            if(game.equals(ConnectionWidget.LOL))WidgetDemo.leagueAlerts(!WidgetDemo.leagueAlerts());
            else WidgetDemo.valorantAlerts(!WidgetDemo.valorantAlerts());
        }else if(game.equals(ConnectionWidget.LOL)){
            boolean enabled=!QueueAlerts.backgroundEnabled(c);QueueAlerts.setBackgroundEnabled(c,enabled);
            if(enabled)QueueAlerts.startBackground(c);else QueueAlerts.stopBackground(c);
        }else{
            boolean enabled=!ValorantAlerts.enabled(c);ValorantAlerts.setEnabled(c,enabled);
            if(enabled && "queue".equals(ConnectionWidget.phase(c,game))){ValorantAlerts.watch(c);ValorantAlerts.start(c);}
        }
    }
    static boolean statsOpen(Context c,String game){return prefs(c).getBoolean(game+"Open",false);}
    static void toggleStats(Context c,String game)throws Exception{
        boolean open=!prefs(c).getBoolean(game+"Open",false);
        prefs(c).edit().putBoolean(game+"Open",open).apply();
        ConnectionWidget.updateAll(c);
        if(open)refresh(c,game);
    }
    static JSONObject read(Context c,String game,String command,Object arg)throws Exception{
        return read(c,game,command,arg,null);
    }
    static JSONObject read(Context c,String game,String command,Object arg,Object second)throws Exception{
        if(WidgetDemo.active(game)){
            JSONObject result=WidgetDemo.send(game,command,arg,second);
            if(result.has("error"))throw new IllegalStateException();
            return result;
        }
        Bridge bridge=QueueAlerts.restoreConnection(c);
        if(bridge==null)throw new IllegalStateException();
        JSONObject result=bridge.send(command,arg,second);
        if(result.has("error"))throw new IllegalStateException();
        return result;
    }
    static void setLeagueRoles(Context c,String first,String second)throws Exception{
        if(!LeagueRolePreferences.valid(first,second))throw new IllegalArgumentException();
        JSONObject state=read(c,ConnectionWidget.LOL,"state",null);
        if(!"Lobby".equals(state.optString("phase")) || !LeagueRolePreferences.supported(state.optInt("queue")))
            throw new IllegalStateException();
        read(c,ConnectionWidget.LOL,"roles",first,second);
    }
    static JSONObject valorantSelf(JSONObject state){
        if(state==null)return null;
        String self=state.optString("self");
        JSONArray team=state.optJSONArray("team");
        for(int i=0;!self.isEmpty() && team!=null && i<team.length();i++){
            JSONObject player=team.optJSONObject(i);
            if(player!=null && self.equals(player.optString("id")))return player;
        }
        return null;
    }
    static JSONArray valorantChoices(JSONObject state)throws JSONException{
        JSONArray result=new JSONArray();
        if(state==null || !state.optString("phase").equals("select"))return result;
        JSONObject self=valorantSelf(state);
        if(self==null || self.optString("state").equalsIgnoreCase("locked"))return result;
        java.util.Set<String> used=new java.util.HashSet<>();
        JSONArray team=state.optJSONArray("team");
        for(int i=0;team!=null && i<team.length();i++){
            JSONObject p=team.optJSONObject(i);
            if(p!=null && p!=self && p.optString("state").equalsIgnoreCase("locked"))used.add(p.optString("agent"));
        }
        for(JSONObject agent:ValorantAgents.filter(state.optJSONArray("agents"),""))
            if(agent.optBoolean("available",true) && !used.contains(agent.optString("id")))result.put(agent);
        return result;
    }
    static void selectValorant(Context c,String match,String agent,boolean lock)throws Exception{
        JSONObject state=read(c,ConnectionWidget.VAL,"valState",null);
        if(!state.optString("phase").equals("select") || match.isEmpty() || !match.equals(state.optString("match")))
            throw new IllegalStateException();
        JSONObject self=valorantSelf(state);
        if(self==null || self.optString("state").equalsIgnoreCase("locked"))throw new IllegalStateException();
        if(lock){
            if(agent.isEmpty() || !agent.equals(self.optString("agent")) ||
                !self.optString("state").equalsIgnoreCase("selected"))throw new IllegalStateException();
        }else if(ValorantWidgetDraft.find(valorantChoices(state),agent)==null)throw new IllegalStateException();
        read(c,ConnectionWidget.VAL,lock?"valLock":"valSelect",agent);
    }
    static void draftAction(Context c,String game,boolean confirm)throws Exception{
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject state=read(c,game,val?"valState":"state",null);
        if(!state.optString("phase").equals(val?"select":"ChampSelect"))throw new IllegalStateException();
        if(val){
            JSONArray team=state.optJSONArray("team"),agents=state.optJSONArray("agents");
            String selected="",self=state.optString("self"),status="";
            java.util.Set<String> used=new java.util.HashSet<>();
            for(int i=0;team!=null && i<team.length();i++){
                JSONObject p=team.optJSONObject(i);if(p==null)continue;
                if(self.equals(p.optString("id"))){selected=p.optString("agent");status=p.optString("state");}
                else if(p.optString("state").equals("locked"))used.add(p.optString("agent"));
            }
            if(status.equals("locked"))throw new IllegalStateException();
            if(confirm){if(selected.isEmpty())throw new IllegalStateException();read(c,game,"valLock",selected);return;}
            java.util.List<JSONObject> available=new java.util.ArrayList<>();
            for(int i=0;agents!=null && i<agents.length();i++){
                JSONObject a=agents.optJSONObject(i);if(a!=null && a.optBoolean("available",true) && !used.contains(a.optString("id")))available.add(a);
            }
            if(available.isEmpty())throw new IllegalStateException();
            int index=-1;for(int i=0;i<available.size();i++)if(selected.equals(available.get(i).optString("id")))index=i;
            JSONObject next=available.get((index+1)%available.size());read(c,game,"valSelect",next.optString("id"));
            prefs(c).edit().putString(game+"Choice",next.optString("name")).apply();
        }else{
            String turn=state.optString("turn");int id=state.optInt("actionId",-1);
            if(!java.util.Arrays.asList("intent","pick","ban").contains(turn))throw new IllegalStateException();
            int selected=state.optInt("hover");
            if(confirm){
                if(id<0 || selected<=0 || turn.equals("intent"))throw new IllegalStateException();
                read(c,game,turn,selected,id);return;
            }
            JSONArray champs=read(c,game,"catalog",null).optJSONArray("champions"),choices=state.optJSONArray("choices");
            java.util.List<JSONObject> available=new java.util.ArrayList<>();
            for(int i=0;champs!=null && i<champs.length();i++){
                JSONObject a=champs.optJSONObject(i);if(a==null || !a.optBoolean("available",true))continue;
                if(choices!=null){boolean allowed=false;for(int j=0;j<choices.length();j++)if(choices.optInt(j)==a.optInt("id"))allowed=true;if(!allowed)continue;}
                available.add(a);
            }
            if(available.isEmpty())throw new IllegalStateException();
            int index=-1;for(int i=0;i<available.size();i++)if(available.get(i).optInt("id")==selected)index=i;
            JSONObject next=available.get((index+1)%available.size());
            read(c,game,"hover",next.optInt("id"),turn.equals("intent")?-1:id);
            prefs(c).edit().putString(game+"Choice",Language.displayName(next)).apply();
        }
    }
    static JSONArray leagueChoices(JSONObject state,JSONArray catalog)throws JSONException{
        JSONArray out=new JSONArray(),choices=state.optJSONArray("choices");
        boolean ban=state.optString("turn").equals("ban");
        JSONObject bans=state.optJSONObject("banTeams");
        java.util.Set<Integer> banned=new java.util.HashSet<>(),allowed=new java.util.HashSet<>();
        for(String side:new String[]{"ally","enemy"}){
            JSONArray list=bans==null?null:bans.optJSONArray(side);
            for(int i=0;list!=null && i<list.length();i++){
                JSONObject entry=list.optJSONObject(i);if(entry!=null)banned.add(entry.optInt("championId"));
            }
        }
        for(int i=0;choices!=null && i<choices.length();i++)allowed.add(choices.optInt(i));
        for(int i=0;catalog!=null && i<catalog.length();i++){
            JSONObject champ=catalog.optJSONObject(i);if(champ==null)continue;
            int id=champ.optInt("id");
            if(id<=0 || banned.contains(id) || (choices!=null && !allowed.contains(id)) ||
                (!ban && !champ.optBoolean("available",true)))continue;
            out.put(champ);
        }
        return out;
    }
    static void selectLeagueChampion(Context c,String expected,int action,int champion,boolean direct)throws Exception{
        String game=ConnectionWidget.LOL;
        JSONObject state=read(c,game,"state",null);
        if(!state.optString("phase").equals("ChampSelect") || !expected.equals(state.optString("turn")) ||
            action!=state.optInt("actionId",-1) || champion<=0 ||
            !java.util.Arrays.asList("ban","pick","intent").contains(expected))throw new IllegalStateException();
        JSONArray choices=state.optJSONArray("choices");
        if(choices!=null){
            boolean allowed=false;
            for(int i=0;i<choices.length();i++)if(choices.optInt(i)==champion)allowed=true;
            if(!allowed)throw new IllegalStateException();
        }
        read(c,game,direct && choices!=null?"pick":"hover",champion,action);
    }
    static void lockLeagueChampion(Context c,String expected,int action,int champion)throws Exception{
        String game=ConnectionWidget.LOL;
        JSONObject state=read(c,game,"state",null);
        String turn=state.optString("turn");int id=state.optInt("actionId",-1),champ=state.optInt("hover");
        if(!state.optString("phase").equals("ChampSelect") || id<0 || champ<=0 ||
            !turn.equals(expected) || id!=action || champ!=champion ||
            !(turn.equals("ban") || turn.equals("pick")))throw new IllegalStateException();
        read(c,game,turn,champ,id);
    }
    private static void refresh(Context c,String game)throws Exception{
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject ranks=val && WidgetDemo.active(game)?StatsDemo.rank(true):
            !val && WidgetDemo.active(game)?StatsDemo.rank(false):read(c,game,val?"valRank":"rank",0);
        JSONObject history=WidgetDemo.active(game)?StatsDemo.history(val,0,System.currentTimeMillis()):read(c,game,val?"valHistory":"history",0);
        prefs(c).edit().putString(game+"Ranks",ranks.toString()).putString(game+"History",history.toString()).apply();
    }
    static void nextMode(Context c,String game)throws Exception{
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject state=read(c,game,val?"valState":"state",null);
        String phase=state.optString("phase");
        if(val){
            if(!phase.equals("lobby"))throw new IllegalStateException();
            JSONArray queues=state.optJSONArray("queues");
            if(queues==null || queues.length()<2)throw new IllegalStateException();
            String current=state.optString("queue");int index=-1;
            for(int i=0;i<queues.length();i++)if(current.equals(queues.optString(i)))index=i;
            String next=queues.optString((index+1)%queues.length());
            read(c,game,"valQueueType",next);rememberMode(c,next);
        }else{
            if(!phase.equals("Lobby") && !phase.equals("None"))throw new IllegalStateException();
            int current=state.optInt("queue",ConnectionWidget.queue(c)),index=-1;
            for(int i=0;i<QUEUES.length;i++)if(QUEUES[i]==current)index=i;
            int next=QUEUES[(index+1)%QUEUES.length];read(c,game,"lobby",next);
            ConnectionWidget.publish(c,game,"Lobby",next);
        }
    }
    static void selectLeagueMode(Context c,int queue)throws Exception{
        boolean supported=false;
        for(int id:QUEUES)if(id==queue)supported=true;
        if(!supported)throw new IllegalArgumentException();
        JSONObject state=read(c,ConnectionWidget.LOL,"state",null);
        String phase=state.optString("phase");
        if(!phase.equals("Lobby") && !phase.equals("None"))throw new IllegalStateException();
        read(c,ConnectionWidget.LOL,"lobby",queue);
        ConnectionWidget.publish(c,ConnectionWidget.LOL,"Lobby",queue);
    }
    static void selectValorantMode(Context c,String queue)throws Exception{
        JSONObject state=read(c,ConnectionWidget.VAL,"valState",null);
        JSONArray queues=state.optJSONArray("queues");
        if(!state.optString("phase").equals("lobby") || !state.optBoolean("owner") || queues==null)
            throw new IllegalStateException();
        boolean supported=false;
        for(int i=0;i<queues.length();i++)if(queue.equals(queues.optString(i)))supported=true;
        if(!supported)throw new IllegalArgumentException();
        read(c,ConnectionWidget.VAL,"valQueueType",queue);rememberMode(c,queue);
    }
    static void render(Context c,RemoteViews view,String game,String phase){
        boolean val=game.equals(ConnectionWidget.VAL),open=prefs(c).getBoolean(game+"Open",false);
        String mode=val?ValorantActivity.modeName(prefs(c).getString("valorantMode","unrated")):leagueMode(ConnectionWidget.queue(c));
        boolean lobby=phase.isEmpty() || phase.equals("None") || phase.equals("Lobby") || phase.equals("lobby");
        view.setTextViewText(R.id.widget_mode,Language.t("Modo de juego")+" · "+mode+(lobby?"  ⇄":""));
        ConnectionWidget.alertControl(view,alerts(c,game));
        view.setTextViewText(R.id.widget_stats,Language.t("Historial y rango")+(open?"  ▴":"  ▾"));
        for(int id:new int[]{R.id.widget_rank,R.id.widget_match_one,R.id.widget_match_two})view.setViewVisibility(id,open?View.VISIBLE:View.GONE);
        if(!open)return;
        String rank=Language.t("Sin rango disponible");String[] matches={"",""};
        view.setViewVisibility(R.id.widget_rank_icon,View.GONE);
        try{
            JSONObject data=new JSONObject(prefs(c).getString(game+"Ranks","{}"));
            JSONArray ranks=data.optJSONArray("ranks");
            JSONObject first=ranks==null?null:ranks.optJSONObject(0);
            if(first!=null){rank=HistoryActivity.rankName(val,first);
                String icon=RankDisplay.icon(val,first.optString("tier"));
                if(icon!=null)try(java.io.InputStream in=c.getAssets().open(icon)){
                    view.setImageViewBitmap(R.id.widget_rank_icon,BitmapFactory.decodeStream(in));
                    view.setViewVisibility(R.id.widget_rank_icon,View.VISIBLE);
                }catch(java.io.IOException ignored){}
                if(!first.isNull("points"))rank+=" · "+first.optInt("points")+(val?" RR":Language.t(" PL"));}
            JSONArray history=new JSONObject(prefs(c).getString(game+"History","{}")).optJSONArray("matches");
            for(int i=0;history!=null && i<2 && i<history.length();i++){
                JSONObject m=history.optJSONObject(i);if(m==null)continue;
                matches[i]=Language.t(m.optBoolean("win")?"Victoria":"Derrota")+" · "+m.optString("name")+" · "+
                    m.optInt("kills")+"/"+m.optInt("deaths")+"/"+m.optInt("assists");
            }
        }catch(JSONException ignored){}
        view.setTextViewText(R.id.widget_rank,rank);
        view.setTextViewText(R.id.widget_match_one,matches[0]);view.setTextViewText(R.id.widget_match_two,matches[1]);
    }
    private WidgetSummary(){}
}
