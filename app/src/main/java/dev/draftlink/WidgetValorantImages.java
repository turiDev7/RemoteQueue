package dev.draftlink;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import android.widget.ImageView;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.concurrent.*;

/** Loads the same local demo artwork and trusted VALORANT images used by the app. */
final class WidgetValorantImages {
    private static final ExecutorService worker=Executors.newFixedThreadPool(3);
    private static final LruCache<String,Bitmap> cache=new LruCache<>(48);
    static void load(ImageView view,JSONObject item){
        String path=item.optString("image"),key=path+"#"+item.optInt("tile",-1);
        view.setTag(key);view.setImageDrawable(null);
        Bitmap cached=cache.get(key);if(cached!=null){view.setImageBitmap(cached);return;}
        Context c=view.getContext().getApplicationContext();
        worker.execute(()->{
            Bitmap image=null;
            try{
                if(path.matches("valorant/[a-z0-9-]+[.]png")){
                    try(InputStream in=c.getAssets().open(path)){image=BitmapFactory.decodeStream(in);}
                }else if(path.matches("valorant/collection-[0-9]+[.]jpg") && item.optInt("tile",-1)>=0){
                    try(InputStream in=c.getAssets().open(path)){
                        BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(in,false);
                        if(decoder!=null)try{
                            int tile=item.optInt("tile"),x=tile%8*256,y=tile/8*112;
                            if(tile<96)image=decoder.decodeRegion(new Rect(x,y,x+256,y+112),null);
                        }finally{decoder.recycle();}
                    }
                }else if(path.startsWith("https://media.valorant-api.com/"))image=SecureImages.load(path,2);
            }catch(Exception ignored){}
            if(image!=null){
                cache.put(key,image);Bitmap result=image;
                view.post(()->{if(key.equals(view.getTag()))view.setImageBitmap(result);});
            }
        });
    }
    private WidgetValorantImages(){}
}
