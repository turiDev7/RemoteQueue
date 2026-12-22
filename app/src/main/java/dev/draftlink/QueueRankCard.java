package dev.draftlink;

import android.content.Context;
import android.graphics.*;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.concurrent.*;

/** Rank crest displayed in the space below the queue clock. */
final class QueueRankCard extends LinearLayout {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    private static Object cachedOwner;
    private static String cachedKey="";
    private static JSONObject cached;
    private static long cachedAt;
    private final boolean val,compact;

    QueueRankCard(Context c,boolean valorant,boolean demo,Bridge bridge,int queue){
        this(c,valorant,demo,bridge,queue,false);
    }
    QueueRankCard(Context c,boolean valorant,boolean demo,Bridge bridge,int queue,boolean compact){
        super(c);val=valorant;this.compact=compact;setOrientation(VERTICAL);setGravity(Gravity.CENTER);
        Object owner=demo?QueueRankCard.class:bridge;
        String key=valorant+":"+queue;
        if(owner==null){setVisibility(View.GONE);return;}
        worker.execute(()->{
            JSONObject data=null;
            long now=android.os.SystemClock.elapsedRealtime();
            if(cachedOwner==owner && cachedKey.equals(key) && now-cachedAt<60000)data=cached;
            else try{
                if(demo)data=StatsDemo.rank(valorant).put("name",Language.t("Tú")).put("level",87);
                else data=bridge.send(valorant?"valRank":"rankBadge",null,null);
                if(data!=null && !data.has("error")){
                    cachedOwner=owner;cachedKey=key;cached=data;cachedAt=now;
                }
            }catch(Exception ignored){}
            JSONObject result=data;
            Bitmap profile=null;
            try{
                String encoded=result==null?"":result.optString("profileImage","");
                if(!encoded.isEmpty()){
                    byte[] bytes=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT);
                    profile=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                }else if(demo && !valorant){
                    try(InputStream in=c.getAssets().open("rank-emblems/demo-profile.png")){profile=BitmapFactory.decodeStream(in);}
                }
            }catch(Exception ignored){}
            Bitmap icon=profile;
            main.post(()->render(result,icon,queue));
        });
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String value,int size,int color){
        TextView t=Rift.text(getContext(),value,size,color);
        t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.SERIF,Typeface.BOLD);return t;
    }
    private void render(JSONObject data,Bitmap profile,int queue){
        JSONObject rank=WidgetRank.select(data,val,queue);
        if(rank==null || RankDisplay.icon(val,rank.optString("tier"))==null){setVisibility(View.GONE);return;}
        removeAllViews();
        if(compact){
            addView(label(HistoryActivity.rankName(val,rank)+(rank.isNull("points")?"":" · "+rank.optInt("points")+(val?" RR":Language.t(" PL"))),16,Rift.GOLD));
            return;
        }
        Crest crest=new Crest(getContext(),val,rank.optString("tier"),rank.optString("division"),data.optInt("level"),profile);
        addView(crest,dp(190),dp(148));
        String name=data.optString("name","");
        if(!name.isEmpty())addView(label(name,20,Rift.IVORY));
        addView(label(HistoryActivity.rankName(val,rank).toUpperCase(java.util.Locale.ROOT)+
            (rank.isNull("points")?"":"  "+rank.optInt("points")+(val?" RR":Language.t(" PL"))),16,Rift.IVORY));
        if(!val && !WidgetRank.winRate(rank).isEmpty()){
            String wins=rank.optInt("wins")+" "+Language.t("V"),losses=rank.optInt("losses")+" "+Language.t("D");
            String value=wins+"  "+losses+"  "+WidgetRank.winRate(rank);
            SpannableString styled=new SpannableString(value);
            styled.setSpan(new ForegroundColorSpan(0xff70d591),0,wins.length(),0);
            styled.setSpan(new ForegroundColorSpan(0xffef7970),wins.length()+2,wins.length()+2+losses.length(),0);
            TextView stats=label("",15,Rift.GOLD);stats.setText(styled);addView(stats);
        }
    }

    private static final class Crest extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final Bitmap emblem,profile;
        private final boolean val;
        private final String division;
        private final int level;
        private final int accent,light,dark;
        Crest(Context c,boolean val,String tier,String division,int level,Bitmap profile){
            super(c);this.val=val;this.profile=profile;this.level=level;this.division=RankDisplay.leagueDivision(tier,division);
            switch(tier){
                case "GOLD":case "BRONZE":case "CHALLENGER":
                    accent=0xffb98a46;light=0xffffdf93;dark=0xff46301d;break;
                case "IRON":case "SILVER":
                    accent=0xff849eac;light=0xffd4ebf2;dark=0xff293844;break;
                case "EMERALD":case "PLATINUM":
                    accent=0xff4caa9c;light=0xffa4f5d6;dark=0xff173e3a;break;
                case "MASTER":case "GRANDMASTER":
                    accent=0xffb264b5;light=0xffefb6ef;dark=0xff412044;break;
                default:accent=0xff8a66d1;light=0xffbcdcff;dark=0xff282048;
            }
            Bitmap b=null;
            String path=val?RankDisplay.icon(true,tier):"rank-emblems/"+tier.toLowerCase(java.util.Locale.ROOT)+".png";
            try(InputStream in=c.getAssets().open(path)){b=BitmapFactory.decodeStream(in);}catch(Exception ignored){}
            emblem=b;
        }
        private void metal(Canvas c,float x,float y,float radius){
            p.setShader(new LinearGradient(x-radius,y-radius,x+radius,y+radius,
                new int[]{light,accent,dark,accent,dark},null,Shader.TileMode.CLAMP));
            c.drawCircle(x,y,radius,p);p.setShader(null);
        }
        private void badge(Canvas c,float x,float y,String text){
            p.setColor(dark);c.drawCircle(x,y,13,p);
            p.setColor(light);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawCircle(x,y,12,p);p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.create(Typeface.SERIF,Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(13);p.setColor(0xfff0e2ff);c.drawText(text,x,y+4.5f,p);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float scale=Math.min(getWidth()/220f,getHeight()/172f);
            c.save();c.translate((getWidth()-220*scale)/2,(getHeight()-172*scale)/2);c.scale(scale,scale);
            p.setColor(0xffffffff);
            if(val){if(emblem!=null)c.drawBitmap(emblem,null,new RectF(40,4,180,164),p);c.restore();return;}
            if(emblem!=null)c.drawBitmap(emblem,null,new RectF(6,23,214,149),p);
            Path spikes=new Path();spikes.moveTo(110,12);spikes.lineTo(129,45);spikes.lineTo(151,57);
            spikes.lineTo(155,102);spikes.lineTo(131,126);spikes.lineTo(110,159);
            spikes.lineTo(89,126);spikes.lineTo(65,102);spikes.lineTo(69,57);spikes.lineTo(91,45);spikes.close();
            p.setColor(dark);c.drawPath(spikes,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(accent);c.drawPath(spikes,p);p.setStyle(Paint.Style.FILL);
            metal(c,110,84,48);
            p.setColor(0xff10152c);c.drawCircle(110,84,41,p);
            c.save();Path circle=new Path();circle.addCircle(110,84,36,Path.Direction.CW);c.clipPath(circle);
            if(profile!=null){p.setColor(0xffffffff);c.drawBitmap(profile,null,new RectF(74,48,146,120),p);}
            else{
                p.setShader(new RadialGradient(103,72,48,0xffffda5e,0xff674314,Shader.TileMode.CLAMP));
                c.drawCircle(110,84,37,p);p.setShader(null);
            }
            c.restore();
            p.setColor(light);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawCircle(110,84,38,p);p.setStyle(Paint.Style.FILL);
            if(level>0)badge(c,110,35,String.valueOf(level));
            if(!division.isEmpty())badge(c,110,132,division);
            c.restore();
        }
    }
}
