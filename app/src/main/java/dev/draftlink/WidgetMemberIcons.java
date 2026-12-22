package dev.draftlink;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import android.util.LruCache;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.HashMap;
import java.util.concurrent.*;

/** Loads small, rounded profile pictures for the widget roster. */
final class WidgetMemberIcons {
    private static final ExecutorService worker=Executors.newFixedThreadPool(3);
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final LruCache<String,Bitmap> images=new LruCache<>(64);
    private static final HashMap<String,Long> attempts=new HashMap<>();

    static void render(Context context,RemoteViews view,int id,JSONObject member){
        String encoded=member.optString("profileImage"),asset=member.optString("profileAsset"),
            url=member.optString("cardIcon");
        if(asset.isEmpty() && url.matches("valorant/card-[a-z0-9-]+[.]png"))asset=url;
        final String localAsset=asset;
        String key=!encoded.isEmpty()?"data:"+encoded.length()+":"+encoded.hashCode():
            !asset.isEmpty()?asset: url;
        Bitmap bitmap=images.get(key);
        view.setViewVisibility(id,bitmap==null?View.GONE:View.VISIBLE);
        if(bitmap!=null){view.setImageViewBitmap(id,bitmap);return;}
        if(key.isEmpty())return;
        synchronized(attempts){
            long now=SystemClock.elapsedRealtime();
            if(attempts.containsKey(key) && now-attempts.get(key)<300000)return;
            if(attempts.size()>200)attempts.clear();
            attempts.put(key,now);
        }
        Context c=context.getApplicationContext();
        worker.execute(()->{
            try{
                Bitmap source=null;
                if(!encoded.isEmpty()){
                    byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);
                    source=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                }else if(localAsset.matches("(rank-emblems/demo-profile|profile-icons/[0-9]+|valorant/card-[a-z0-9-]+)[.]png")){
                    try(InputStream in=c.getAssets().open(localAsset)){source=BitmapFactory.decodeStream(in);}
                }else if(url.startsWith("https://media.valorant-api.com/")){
                    source=SecureImages.load(url,2);
                }
                if(source==null)return;
                images.put(key,rounded(source));
                main.post(()->ConnectionWidget.updateAll(c));
            }catch(Exception ignored){/* Retry later if the image is unavailable. */}
        });
    }

    private static Bitmap rounded(Bitmap source){
        Bitmap out=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Path circle=new Path();circle.addCircle(24,24,22,Path.Direction.CW);
        canvas.save();canvas.clipPath(circle);
        int side=Math.min(source.getWidth(),source.getHeight());
        int x=(source.getWidth()-side)/2,y=(source.getHeight()-side)/2;
        canvas.drawBitmap(source,new Rect(x,y,x+side,y+side),new Rect(2,2,46,46),p);
        canvas.restore();
        p.setColor(0xffe6c681);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);
        canvas.drawCircle(24,24,22,p);
        return out;
    }
    private WidgetMemberIcons(){}
}
