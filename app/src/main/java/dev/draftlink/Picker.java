package dev.draftlink;

import android.app.*;
import android.graphics.*;
import android.text.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.net.*;
import java.io.*;

final class Picker {
    private static final ExecutorService images=Executors.newFixedThreadPool(3);
    private static final LruCache<Integer,Bitmap> cache=new LruCache<>(72);
    private static String key(String s){
        return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD)
                .replaceAll("[^a-z0-9]","");
    }
    static String name(JSONArray items,int id){
        if(items!=null) for(int i=0;i<items.length();i++){
            JSONObject row=items.optJSONObject(i);
            if(row.optInt("id")==id)return Language.displayName(row);
        }
        return id==0?"Sin elegir":"#"+id;
    }
    static void portrait(ImageView image,int id){
        image.setTag(id);
        if(cache.get(id)==null){
            Bitmap bundled=Rift.icon(image.getContext(),"champion",id);
            if(bundled!=null)cache.put(id,bundled);
        }
        image.setImageBitmap(cache.get(id));
        if(cache.get(id)!=null || id<=0)return;
        images.execute(()->{
            try{
                URL url=new URL("https://raw.communitydragon.org/latest/plugins/rcp-be-lol-game-data/global/default/v1/champion-icons/"+id+".png");
                {
                    Bitmap bitmap=SecureImages.load(url.toString(),1);
                    if(bitmap==null)return;
                    cache.put(id,bitmap);
                    image.post(()->{if(Integer.valueOf(id).equals(image.getTag()))image.setImageBitmap(bitmap);});
                }
            }catch(IOException ignored){}
        });
    }
    static void profile(ImageView image,int id){
        image.setImageResource(android.R.drawable.ic_menu_myplaces);
        image.setTag(id);
        if(id<=0)return;
        images.execute(()->{
            try{
                {
                    Bitmap bitmap=SecureImages.load("https://ddragon.leagueoflegends.com/cdn/16.24.1/img/profileicon/"+id+".png",1);
                    if(bitmap!=null)image.post(()->{if(Integer.valueOf(id).equals(image.getTag()))image.setImageBitmap(bitmap);});
                }
            }catch(IOException ignored){}
        });
    }
    private static final LruCache<String,Bitmap> artCache=new LruCache<>(12);
    static void banner(ImageView image,String name,int id){
        if(!name.matches("[A-Za-z0-9_]+"))return;
        Bitmap cached=artCache.get(name);
        if(cached!=null){image.setImageBitmap(cached);return;}
        image.setImageBitmap(Rift.icon(image.getContext(),"champion",id>=60000?id-60000:id));
        images.execute(()->{
            if(artCache.get(name)==null){
                try{
                    {
                        Bitmap bmp=SecureImages.load("https://ddragon.leagueoflegends.com/cdn/img/champion/splash/"+name+".jpg",2);
                        if(bmp!=null)artCache.put(name,bmp);
                    }
                }catch(IOException ignored){}
            }
            Bitmap bmp=artCache.get(name);
            if(bmp!=null)image.post(()->image.setImageBitmap(bmp));
        });
    }
    private static ArrayList<JSONObject> availableFirst(JSONArray list){
        ArrayList<JSONObject> items=new ArrayList<>();
        for(int i=0;i<list.length();i++)if(list.optJSONObject(i)!=null)items.add(list.optJSONObject(i));
        Collections.sort(items,(a,b)->Boolean.compare(b.optBoolean("available"),a.optBoolean("available")));
        return items;
    }
    static void skins(Activity host,JSONArray list,JSONArray art,int selected,Bridge client,Consumer<JSONObject> equip){
        ScrollView scroll=new ScrollView(host);
        LinearLayout rows=new LinearLayout(host);
        rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(Language.t("Aspectos")).setView(scroll)
            .setNegativeButton(Language.t("Cerrar"),null).create();
        for(JSONObject skin:availableFirst(list)){
            FrameLayout card=new FrameLayout(host);
            int height=(int)(120*host.getResources().getDisplayMetrics().density);
            ImageView image=new ImageView(host);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            boolean available=skin.optBoolean("available",true);
            boolean active=skin.optInt("id")==selected;
            JSONArray variants=skin.optJSONArray("chromas");
            for(int j=0;!active && variants!=null && j<variants.length();j++)
                active=variants.optJSONObject(j).optInt("id")==selected;
            if(!available)image.setAlpha(.38f);
            card.addView(image,-1,height);
            String name=skin.optString("name");
            for(int k=0;art!=null && k<art.length();k++){
                JSONObject entry=art.optJSONObject(k);
                if(entry.optInt("id")==skin.optInt("id")){
                    name=Language.displayName(entry);
                    banner(image,entry.optString("art"),skin.optInt("id")/1000);break;
                }
            }
            TextView title=Rift.text(host,(available?"":"🔒  ")+name+
                (variants!=null && variants.length()>0?" · "+Language.t("Chromas"):"")+
                (active?"  ✓":""),16,Rift.IVORY);
            title.setPadding(16,12,16,12);title.setBackgroundColor(0xcc04111c);
            card.addView(title,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            rows.addView(card,-1,height);
            if(available)card.setOnClickListener(v->{
                dialog.dismiss();
                if(!isSelected(skin,selected))equip.accept(skin);
                if(variants!=null && variants.length()>0)
                    chromas(host,variants,skin,true,isSelected(skin,selected)?selected:skin.optInt("id"),
                        skin.optInt("id")/1000,client,equip);
            });
        }
        dialog.show();Rift.skin(dialog);
        dialog.getWindow().setLayout(-1,(int)(host.getResources().getDisplayMetrics().heightPixels*.72));
    }
    private static boolean isSelected(JSONObject skin,int selected){
        if(skin.optInt("id")==selected)return true;
        JSONArray variants=skin.optJSONArray("chromas");
        for(int i=0;variants!=null && i<variants.length();i++)
            if(variants.optJSONObject(i).optInt("id")==selected)return true;
        return false;
    }
    static boolean equippedChromas(Activity host,JSONArray skins,int selected,Bridge client,Consumer<JSONObject> equip){
        for(JSONObject skin:availableFirst(skins)){
            JSONArray variants=skin.optJSONArray("chromas");
            if(skin.optBoolean("available",true) && isSelected(skin,selected) && variants!=null && variants.length()>0){
                chromas(host,variants,skin,true,selected,skin.optInt("id")/1000,client,equip);
                return true;
            }
        }
        return false;
    }
    private static final LruCache<Integer,Bitmap> chromaCache=new LruCache<>(32);
    static void equippedIcon(ImageView image,JSONArray art,int champion,int base,int selected,boolean chroma,Bridge client){
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageBitmap(Rift.icon(image.getContext(),"champion",champion));
        if(chroma && selected>0 && base>0 && selected!=base){
            chromaImage(image,null,champion,selected,client);return;
        }
        for(int i=0;art!=null && i<art.length();i++){
            JSONObject entry=art.optJSONObject(i);
            if(entry!=null && entry.optInt("id")==base){banner(image,entry.optString("art"),champion);return;}
        }
    }
    private static void chromaImage(ImageView image,TextView placeholder,int champion,int id,Bridge client){
        image.setTag(id);
        Bitmap cached=chromaCache.get(id);
        if(cached!=null){image.setImageBitmap(cached);if(placeholder!=null)placeholder.setVisibility(View.GONE);return;}
        images.execute(()->{
            try{
                Bitmap bitmap=null;
                try{
                    bitmap=SecureImages.load("https://raw.communitydragon.org/16.22/plugins/rcp-be-lol-game-data/global/default/v1/champion-chroma-images/"+champion+"/"+id+".png",1);
                }catch(IOException ignored){}
                if(bitmap==null && client!=null){
                    String encoded=client.send("chromaImage",id,null).optString("image");
                    byte[] data=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT);
                    bitmap=BitmapFactory.decodeByteArray(data,0,data.length);
                }
                if(bitmap!=null){
                    chromaCache.put(id,bitmap);
                    Bitmap loaded=bitmap;
                    image.post(()->{
                        if(Integer.valueOf(id).equals(image.getTag())){
                            image.setImageBitmap(loaded);if(placeholder!=null)placeholder.setVisibility(View.GONE);
                        }
                    });
                }
            }catch(Exception ignored){}
        });
    }
    private static void chromas(Activity host,JSONArray list,JSONObject skin,boolean skinAvailable,int selected,int champion,
                                Bridge client,Consumer<JSONObject> equip){
        int height=(int)(135*host.getResources().getDisplayMetrics().density);
        LinearLayout rows=new LinearLayout(host);
        rows.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(host);scroll.addView(rows);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(Language.t("Chromas")).setView(scroll)
            .setNegativeButton(Language.t("Cerrar"),null).create();
        if(skinAvailable){
            Button base=new Button(host);
            Rift.buttonStyle(base,selected==skin.optInt("id"));
            base.setText(Language.t("Aspecto base")+(selected==skin.optInt("id")?" ✓":""));
            rows.addView(base,-1,-2);
            base.setOnClickListener(v->{dialog.dismiss();if(selected!=skin.optInt("id"))equip.accept(skin);});
        }
        LinearLayout row=null;
        int index=0;
        for(JSONObject chroma:availableFirst(list)){
            if(index++%2==0){
                row=new LinearLayout(host);rows.addView(row,-1,-2);
            }
            boolean available=skinAvailable && chroma.optBoolean("available");
            FrameLayout card=new FrameLayout(host);
            LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,height,1);
            cell.setMargins(4,4,4,4);row.addView(card,cell);
            ImageView image=new ImageView(host);
            image.setBackgroundColor(Rift.INK);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if(!available)image.setAlpha(.45f);
            TextView placeholder=Rift.text(host,Language.t("Imagen no disponible"),12,Rift.IVORY);
            placeholder.setGravity(Gravity.CENTER);
            card.addView(image,-1,-1);
            card.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
            int id=chroma.optInt("id");
            chromaImage(image,placeholder,champion,id,client);
            TextView label=Rift.text(host,(available?"":"🔒  ")+chroma.optString("name")+(id==selected?"  ✓":""),13,Rift.IVORY);
            label.setPadding(8,6,8,6);label.setBackgroundColor(0xdd04111c);
            card.addView(label,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            if(available)card.setOnClickListener(v->{dialog.dismiss();if(id!=selected)equip.accept(chroma);});
        }
        if(index%2!=0 && row!=null)row.addView(new View(host),new LinearLayout.LayoutParams(0,1,1));
        dialog.show();Rift.skin(dialog);
    }
    static void show(Activity a,String title,JSONArray items,boolean portraits,Consumer<JSONObject> choose){
        show(a,title,items,portraits,false,choose);
    }
    static void show(Activity a,String title,JSONArray items,boolean portraits,boolean allowLocked,Consumer<JSONObject> choose){
        show(a,title,items,portraits,allowLocked,choose,null);
    }
    static void show(Activity a,String title,JSONArray items,boolean portraits,boolean allowLocked,Consumer<JSONObject> choose,Runnable create){
        show(a,title,items,portraits,allowLocked,choose,create,null);
    }
    static AlertDialog showChampions(Activity a,String title,JSONArray items,JSONObject favorites,boolean allowLocked,Consumer<JSONObject> choose){
        return show(a,title,items,true,allowLocked,choose,null,favorites);
    }
    private static AlertDialog show(Activity a,String title,JSONArray items,boolean portraits,boolean allowLocked,
                             Consumer<JSONObject> choose,Runnable create,JSONObject favorites){
        int unit=(int)(a.getResources().getDisplayMetrics().density*8);
        LinearLayout root=new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(unit*2,unit,unit*2,unit);
        EditText search=new EditText(a);
        search.setHint(Language.t("Buscar por nombre"));
        search.setSingleLine();
        root.addView(search);
        root.setBackground(new Rift(a));
        search.setTextColor(Rift.IVORY);
        search.setHintTextColor(0xff9aaab0);
        boolean friends=title.startsWith("Invitar"), spells=title.contains("hechizo");
        String[] roleKeys={"","TOP","JUNGLE","MIDDLE","BOTTOM","UTILITY"};
        String[] roleLabels={"Todos","Superior","Jungla","Central","Inferior","Apoyo"};
        int[] role={0};
        JSONObject roleData=new JSONObject();
        if(portraits){
            // Position data is a bundled snapshot of Meraki Analytics championrates.
            try(InputStream in=a.getAssets().open("champion-roles.json")){
                java.util.Scanner scanner=new java.util.Scanner(in,"UTF-8").useDelimiter("\\A");
                roleData=new JSONObject(scanner.next());
            }catch(Exception ignored){}
        }
        final JSONObject positions=roleData;
        GridView list=new GridView(a);
        boolean tiles=portraits||spells;
        if(spells)search.setVisibility(View.GONE);
        list.setNumColumns(tiles?3:1);
        list.setHorizontalSpacing(unit);
        list.setVerticalSpacing(unit);
        list.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        int[] page={0};
        boolean shortScreen=a.getResources().getConfiguration().screenHeightDp<650;
        int pageSize=tiles?(shortScreen?6:9):(shortScreen?3:5);
        int screenHeight=a.getResources().getDisplayMetrics().heightPixels;
        list.setVerticalScrollBarEnabled(portraits);
        root.addView(list,new LinearLayout.LayoutParams(-1,portraits
            ?Math.max(unit*10,Math.min(unit*55,screenHeight-unit*29))
            :unit*(shortScreen?30:44)));
        LinearLayout navigation=new LinearLayout(a);
        TextView previous=Rift.text(a,"‹",20,Rift.GOLD),next=Rift.text(a,"›",20,Rift.GOLD);
        TextView pageLabel=Rift.text(a,"",14,Rift.IVORY);
        for(TextView t:new TextView[]{previous,pageLabel,next}){
            t.setGravity(Gravity.CENTER);navigation.addView(t,new LinearLayout.LayoutParams(0,unit*5,1));
        }
        previous.setContentDescription(Language.t("Volver"));next.setContentDescription(Language.t("Siguiente"));
        root.addView(navigation);
        List<JSONObject> rows=new ArrayList<>();
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return portraits?rows.size():Math.min(pageSize,Math.max(0,rows.size()-page[0]*pageSize));}
            public Object getItem(int i){return rows.get((portraits?0:page[0]*pageSize)+i);}
            public long getItemId(int i){return i;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int i){return allowLocked || ((JSONObject)getItem(i)).optBoolean("available",true);}
            public View getView(int i,View old,ViewGroup parent){
                LinearLayout row=(LinearLayout)old;
                if(row==null){
                    row=new LinearLayout(a);
                    row.setGravity(tiles?Gravity.CENTER:Gravity.CENTER_VERTICAL);
                    row.setOrientation(tiles?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
                    row.setBackgroundColor(0xff09202d);
                    row.setPadding(0,unit,0,unit);
                    ImageView icon=new ImageView(a);
                    if(portraits){
                        FrameLayout frame=new FrameLayout(a);
                        frame.setClipChildren(false);
                        frame.addView(icon,new FrameLayout.LayoutParams(-1,-1));
                        TextView star=new TextView(a);
                        star.setText("★");star.setTextColor(0xff352407);star.setTextSize(13);
                        star.setGravity(Gravity.CENTER);
                        android.graphics.drawable.GradientDrawable badge=new android.graphics.drawable.GradientDrawable();
                        badge.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                        badge.setColor(0xffe6bd58);badge.setStroke(1,0xff806223);
                        star.setBackground(badge);star.setContentDescription(Language.t("Favorito"));
                        frame.addView(star,new FrameLayout.LayoutParams(unit*3,unit*3,Gravity.TOP|Gravity.RIGHT));
                        row.addView(frame,unit*8,unit*8);
                    }else row.addView(icon,unit*(tiles?8:5),unit*(tiles?8:5));
                    if(!portraits && !friends && !spells)icon.setVisibility(View.GONE);
                    TextView text=new TextView(a);
                    text.setPadding(tiles?0:unit,unit,0,0);
                    text.setTextColor(Rift.IVORY);text.setSingleLine(!friends);text.setEllipsize(TextUtils.TruncateAt.END);
                    text.setTextSize(tiles?13:16);
                    row.addView(text);
                }
                JSONObject item=(JSONObject)getItem(i);
                if(portraits){
                    FrameLayout frame=(FrameLayout)row.getChildAt(0);
                    portrait((ImageView)frame.getChildAt(0),item.optInt("id")%60000);
                    frame.getChildAt(1).setVisibility(ChampionFavorites.contains(favorites,item.optInt("id"),roleKeys[role[0]])?View.VISIBLE:View.GONE);
                }
                boolean owned=item.optBoolean("owned",true);
                row.setAlpha(allowLocked || item.optBoolean("available",true)?1f:.45f);
                if(friends)profile((ImageView)row.getChildAt(0),item.optInt("icon"));
                if(spells)((ImageView)row.getChildAt(0)).setImageBitmap(Rift.icon(a,"summoner",item.optInt("id")));
                ((TextView)row.getChildAt(1)).setText((!owned?"🔒 ":"")+item.optString("name")+(friends?"  ·  "+Language.t(item.optBoolean("online")?"En línea":"Desconectado")+(item.optString("folder").isEmpty()?"":" / "+item.optString("folder")):""));
                return row;
            }
        };
        list.setAdapter(adapter);
        AlertDialog.Builder builder=new AlertDialog.Builder(a).setTitle(Language.t(title)).setView(root)
            .setNegativeButton(Language.t("Cerrar"),null);
        if(create!=null)builder.setPositiveButton(Language.t("Crear página de runas"),(d,i)->create.run());
        AlertDialog dialog=builder.create();
        list.setOnItemClickListener((v,row,i,id)->{dialog.dismiss();choose.accept((JSONObject)adapter.getItem(i));});
        Runnable refreshPage=()->{
            int pages=Math.max(1,(rows.size()+pageSize-1)/pageSize);
            page[0]=Math.max(0,Math.min(page[0],pages-1));
            navigation.setVisibility(!portraits && pages>1?View.VISIBLE:View.GONE);
            pageLabel.setText((page[0]+1)+" / "+pages);
            previous.setEnabled(page[0]>0);next.setEnabled(page[0]+1<pages);
            adapter.notifyDataSetChanged();list.setSelection(0);
        };
        previous.setOnClickListener(v->{page[0]--;refreshPage.run();});
        next.setOnClickListener(v->{page[0]++;refreshPage.run();});
        Runnable filter=()->{
            String query=key(search.getText().toString());
            rows.clear();
            for(int i=0;i<items.length();i++){
                JSONObject item=items.optJSONObject(i);
                JSONArray lanes=positions.optJSONArray(String.valueOf(item.optInt("id")%60000));
                boolean matches=ChampionFavorites.matches(favorites,item.optInt("id"),roleKeys[role[0]],lanes);
                if(matches && key(item.optString("name")).contains(query))rows.add(item);
            }
            if(portraits)Collections.sort(rows,(x,y)->Boolean.compare(
                ChampionFavorites.contains(favorites,y.optInt("id"),roleKeys[role[0]]),
                ChampionFavorites.contains(favorites,x.optInt("id"),roleKeys[role[0]])));
            page[0]=0;refreshPage.run();
        };
        if(portraits){
            LinearLayout buttons=new LinearLayout(a);
            TextView[] tabs=new TextView[roleKeys.length];
            Runnable highlight=()->{
                for(int j=0;j<tabs.length;j++)Rift.buttonStyle(tabs[j],j==role[0]);
            };
            for(int j=0;j<tabs.length;j++){
                final int index=j;
                TextView tab=Rift.text(a,Language.t(roleLabels[j]),10,Rift.IVORY);
                tab.setGravity(Gravity.CENTER);tab.setSingleLine();
                tabs[j]=tab;buttons.addView(tab,new LinearLayout.LayoutParams(0,unit*5,1));
                tab.setOnClickListener(v->{role[0]=index;highlight.run();filter.run();});
            }
            highlight.run();
            root.addView(buttons,0);
        }
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){
                filter.run();
            }
        });
        search.setText(Language.t(""));
        dialog.show();
        Rift.skin(dialog);
        dialog.getWindow().setLayout(-1,-2);
        if(tiles)dialog.getWindow().setGravity(Gravity.BOTTOM);
        return dialog;
    }
}
