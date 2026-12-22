package dev.draftlink;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import org.json.*;
import java.io.InputStream;
import java.util.concurrent.*;

/** Watches Agent Select for the widget and renders the visible team. */
final class ValorantWidgetDraft {
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final LruCache<String,Bitmap> images=new LruCache<>(32);
    private static ScheduledFuture<?> timer;
    private static volatile Bitmap board;
    private static volatile String description="",signature="";
    private static volatile JSONObject state;
    private static volatile long deadline;
    static synchronized void start(Context context){
        Context c=context.getApplicationContext();
        if(!ConnectionWidget.VAL.equals(ConnectionWidget.game(c)) ||
            AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,ConnectionWidget.class)).length==0){stop();return;}
        if(timer==null || timer.isDone())timer=worker.scheduleWithFixedDelay(()->poll(c),0,4,TimeUnit.SECONDS);
    }
    static synchronized void stop(){
        if(timer!=null)timer.cancel(false);
        timer=null;state=null;board=null;deadline=0;description="";signature="";
    }
    static Bitmap board(){return board;}
    static String description(){return description;}
    static JSONObject state(){return state;}
    static long deadline(){return deadline;}
    private static void poll(Context c){
        try{
            if(!ConnectionWidget.VAL.equals(ConnectionWidget.game(c)))return;
            boolean demo=WidgetDemo.active(ConnectionWidget.VAL);
            if(!demo && ConnectionMonitor.state()!=ConnectionPolicy.State.CONNECTED)return;
            JSONObject phase=WidgetSummary.read(c,ConnectionWidget.VAL,demo?"valState":"valAlertState",null);
            String next=phase.optString("phase");
            if(!ConnectionWidget.VAL.equals(ConnectionWidget.game(c)))return;
            if(ConnectionWidget.observeQueue(c,ConnectionWidget.VAL,phase))main.post(()->ConnectionWidget.updateAll(c));
            if(next.equals("lobby") || next.equals("queue")){
                JSONObject lobby=demo?phase:WidgetSummary.read(c,ConnectionWidget.VAL,"valState",null);
                if(!ConnectionWidget.VAL.equals(ConnectionWidget.game(c)))return;
                boolean changed=WidgetLobby.update(ConnectionWidget.VAL,lobby);
                changed|=WidgetSummary.rememberMode(c,lobby.optString("queue"));
                if(changed)main.post(()->ConnectionWidget.updateAll(c));
            }else if(WidgetLobby.update(ConnectionWidget.VAL,phase))main.post(()->ConnectionWidget.updateAll(c));
            if(next.equals("select")){
                JSONObject full=demo?phase:WidgetSummary.read(c,ConnectionWidget.VAL,"valState",null);
                long remaining=full.optLong("remaining",-1);
                deadline=remaining<0?0:android.os.SystemClock.elapsedRealtime()+remaining/1000000L;
                String sig=String.valueOf(full.optJSONArray("team"))+":"+full.optString("match")+":"+full.optString("map");
                if(!sig.equals(signature)){
                    Bitmap rendered=draw(c,full);
                    state=full;board=rendered;signature=sig;
                    main.post(()->ConnectionWidget.updateAll(c));
                }
            }else if(!signature.isEmpty()){
                state=null;board=null;deadline=0;description="";signature="";
                main.post(()->ConnectionWidget.updateAll(c));
            }
            if(!next.isEmpty() && !next.equals(ConnectionWidget.phase(c,ConnectionWidget.VAL)))
                ConnectionWidget.publish(c,ConnectionWidget.VAL,next,0);
        }catch(Exception ignored){}
    }
    static JSONObject find(JSONArray list,String id){
        for(int i=0;list!=null && i<list.length();i++){
            JSONObject item=list.optJSONObject(i);
            if(item!=null && id.equalsIgnoreCase(item.optString("id")))return item;
        }
        return null;
    }
    private static Bitmap icon(Context c,String path){
        if(path.isEmpty())return null;
        Bitmap b=images.get(path);if(b!=null)return b;
        try{
            if(path.matches("valorant/[a-z0-9-]+[.]png")){
                try(InputStream in=c.getAssets().open(path)){b=BitmapFactory.decodeStream(in);}
            }else if(path.startsWith("https://media.valorant-api.com/"))b=SecureImages.load(path,2);
            if(b!=null)images.put(path,b);
        }catch(Exception ignored){}
        return b;
    }
    private static Bitmap draw(Context c,JSONObject data){
        Bitmap result=Bitmap.createBitmap(460,105,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(result);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        JSONArray team=data.optJSONArray("team"),agents=data.optJSONArray("agents");
        StringBuilder desc=new StringBuilder();
        for(int i=0;team!=null && i<Math.min(5,team.length());i++){
            JSONObject player=team.optJSONObject(i);if(player==null)continue;
            String id=player.optString("agent"),status=player.optString("state");
            JSONObject agent=find(agents,id);
            int x=i*92;
            p.setColor(status.equals("locked")?0xffef6672:0xff546775);
            canvas.drawRoundRect(x+2,2,x+89,102,7,7,p);
            p.setColor(0xff152530);canvas.drawRoundRect(x+4,4,x+87,100,6,6,p);
            Bitmap image=icon(c,agent==null?player.optString("cardIcon"):agent.optString("image"));
            if(image!=null){p.setColor(0xffffffff);canvas.drawBitmap(image,null,new Rect(x+18,7,x+74,63),p);}
            p.setTextAlign(Paint.Align.CENTER);p.setTextSize(12);p.setColor(0xfff0e5d0);
            String name=player.optString("name","");if(name.isEmpty())name=Language.t("Aliado");
            if(name.equals("Tú"))name=Language.t(name);
            if(name.length()>12)name=name.substring(0,12);
            canvas.drawText(name,x+46,78,p);
            p.setTextSize(10);p.setColor(0xffe6c681);
            String label=agent==null?Language.t("Sin elegir"):agent.optString("name");
            canvas.drawText(label,x+46,93,p);
            desc.append(name).append(" · ").append(label).append(" · ").append(status).append(". ");
        }
        description=desc.toString();return result;
    }
    private ValorantWidgetDraft(){}
}
