package dev.draftlink;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.*;

/** The always-visible rank strip shared by the widget layouts. */
final class WidgetRank {
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private static final class Graphics {
        static final Handler main=new Handler(Looper.getMainLooper());
        static final LruCache<String,Bitmap> images=new LruCache<>(32);
    }
    private static ScheduledFuture<?> timer;
    private static String lastKey="";
    private static long lastAttempt;

    static synchronized void start(Context context){
        Context c=context.getApplicationContext();
        if(AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,ConnectionWidget.class)).length==0)return;
        if(timer==null || timer.isDone())timer=worker.scheduleWithFixedDelay(()->refresh(c),0,30,TimeUnit.SECONDS);
        else worker.execute(()->refresh(c));
    }
    static synchronized void stop(){
        if(timer!=null)timer.cancel(false);
        timer=null;lastKey="";lastAttempt=0;
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget-ranks",0);}
    private static String key(String game,boolean demo){return game+(demo?"-demo":"-live");}
    private static void refresh(Context c){
        String game=ConnectionWidget.game(c);
        boolean demo=WidgetDemo.active(game);
        if(!demo && ConnectionMonitor.state()!=ConnectionPolicy.State.CONNECTED)return;
        String key=key(game,demo);
        long now=android.os.SystemClock.elapsedRealtime();
        if(key.equals(lastKey) && now-lastAttempt<60000)return;
        lastKey=key;lastAttempt=now;
        try{
            JSONObject data=demo?StatsDemo.rank(game.equals(ConnectionWidget.VAL)):
                WidgetSummary.read(c,game,game.equals(ConnectionWidget.VAL)?"valRank":"rank",null);
            String value=data.toString();
            if(!value.equals(prefs(c).getString(key,""))){
                prefs(c).edit().putString(key,value).apply();
                Graphics.main.post(()->ConnectionWidget.updateAll(c));
            }
        }catch(Exception ignored){/* Keep the last known rank and retry later. */}
    }
    static JSONObject select(JSONObject data,boolean valorant,int queue){
        if(!valorant && queue!=420 && queue!=440)return null;
        JSONArray ranks=data==null?null:data.optJSONArray("ranks");
        if(ranks==null)return null;
        String wanted=valorant?"competitive":queue==440?"RANKED_FLEX_SR":"RANKED_SOLO_5x5";
        for(int i=0;i<ranks.length();i++){
            JSONObject r=ranks.optJSONObject(i);
            if(r!=null && wanted.equals(r.optString("queue")))return r;
        }
        return null;
    }
    static JSONObject current(Context c,String game){
        boolean val=game.equals(ConnectionWidget.VAL);
        if(val && !WidgetSummary.valorantMode(c).equals("competitive"))return null;
        try{return select(new JSONObject(prefs(c).getString(key(game,WidgetDemo.active(game)),"{}")),
            val,ConnectionWidget.queue(c));}
        catch(JSONException ignored){return null;}
    }
    static String label(Context c,String game){
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject rank=current(c,game);
        if(rank==null || RankDisplay.icon(val,rank.optString("tier"))==null)return "";
        return HistoryActivity.rankName(val,rank)+(rank.isNull("points")?"":" · "+rank.optInt("points")+(val?" RR":Language.t(" PL")));
    }
    static String winRate(JSONObject r){
        if(r==null || r.isNull("wins") || r.isNull("losses"))return "";
        int wins=r.optInt("wins"),losses=r.optInt("losses");
        if(wins<0 || losses<0 || wins+losses==0)return "";
        return String.format(Locale.US,"%.1f%%",100.0*wins/(wins+losses));
    }
    static void render(Context c,RemoteViews view,String game){
        boolean val=game.equals(ConnectionWidget.VAL);
        JSONObject rank=current(c,game);
        if(rank==null || RankDisplay.icon(val,rank.optString("tier"))==null){
            view.setViewVisibility(R.id.widget_rank_strip,View.GONE);return;
        }
        String title=HistoryActivity.rankName(val,rank).toUpperCase(Locale.ROOT);
        String points=rank.isNull("points")?"":rank.optInt("points")+(val?" RR":Language.t(" PL"));
        String rate=val?"":winRate(rank);
        Bitmap strip=strip(c,val,rank.optString("tier"),title,points,rate);
        view.setImageViewBitmap(R.id.widget_rank_strip,strip);
        view.setContentDescription(R.id.widget_rank_strip,title+" · "+points+(rate.isEmpty()?"":" · "+rate+" WR"));
        view.setViewVisibility(R.id.widget_rank_strip,View.VISIBLE);
    }
    private static Bitmap strip(Context c,boolean val,String tier,String title,String points,String rate){
        String cacheKey=val+":"+tier+":"+title+":"+points+":"+rate;
        Bitmap cached=Graphics.images.get(cacheKey);
        if(cached!=null)return cached;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(21);
        int width=Math.max(210,(int)(68+p.measureText(title)+p.measureText(points)+p.measureText(rate+" WR")+32));
        Bitmap b=Bitmap.createBitmap(width,38,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        p.setColor(0xe619302b);canvas.drawRoundRect(0,1,width,37,4,4,p);
        p.setColor(0xff9b8654);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);
        canvas.drawRoundRect(1,1,width-1,37,4,4,p);p.setStyle(Paint.Style.FILL);
        try(InputStream in=c.getAssets().open(RankDisplay.icon(val,tier))){
            Bitmap icon=BitmapFactory.decodeStream(in);
            if(icon!=null){p.setColor(0xffffffff);canvas.drawBitmap(icon,null,new Rect(4,3,38,35),p);}
        }catch(Exception ignored){}
        float x=42;
        p.setColor(0xffded8bb);canvas.drawText(title,x,26,p);x+=p.measureText(title)+9;
        float w=p.measureText(points);
        p.setColor(0xff34423a);canvas.drawRect(x-4,6,x+w+4,32,p);
        p.setColor(0xffe6d9a8);canvas.drawText(points,x,26,p);x+=w+12;
        if(!rate.isEmpty()){
            p.setColor(0xfff07866);canvas.drawText(rate,x,26,p);x+=p.measureText(rate)+3;
            p.setTextSize(16);p.setColor(0xffded8bb);canvas.drawText("WR",x,26,p);
        }
        Graphics.images.put(cacheKey,b);return b;
    }
    private WidgetRank(){}
}
