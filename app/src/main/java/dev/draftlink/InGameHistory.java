package dev.draftlink;

import android.content.Context;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.concurrent.*;

/** Recent completed matches, shared by both in-game screens. */
final class InGameHistory extends LinearLayout {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final boolean valorant,demo;
    private boolean loading,loaded;

    InGameHistory(Context context,boolean valorant,boolean demo){
        super(context);this.valorant=valorant;this.demo=demo;
        setOrientation(VERTICAL);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){
        TextView t=Rift.text(getContext(),value,size,color);
        t.setPadding(dp(8),dp(5),dp(8),dp(5));return t;
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();if(!loaded && !loading)load();
    }
    private void load(){
        if(loading)return;
        loading=true;removeAllViews();
        addView(text(Language.t("Partidas recientes"),19,Rift.GOLD));
        addView(text(Language.t("Cargando…"),15,Rift.IVORY));
        worker.execute(()->{
            JSONArray matches=null;
            try{
                JSONObject data=demo?StatsDemo.history(valorant,0,System.currentTimeMillis()):
                    QueueAlerts.connection==null?null:QueueAlerts.connection.send(valorant?"valHistory":"history",0,null);
                if(data!=null && !data.has("error"))matches=data.optJSONArray("matches");
            }catch(Exception ignored){}
            JSONArray result=matches;
            post(()->{
                loading=false;loaded=result!=null;removeAllViews();
                addView(text(Language.t("Partidas recientes"),19,Rift.GOLD));
                if(result==null){
                    TextView retry=text(Language.t("No se pudieron cargar todos los datos. Comprueba el cliente del juego.")+
                        " · "+Language.t("Actualizar"),14,Rift.IVORY);
                    addView(retry);retry.setOnClickListener(v->load());return;
                }
                if(result.length()==0)addView(text(Language.t("Sin partidas recientes"),15,Rift.IVORY));
                for(int i=0;i<Math.min(3,result.length());i++){
                    JSONObject m=result.optJSONObject(i);if(m==null)continue;
                    LinearLayout card=new LinearLayout(getContext());card.setOrientation(VERTICAL);
                    card.setBackground(ConnectionStyle.background(getContext(),false));
                    LayoutParams lp=new LayoutParams(-1,-2);lp.bottomMargin=dp(6);addView(card,lp);
                    String outcome=m.isNull("win")?Language.t("Sin resultado"):
                        Language.t(m.optBoolean("win")?"Victoria":"Derrota");
                    card.addView(text(outcome+" · "+HistoryActivity.modeName(valorant,m.optString("mode")),16,
                        m.isNull("win")?Rift.IVORY:m.optBoolean("win")?0xff72cfaa:0xffef8585));
                    String name=m.optString("name"),map=m.optString("map");
                    if(!name.isEmpty() || !map.isEmpty())card.addView(text(name+(!name.isEmpty()&&!map.isEmpty()?" · ":"")+map,17,Rift.GOLD));
                    if(!m.isNull("kills"))card.addView(text(m.optInt("kills")+" / "+m.optInt("deaths")+" / "+m.optInt("assists")+" KDA",15,Rift.IVORY));
                    if(m.optLong("date")>0)card.addView(text(android.text.format.DateFormat.getMediumDateFormat(getContext())
                        .format(new java.util.Date(m.optLong("date"))),13,Rift.IVORY));
                }
            });
        });
    }
}
