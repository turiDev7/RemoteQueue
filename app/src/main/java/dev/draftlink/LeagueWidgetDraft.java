package dev.draftlink;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.util.concurrent.*;

/** Updates the League widget while a game is being selected. */
final class LeagueWidgetDraft {
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private static ScheduledFuture<?> task;
    private static long generation;
    private static String signature="";
    private static volatile Bitmap board;
    private static volatile String description="";
    private static volatile String turn="";
    private static volatile int hover;
    private static volatile int actionId;
    private static volatile String selectedName="";
    private static JSONObject names;
    private static String boardLanguage="";

    static synchronized void start(Context context){
        Context app=context.getApplicationContext();
        int[] ids=AppWidgetManager.getInstance(app).getAppWidgetIds(new ComponentName(app,ConnectionWidget.class));
        if(ids.length==0 || !ConnectionWidget.game(app).equals(ConnectionWidget.LOL)){stop();return;}
        if(task!=null && !task.isDone())return;
        long session=++generation;
        task=worker.scheduleWithFixedDelay(()->poll(app,session),0,2200,TimeUnit.MILLISECONDS);
    }
    static synchronized void stop(){
        generation++;
        if(task!=null)task.cancel(false);
        task=null;signature="";board=null;description="";turn="";hover=0;actionId=-1;selectedName="";
    }
    static Bitmap board(){return board;}
    static String description(){return description;}
    static String turn(){return turn;}
    static int hover(){return hover;}
    static int actionId(){return actionId;}
    static String selectedName(){return selectedName;}

    private static void poll(Context c,long session){
        try{
            if(!ConnectionWidget.game(c).equals(ConnectionWidget.LOL))return;
            boolean demo=WidgetDemo.active(ConnectionWidget.LOL);
            Bridge client=QueueAlerts.connection;
            if(!demo && (client==null || client.isRevoked()))return;
            JSONObject state=demo?WidgetDemo.send(ConnectionWidget.LOL,"widgetDraft",null,null):client.send("widgetDraft",null,null);
            if(state.has("error"))return;
            String phase=state.optString("phase");
            synchronized(LeagueWidgetDraft.class){
                if(session!=generation)return;
                String previous=ConnectionWidget.phase(c,ConnectionWidget.LOL);
                boolean changed=false;
                if(phase.equals("ChampSelect")){
                    JSONObject data=compact(state);
                    String language=Language.t("Aliados");
                    if(!language.equals(boardLanguage)){boardLanguage=language;names=null;}
                    String next=data.toString()+language;
                    if(!next.equals(signature)){
                        signature=next;turn=data.optString("turn");hover=data.optInt("hover");
                        actionId=data.optInt("actionId",-1);selectedName=championName(c,hover);
                        board=draw(c,data);changed=true;
                    }
                }else if(!signature.isEmpty()){
                    signature="";board=null;description="";turn="";hover=0;actionId=-1;selectedName="";changed=true;
                }
                if(!phase.isEmpty() && !phase.equals(previous))ConnectionWidget.publish(c,ConnectionWidget.LOL,phase,0);
                else if(changed)ConnectionWidget.updateAll(c);
            }
        }catch(Exception ignored){/* A busy bridge will be checked again on the next poll. */}
    }
    static JSONObject compact(JSONObject state)throws JSONException{
        JSONObject data=new JSONObject().put("turn",state.optString("turn")).put("hover",state.optInt("hover"))
            .put("actionId",state.optInt("actionId",-1));
        data.put("team",slots(state.optJSONArray("team"))).put("enemy",slots(state.optJSONArray("enemy")));
        JSONObject bans=state.optJSONObject("banTeams");
        data.put("allyBans",slots(bans==null?null:bans.optJSONArray("ally")));
        data.put("enemyBans",slots(bans==null?null:bans.optJSONArray("enemy")));
        JSONArray active=new JSONArray(),source=state.optJSONArray("activeActions");
        for(int i=0;source!=null && i<source.length();i++){
            JSONObject a=source.optJSONObject(i);
            if(a!=null)active.put(new JSONObject().put("cellId",a.optInt("cellId",-1)).put("type",a.optString("type")));
        }
        return data.put("active",active);
    }
    private static JSONArray slots(JSONArray source)throws JSONException{
        JSONArray out=new JSONArray();
        for(int i=0;source!=null && i<source.length() && i<5;i++){
            JSONObject p=source.optJSONObject(i);
            if(p!=null)out.put(new JSONObject().put("cellId",p.optInt("cellId",-1))
                .put("id",p.optInt("championId",p.optInt("pickHover",0))>0?p.optInt("championId"):p.optInt("pickHover",0)));
        }
        return out;
    }
    private static String championName(Context c,int id){
        if(id<=0)return "";
        if(names==null)try(java.io.InputStream in=c.getAssets().open("demo.json")){
            java.util.Scanner scanner=new java.util.Scanner(in,"UTF-8").useDelimiter("\\A");
            JSONArray list=new JSONObject(scanner.next()).getJSONArray("champions");
            names=new JSONObject();
            for(int i=0;i<list.length();i++){
                JSONObject champ=list.optJSONObject(i);
                if(champ!=null)names.put(String.valueOf(champ.optInt("id")),Language.displayName(champ));
            }
        }catch(Exception ignored){names=new JSONObject();}
        return names.optString(String.valueOf(id),"#"+id);
    }
    private static Bitmap draw(Context c,JSONObject data){
        Bitmap bmp=Bitmap.createBitmap(440,176,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bmp);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        String[] keys={"team","enemy","allyBans","enemyBans"};
        String[] labels={"Aliados","Rivales","Vetos aliados","Vetos rivales"};
        StringBuilder desc=new StringBuilder();
        for(int row=0;row<4;row++){
            int y=row*44;
            p.setColor(row==1 || row==3?0xffef8b80:0xff6fd9db);p.setTextSize(13);p.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(Language.t(labels[row]),3,y+26,p);
            desc.append(Language.t(labels[row])).append(": ");
            JSONArray entries=data.optJSONArray(keys[row]),active=data.optJSONArray("active");
            for(int col=0;col<5;col++){
                JSONObject item=entries==null?null:entries.optJSONObject(col);
                int id=item==null?0:item.optInt("id"),x=92+col*69;
                boolean current=false;
                for(int j=0;row<2 && item!=null && active!=null && j<active.length();j++){
                    JSONObject a=active.optJSONObject(j);
                    if(a!=null && a.optInt("cellId",-2)==item.optInt("cellId",-1) && a.optString("type").equals("pick"))current=true;
                }
                p.setColor(current?0xffffd477:0xff486172);canvas.drawRect(x,y+3,x+40,y+41,p);
                p.setColor(0xff102733);canvas.drawRect(x+2,y+5,x+38,y+39,p);
                Bitmap icon=Rift.icon(c,"champion",id>=60000?id-60000:id);
                if(icon!=null){
                    p.setColor(0xffffffff);canvas.drawBitmap(icon,null,new Rect(x+3,y+6,x+37,y+38),p);
                    if(row>=2){p.setColor(0xfff47870);p.setStrokeWidth(3);canvas.drawLine(x+4,y+37,x+36,y+7,p);}
                }
                if(id>0)desc.append(championName(c,id)).append(", ");
            }
            desc.append(". ");
        }
        description=desc.toString();return bmp;
    }
    private LeagueWidgetDraft(){}
}
