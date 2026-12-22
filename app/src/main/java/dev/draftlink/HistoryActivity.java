package dev.draftlink;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.widget.*;
import org.json.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.*;

public final class HistoryActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService queueWorker=Executors.newSingleThreadExecutor();
    private final ExecutorService images=Executors.newFixedThreadPool(3);
    private static final LruCache<String,Bitmap> agentIcons=new LruCache<>(48);
    private final Handler queueTimer=new Handler(Looper.getMainLooper());
    private static java.lang.ref.WeakReference<Object> queueDemo=new java.lang.ref.WeakReference<>(null);
    private boolean fromQueue,watching;
    private int watchGeneration;
    private LinearLayout content;
    private boolean valorant,demo,busy,wide,rankLoaded;
    private int next;
    private JSONArray ranks=new JSONArray(),matches=new JSONArray();
    private boolean more;
    private String target="",profileName="";
    private String error="";
    static Intent intent(Context context,boolean valorant,boolean demo){
        return new Intent(context,HistoryActivity.class).putExtra("valorant",valorant).putExtra("demo",demo);
    }
    static void open(Activity activity,boolean valorant,boolean demo){
        activity.startActivity(intent(activity,valorant,demo));
    }
    static void openProfile(Activity activity,boolean valorant,boolean demo,String target,String name){
        activity.startActivity(new Intent(activity,HistoryActivity.class).putExtra("valorant",valorant)
            .putExtra("demo",demo).putExtra("target",target).putExtra("name",name));
    }
    static void openQueue(Activity activity,boolean valorant,Object demoSession){
        queueDemo=new java.lang.ref.WeakReference<>(demoSession);
        activity.startActivity(new Intent(activity,HistoryActivity.class).putExtra("valorant",valorant)
            .putExtra("demo",demoSession!=null).putExtra("queue",true));
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);Language.init(this);
        valorant=getIntent().getBooleanExtra("valorant",false);demo=getIntent().getBooleanExtra("demo",false);
        fromQueue=getIntent().getBooleanExtra("queue",false);
        target=getIntent().getStringExtra("target");if(target==null)target="";
        profileName=getIntent().getStringExtra("name");if(profileName==null)profileName="";
        wide=getResources().getConfiguration().screenWidthDp>=600;
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackground(new Rift(this));
        FrameLayout frame=new FrameLayout(this);scroll.addView(frame);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(16),dp(16),dp(24));
        int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(840));
        frame.addView(content,new FrameLayout.LayoutParams(width,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        setContentView(scroll);load(true);
    }
    @Override protected void onResume(){super.onResume();if(demo)ConnectionMonitor.demo(true);else if(QueueAlerts.connection!=null)Bridge.startHeartbeat(QueueAlerts.connection);
        if(fromQueue){watching=true;watchGeneration++;queueTimer.post(checkQueue);}}
    @Override protected void onPause(){watching=false;watchGeneration++;queueTimer.removeCallbacks(checkQueue);
        Bridge.pauseHeartbeat();if(demo)ConnectionMonitor.demo(false);super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();queueWorker.shutdownNow();images.shutdownNow();super.onDestroy();}
    private final Runnable checkQueue=this::pollQueue;
    private void pollQueue(){
        if(!watching)return;
        int generation=watchGeneration;
        queueWorker.execute(()->{
            JSONObject state=null;Object local=queueDemo.get();
            try{
                if(demo){
                    if(local instanceof Demo)state=((Demo)local).send("state",null,null);
                    else if(local instanceof ValorantDemo)state=((ValorantDemo)local).send("valState",null,null);
                }else if(QueueAlerts.connection!=null){
                    state=QueueAlerts.connection.send(valorant?"valAlertState":"readyStatus",null,null);
                }
            }catch(Exception ignored){}
            JSONObject result=state;
            runOnUiThread(()->{
                if(!watching || generation!=watchGeneration)return;
                if((demo && local==null) || (result!=null && !result.has("error") &&
                    QueueHistoryPolicy.shouldReturn(valorant,result.optString("phase"),result.optBoolean("pending")))){
                    finish();return;
                }
                queueTimer.postDelayed(checkQueue,1200);
            });
        });
    }
    private JSONObject read(String action,int offset)throws Exception{
        if(demo)return action.equals("rank")?StatsDemo.rank(valorant,target):StatsDemo.history(valorant,offset,System.currentTimeMillis(),target);
        Bridge bridge=QueueAlerts.connection;
        if(bridge==null)throw new IllegalStateException();
        String command=valorant?(action.equals("rank")?"valRank":"valHistory"):action;
        JSONObject data=target.isEmpty()?bridge.send(command,offset,null):bridge.send(
            valorant?(action.equals("rank")?"valProfileRank":"valProfileHistory"):
                (action.equals("rank")?"profileRank":"profileHistory"),target,offset);
        if(data.has("error"))throw new IllegalStateException();
        return data;
    }
    private void load(boolean reset){
        if(busy)return;
        busy=true;error="";
        if(reset){next=0;matches=new JSONArray();ranks=new JSONArray();rankLoaded=false;more=false;}
        int offset=next;render();
        worker.execute(()->{
            JSONArray rankResult=null;JSONObject page=null;
            if(reset)try{rankResult=read("rank",0).optJSONArray("ranks");}catch(Exception ignored){}
            try{page=read("history",offset);}catch(Exception ignored){}
            JSONArray r=rankResult;JSONObject p=page;
            runOnUiThread(()->{
                if(isDestroyed() || isFinishing())return;
                busy=false;
                if(reset){rankLoaded=r!=null;if(r!=null)ranks=r;}
                if(p!=null){
                    JSONArray list=p.optJSONArray("matches");
                    for(int i=0;list!=null && i<list.length();i++)matches.put(list.opt(i));
                    next=p.optInt("next",offset);more=p.optBoolean("hasMore");
                }
                if(p==null || (reset && r==null))error=Language.t("No se pudieron cargar todos los datos. Comprueba el cliente del juego.");
                render();
            });
        });
    }
    private TextView text(String value,int size,int color){
        TextView t=Rift.text(this,value,size,color);t.setPadding(dp(8),dp(5),dp(8),dp(5));return t;
    }
    private void button(String value,Runnable action){
        Button b=new Button(this);b.setText(Language.t(value));Rift.buttonStyle(b,false);
        content.addView(b,-1,dp(50));b.setOnClickListener(v->action.run());
    }
    private LinearLayout card(){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);
        row.setBackground(ConnectionStyle.background(this,false));row.setPadding(dp(8),dp(6),dp(8),dp(6));return row;
    }
    private void addCard(LinearLayout parent,LinearLayout card){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0);
        lp.setMargins(dp(4),dp(4),dp(4),dp(4));parent.addView(card,lp);
    }
    private ImageView characterIcon(JSONObject data,int size){
        ImageView icon=new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(!valorant){Picker.portrait(icon,data.optInt("championId"));return icon;}
        String id=data.optString("agentId"),url=data.optString("agentImage");
        String source=demo && id.matches("[a-fA-F0-9-]{36}")?"valorant/agent-"+id+".png":url;
        if(source.isEmpty())return icon;
        Bitmap cached=agentIcons.get(source);
        if(cached!=null){icon.setImageBitmap(cached);return icon;}
        images.execute(()->{
            try{
                Bitmap bitmap;
                if(source.startsWith("valorant/")){
                    try(java.io.InputStream in=getAssets().open(source)){bitmap=android.graphics.BitmapFactory.decodeStream(in);}
                }else bitmap=SecureImages.load(source,2);
                if(bitmap!=null){agentIcons.put(source,bitmap);icon.post(()->icon.setImageBitmap(bitmap));}
            }catch(java.io.IOException ignored){}
        });
        return icon;
    }
    private void scoreboard(JSONObject match){
        JSONArray players=match.optJSONArray("players");
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12),dp(8),dp(12),dp(8));
        if(players==null || players.length()==0){
            body.addView(text(Language.t("Sin datos disponibles"),15,Rift.IVORY));
        }else{
            Map<String,java.util.List<JSONObject>> teams=new LinkedHashMap<>();
            String localTeam=null;
            for(int i=0;i<players.length();i++){
                JSONObject p=players.optJSONObject(i);if(p==null)continue;
                String team=p.optString("team");
                if(p.optBoolean("self"))localTeam=team;
                teams.computeIfAbsent(team,k->new java.util.ArrayList<>()).add(p);
            }
            java.util.List<String> order=new java.util.ArrayList<>(teams.keySet());
            if(localTeam!=null && order.remove(localTeam))order.add(0,localTeam);
            for(String team:order){
                String title=order.size()==1?Language.t("Jugadores"):
                    team.equals(localTeam)?Language.t("Tu equipo"):
                    order.size()==2?Language.t("Equipo rival"):Language.t("Equipo")+" "+team;
                body.addView(text(title,17,team.equals(localTeam)?Rift.BLUE:Rift.GOLD));
                for(JSONObject p:teams.get(team)){
                    LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(4),dp(3),dp(4),dp(3));
                    if(p.optBoolean("self"))row.setBackgroundColor(0x3347cdd3);
                    row.addView(characterIcon(p,34),dp(34),dp(34));
                    LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);
                    TextView name=text(p.optString("name",Language.t("Jugador")),14,Rift.IVORY);
                    name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(name);
                    String stat=valorant?(p.isNull("score")?"":Language.t("Puntuación")+" "+p.optInt("score")):
                        (p.isNull("cs")?"":Language.t("Súbditos")+" "+p.optInt("cs"));
                    if(!stat.isEmpty())labels.addView(text(stat,11,Rift.GOLD));
                    row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                    String kda=statValue(p,"kills")+" / "+statValue(p,"deaths")+" / "+statValue(p,"assists");
                    row.addView(text(kda,13,Rift.IVORY));body.addView(row,-1,-2);
                }
            }
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle(Language.t("Marcador de la partida")).setView(scroll)
            .setPositiveButton(Language.t("Cerrar"),null).show();
        Rift.skin(dialog);
    }
    private static String statValue(JSONObject p,String key){return p.isNull(key)?"–":String.valueOf(p.optInt(key));}
    static JSONArray orderedRanks(JSONArray source,boolean valorant){
        if(valorant)return source;
        JSONArray ordered=new JSONArray();
        for(boolean solo:new boolean[]{true,false})for(int i=0;i<source.length();i++){
            JSONObject rank=source.optJSONObject(i);
            if(rank!=null && rank.optString("queue").equals("RANKED_SOLO_5x5")==solo)ordered.put(rank);
        }
        return ordered;
    }
    private void render(){
        content.removeAllViews();
        content.addView(text(Language.t("Historial y rango")+(demo?" · "+Language.t("Demo local"):""),26,Rift.GOLD));
        content.addView(text(valorant?"VALORANT":"League of Legends",16,Rift.IVORY));
        if(!profileName.isEmpty())content.addView(text(profileName,20,Rift.GOLD));
        content.addView(text(Language.t("Rango competitivo"),19,Rift.GOLD));
        LinearLayout rankRow=null;
        JSONArray displayRanks=orderedRanks(ranks,valorant);
        for(int i=0;i<displayRanks.length();i++){
            JSONObject r=displayRanks.optJSONObject(i);if(r==null)continue;
            if(!wide || i%2==0){rankRow=new LinearLayout(this);content.addView(rankRow);}
            LinearLayout card=card();
            String queue=r.optString("queue");
            card.addView(text(Language.t(queue.equals("RANKED_SOLO_5x5")?"Solo/Dúo":queue.equals("RANKED_FLEX_SR")?"Flexible":"Competitivo"),15,Rift.IVORY));
            LinearLayout rankTitle=new LinearLayout(this);
            rankTitle.setGravity(Gravity.CENTER_VERTICAL);
            String iconPath=RankDisplay.icon(valorant,r.optString("tier"));
            if(iconPath!=null){
                try(java.io.InputStream in=getAssets().open(iconPath)){
                    ImageView icon=new ImageView(this);
                    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    icon.setImageBitmap(android.graphics.BitmapFactory.decodeStream(in));
                    icon.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    rankTitle.addView(icon,dp(56),dp(56));
                }catch(java.io.IOException ignored){}
            }
            rankTitle.addView(text(rankName(valorant,r),21,Rift.GOLD));
            card.addView(rankTitle);
            if(!r.isNull("points"))card.addView(text(r.optInt("points")+(valorant?" RR":Language.t(" PL")),15,Rift.IVORY));
            if(!valorant)card.addView(text(r.optInt("wins")+Language.t(" V / ")+r.optInt("losses")+Language.t(" D"),14,Rift.IVORY));
            addCard(rankRow,card);
        }
        if(!busy && rankLoaded && ranks.length()==0)content.addView(text(Language.t("Sin rango disponible"),15,Rift.IVORY));
        content.addView(text(Language.t("Partidas recientes"),19,Rift.GOLD));
        LinearLayout row=null;
        for(int i=0;i<matches.length();i++){
            JSONObject m=matches.optJSONObject(i);if(m==null)continue;
            if(!wide || i%2==0){row=new LinearLayout(this);content.addView(row);}
            LinearLayout card=card();
            String result=m.isNull("win")?Language.t("Sin resultado"):Language.t(m.optBoolean("win")?"Victoria":"Derrota");
            card.addView(text(result+" · "+modeName(valorant,m.optString("mode")),16,m.isNull("win")?Rift.IVORY:m.optBoolean("win")?0xff72cfaa:0xffef8585));
            String name=m.optString("name");
            if(!m.optString("map").isEmpty())name+=(name.isEmpty()?"":" · ")+m.optString("map");
            LinearLayout character=new LinearLayout(this);character.setGravity(Gravity.CENTER_VERTICAL);
            character.addView(characterIcon(m,40),dp(40),dp(40));
            if(!name.isEmpty())character.addView(text(name,17,Rift.GOLD));
            card.addView(character);
            if(!m.isNull("kills"))card.addView(text(m.optInt("kills")+" / "+m.optInt("deaths")+" / "+m.optInt("assists")+" KDA",15,Rift.IVORY));
            long date=m.optLong("date");
            if(date>0)card.addView(text(android.text.format.DateFormat.getMediumDateFormat(this).format(new java.util.Date(date)),13,Rift.IVORY));
            card.setOnClickListener(v->scoreboard(m));card.setFocusable(true);
            addCard(row,card);
        }
        if(busy)content.addView(text(Language.t("Cargando…"),15,Rift.IVORY));
        if(!error.isEmpty())content.addView(text(error,15,0xffef8585));
        if(!busy && more)button("Cargar más",()->load(false));
        if(!busy)button("Actualizar",()->load(true));
        button("Volver",this::finish);
    }
    static String rankName(boolean valorant,JSONObject r){
        if(valorant){
            int tier=r.optInt("tier");
            String[] names={"Hierro","Bronce","Plata","Oro","Platino","Diamante","Ascendente","Inmortal"};
            if(tier==27)return Language.t("Radiante");
            if(tier<3 || tier>26)return Language.t("Sin rango disponible");
            return Language.t(names[(tier-3)/3])+" "+((tier-3)%3+1);
        }
        String tier=r.optString("tier");
        if(tier.isEmpty() || tier.equals("NONE") || tier.equals("NA"))return Language.t("Sin rango disponible");
        String localized;
        switch(tier){
            case "IRON":localized="Hierro";break;case "BRONZE":localized="Bronce";break;
            case "SILVER":localized="Plata";break;case "GOLD":localized="Oro";break;
            case "PLATINUM":localized="Platino";break;case "EMERALD":localized="Esmeralda";break;
            case "DIAMOND":localized="Diamante";break;case "MASTER":localized="Maestro";break;
            case "GRANDMASTER":localized="Gran Maestro";break;case "CHALLENGER":localized="Retador";break;
            default:localized=tier;
        }
        String division=RankDisplay.leagueDivision(tier,r.optString("division"));
        return Language.t(localized)+(division.isEmpty()?"":" "+division);
    }
    static String modeName(boolean valorant,String mode){
        if(valorant)return Language.t(mode.equals("competitive")?"Competitivo":mode.equals("unrated")?"Sin clasificar":mode);
        switch(mode){
            case "420":return Language.t("Solo/Dúo");case "440":return Language.t("Flexible");case "450":return "ARAM";
            case "2400":return "ARAM: Mayhem";case "400":return "Draft Pick";case "480":return "Swiftplay";
            default:return mode;
        }
    }
}
