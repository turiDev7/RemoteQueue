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
    private static volatile int locked;
    private static volatile int localRole=-1;
    private static volatile int incomingSwaps;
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
        task=null;signature="";board=null;description="";turn="";hover=0;actionId=-1;locked=0;localRole=-1;incomingSwaps=0;selectedName="";
    }
    static Bitmap board(){return board;}
    static String description(){return description;}
    static String turn(){return turn;}
    static int hover(){return hover;}
    static int actionId(){return actionId;}
    static int locked(){return locked;}
    static String selectedName(){return selectedName;}
    static int localRole(){return localRole;}
    static int incomingSwaps(){return incomingSwaps;}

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
                if(session!=generation || !ConnectionWidget.LOL.equals(ConnectionWidget.game(c)))return;
                String previous=ConnectionWidget.phase(c,ConnectionWidget.LOL);
                boolean changed=WidgetLobby.update(ConnectionWidget.LOL,state);
                changed|=ConnectionWidget.observeQueue(c,ConnectionWidget.LOL,state);
                int queue=state.optInt("queue",0);
                if(queue!=0 && queue!=ConnectionWidget.queue(c)){
                    ConnectionWidget.publish(c,ConnectionWidget.LOL,phase,queue);
                    changed=true;
                }
                if(phase.equals("ChampSelect")){
                    JSONObject data=compact(state);
                    String language=Language.t("Aliados");
                    if(!language.equals(boardLanguage)){boardLanguage=language;names=null;}
                    String next=data.toString()+language;
                    if(!next.equals(signature)){
                        signature=next;turn=data.optString("turn");hover=data.optInt("hover");
                        locked=data.optInt("locked");
                        actionId=data.optInt("actionId",-1);selectedName=championName(c,hover);
                        incomingSwaps=LeagueSwaps.incomingCount(data);
                        localRole=-1;
                        JSONArray team=data.optJSONArray("team");
                        for(int i=0;team!=null && i<team.length();i++){
                            JSONObject player=team.optJSONObject(i);
                            if(player!=null && player.optInt("cellId",-2)==data.optInt("localCell",-1))
                                localRole=roleIndex(player.optString("role"));
                        }
                        board=draw(c,data);changed=true;
                    }
                }else if(!signature.isEmpty()){
                    signature="";board=null;description="";turn="";hover=0;actionId=-1;locked=0;localRole=-1;incomingSwaps=0;selectedName="";changed=true;
                }
                if(!phase.isEmpty() && !phase.equals(previous))ConnectionWidget.publish(c,ConnectionWidget.LOL,phase,0);
                else if(changed)ConnectionWidget.updateAll(c);
            }
        }catch(Exception ignored){/* A busy bridge will be checked again on the next poll. */}
    }
    static JSONObject compact(JSONObject state)throws JSONException{
        JSONObject data=new JSONObject().put("turn",state.optString("turn")).put("hover",state.optInt("hover"))
            .put("locked",state.optInt("locked"))
            .put("actionId",state.optInt("actionId",-1)).put("localCell",state.optInt("localCell",-1));
        data.put("team",slots(state.optJSONArray("team"))).put("enemy",slots(state.optJSONArray("enemy")));
        data.put("pickOrder",state.optJSONArray("pickOrder")==null?new JSONArray():state.optJSONArray("pickOrder"));
        for(String key:new String[]{"positionSwaps","pickOrderSwaps"}){
            JSONArray source=state.optJSONArray(key),swaps=new JSONArray();
            for(int i=0;source!=null && i<source.length();i++){
                JSONObject s=source.optJSONObject(i);
                if(s!=null)swaps.put(new JSONObject().put("id",s.optInt("id",-1))
                    .put("cellId",s.optInt("cellId",-1)).put("state",s.optString("state")));
            }
            data.put(key,swaps);
        }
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
                .put("id",p.optInt("championId")>0?p.optInt("championId"):p.optInt("pickHover",0))
                .put("role",p.optString("assignedPosition")));
        }
        return out;
    }
    static int roleIndex(String role){
        String[] roles={"TOP","JUNGLE","MIDDLE","BOTTOM","UTILITY"};
        role=role==null?"":role.toUpperCase(java.util.Locale.ROOT);
        for(int i=0;i<roles.length;i++)if(roles[i].equals(role))return i;
        return -1;
    }
    static String roleLabel(int index){
        String[] labels={"Superior","Jungla","Central","Inferior","Apoyo"};
        return index>=0 && index<labels.length?Language.t(labels[index]):Language.t("Sin asignar");
    }
    private static final Bitmap[] roleIcons=new Bitmap[5];
    private static Bitmap roleIcon(Context c,int index){
        if(index<0 || index>=roleIcons.length)return null;
        if(roleIcons[index]==null){
            String[] files={"Top","Jungle","Mid","Bot","Support"};
            try(java.io.InputStream in=c.getAssets().open("roles/"+files[index]+".png")){
                roleIcons[index]=BitmapFactory.decodeStream(in);
            }catch(java.io.IOException ignored){}
        }
        return roleIcons[index];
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
            int y=new int[]{0,62,124,150}[row];
            p.setColor(row==1 || row==3?0xffef8b80:0xff6fd9db);p.setTextSize(13);p.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(Language.t(labels[row]),3,y+(row==0?28:23),p);
            desc.append(Language.t(labels[row])).append(": ");
            JSONArray entries=data.optJSONArray(keys[row]),active=data.optJSONArray("active");
            for(int col=0;col<5;col++){
                JSONObject item=entries==null?null:entries.optJSONObject(col);
                int id=item==null?0:item.optInt("id"),x=82+col*71;
                boolean self=row==0 && item!=null && item.optInt("cellId",-2)==data.optInt("localCell",-1);
                JSONObject pick=row<2 && item!=null?DraftPickOrder.forCell(data,item.optInt("cellId",-1)):null;
                boolean first=pick!=null && pick.optBoolean("first");
                boolean current=false;
                for(int j=0;row<2 && item!=null && active!=null && j<active.length();j++){
                    JSONObject a=active.optJSONObject(j);
                    if(a!=null && a.optInt("cellId",-2)==item.optInt("cellId",-1) && a.optString("type").equals("pick"))current=true;
                }
                p.setColor(first?0xffffd477:self?0xff6fd9db:current?0xffffd477:0xff486172);
                canvas.drawRoundRect(x,y+2,x+66,y+(row<2?60:24),4,4,p);
                p.setColor(0xff102733);canvas.drawRoundRect(x+2,y+4,x+64,y+(row<2?58:22),3,3,p);
                Bitmap icon=Rift.icon(c,"champion",id>=60000?id-60000:id);
                int iconX=row<2?x+5:x+24,iconY=y+(row<2?6:5),size=row<2?32:17;
                if(icon!=null){
                    p.setColor(0xffffffff);canvas.drawBitmap(icon,null,new Rect(iconX,iconY,iconX+size,iconY+size),p);
                    if(row>=2){p.setColor(0xfff47870);p.setStrokeWidth(3);canvas.drawLine(iconX,iconY+size,iconX+size,iconY,p);}
                }
                if(row<2 && item!=null){
                    int role=roleIndex(item.optString("role"));
                    Bitmap roleImage=roleIcon(c,role);
                    if(roleImage!=null){
                        p.setColor(0xffffffff);p.setColorFilter(new PorterDuffColorFilter(self?0xff6fd9db:0xffe6c681,PorterDuff.Mode.SRC_IN));
                        canvas.drawBitmap(roleImage,null,new Rect(x+40,y+12,x+59,y+31),p);p.setColorFilter(null);
                    }
                    String label=role<0 && row==1?"—":roleLabel(role);
                    if(self){
                        p.setTextAlign(Paint.Align.CENTER);p.setTextSize(11);p.setColor(0xff6fd9db);
                        canvas.drawText("★",x+33,y+52,p);p.setTextAlign(Paint.Align.LEFT);
                    }
                    if(self)desc.append(Language.t("Tú")).append(" · ");
                    desc.append(label).append(" ");
                    String orderLabel=DraftPickOrder.label(pick);
                    if(!orderLabel.isEmpty()){
                        p.setTextAlign(Paint.Align.RIGHT);p.setTextSize(10);p.setTypeface(Typeface.DEFAULT_BOLD);
                        p.setColor(first || current?0xffffd477:0xffb6c7d1);
                        canvas.drawText((first?"★":"")+pick.optInt("turn"),x+61,y+53,p);
                        p.setTextAlign(Paint.Align.LEFT);
                        desc.append(orderLabel).append(" ");
                    }
                }
                if(id>0)desc.append(championName(c,id)).append(", ");
            }
            desc.append(". ");
        }
        description=desc.toString();return bmp;
    }
    private LeagueWidgetDraft(){}
}
