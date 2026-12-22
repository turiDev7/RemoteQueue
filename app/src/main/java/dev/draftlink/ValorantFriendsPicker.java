package dev.draftlink;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class ValorantFriendsPicker {
    interface Source { void refresh(Consumer<JSONObject> callback); }
    private static final ExecutorService io=Executors.newFixedThreadPool(3);
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final LruCache<String,Bitmap> images=new LruCache<>(48);
    static void refresh(Callable<JSONObject> query,Consumer<JSONObject> callback){
        io.execute(()->{
            JSONObject result;
            try{result=query.call();}catch(Exception e){result=null;}
            JSONObject data=result;main.post(()->callback.accept(data));
        });
    }
    private static void image(Activity host,ImageView view,String url){
        view.setTag(url);view.setImageDrawable(null);
        if(url.isEmpty())return;
        Bitmap cached=images.get(url);
        if(cached!=null){view.setImageBitmap(cached);return;}
        io.execute(()->{
            try{
                Bitmap bmp;
                if(url.matches("valorant/[a-z0-9-]+[.]png")){
                    try(InputStream in=host.getAssets().open(url)){bmp=BitmapFactory.decodeStream(in);}
                }else if(url.startsWith("https://media.valorant-api.com/playercards/"))bmp=SecureImages.load(url,2);
                else return;
                if(bmp!=null){
                    images.put(url,bmp);
                    main.post(()->{if(url.equals(view.getTag()))view.setImageBitmap(bmp);});
                }
            }catch(Exception ignored){}
        });
    }
    private static String mode(String key){
        switch(key.toLowerCase(Locale.ROOT)){
            case "competitive":return Language.t("Competitivo");
            case "unrated":return Language.t("Sin clasificar");
            case "spikerush":return "Spike Rush";
            case "deathmatch":return "Deathmatch";
            case "hurm":return "Team Deathmatch";
            case "ggteam":return "Escalation";
            case "swiftplay":return "Swiftplay";
            case "onefa":return "Escalation";
            default:return key.isEmpty()?Language.t("En partida"):key;
        }
    }
    static void show(Activity host,JSONObject initial,Source source,Consumer<JSONObject> choose){
        int dp=(int)(host.getResources().getDisplayMetrics().density*8);
        List<JSONObject> rows=new ArrayList<>();
        ListView list=new ListView(host);
        list.setBackground(new Rift(host));
        list.setDividerHeight(1);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return rows.size();}
            public Object getItem(int i){return rows.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                JSONObject f=rows.get(i);
                FrameLayout frame=new FrameLayout(host);
                frame.setLayoutParams(new AbsListView.LayoutParams(-1,dp*8));
                ImageView banner=new ImageView(host);
                banner.setScaleType(ImageView.ScaleType.CENTER_CROP);banner.setAlpha(.24f);
                frame.addView(banner,new FrameLayout.LayoutParams(-1,-1));
                image(host,banner,f.optString("cardImage"));
                LinearLayout row=new LinearLayout(host);
                row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp,0,dp,0);
                ImageView avatar=new ImageView(host);
                avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                avatar.setBackgroundColor(0xff263846);
                row.addView(avatar,dp*6,dp*6);
                image(host,avatar,f.optString("cardIcon"));
                LinearLayout labels=new LinearLayout(host);labels.setOrientation(LinearLayout.VERTICAL);
                labels.setPadding(dp,0,0,0);
                TextView name=Rift.text(host,f.optString("name"),16,Rift.IVORY);
                name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);
                labels.addView(name);
                String status=f.optBoolean("online")?Language.t("En línea"):Language.t("Desconectado");
                if(f.optBoolean("inGame")){
                    status=mode(f.optString("mode"));
                    if(!f.isNull("allyScore") && !f.isNull("enemyScore"))
                        status+="  "+f.optInt("allyScore")+"-"+f.optInt("enemyScore");
                }
                TextView sub=Rift.text(host,status,13,f.optBoolean("online")?0xff67d5b5:0xff9aaab0);
                sub.setSingleLine();sub.setEllipsize(TextUtils.TruncateAt.END);
                labels.addView(sub);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                frame.addView(row,new FrameLayout.LayoutParams(-1,-1));
                return frame;
            }
        };
        list.setAdapter(adapter);
        Consumer<JSONObject> update=data->{
            if(data==null || data.optJSONArray("friends")==null)return;
            JSONArray array=data.optJSONArray("friends");
            List<JSONObject> next=new ArrayList<>();
            for(int i=0;i<array.length();i++)if(array.optJSONObject(i)!=null)next.add(array.optJSONObject(i));
            next.sort((a,b)->{
                int online=Boolean.compare(b.optBoolean("online"),a.optBoolean("online"));
                return online!=0?online:a.optString("name").compareToIgnoreCase(b.optString("name"));
            });
            String before=rows.toString(),after=next.toString();
            if(!before.equals(after)){rows.clear();rows.addAll(next);adapter.notifyDataSetChanged();}
        };
        update.accept(initial);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(Language.t("Invitar a la sala"))
            .setView(list).setNegativeButton(Language.t("Cerrar"),null).create();
        Runnable poll=new Runnable(){
            public void run(){
                if(!dialog.isShowing() || host.isFinishing() || host.isDestroyed())return;
                source.refresh(data->{if(dialog.isShowing()){
                    update.accept(data);main.postDelayed(this,5000);
                }});
            }
        };
        dialog.setOnDismissListener(d->main.removeCallbacks(poll));
        list.setOnItemClickListener((parent,view,position,id)->{
            JSONObject friend=rows.get(position);dialog.dismiss();choose.accept(friend);
        });
        dialog.show();Rift.skin(dialog);
        dialog.getWindow().setLayout(-1,(int)(host.getResources().getDisplayMetrics().heightPixels*.7));
        main.postDelayed(poll,5000);
    }
}
