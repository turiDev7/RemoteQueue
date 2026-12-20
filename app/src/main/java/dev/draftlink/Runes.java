package dev.draftlink;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

final class Runes {
    private final Activity host;
    private final JSONArray trees,perks;
    private JSONObject page;
    private final JSONArray pages;
    private final Runnable create;
    private TextView pageSelector;
    private boolean dirty;
    private JSONObject main,sub;
    private final int[] primary=new int[4],secondary=new int[3],shards=new int[3];
    private int last=-1;
    private final LinearLayout body;
    private final TextView hint;
    private final Dialog dialog;
    private final BiConsumer<JSONObject,JSONObject> save;
    private final int[] order={8000,8100,8200,8400,8300};

    Runes(Activity host,JSONObject data,JSONObject page,Consumer<JSONObject> save){
        this(host,data,page,null,null,(p,b)->save.accept(b));
    }
    Runes(Activity host,JSONObject data,JSONObject page,JSONArray pages,Runnable create,BiConsumer<JSONObject,JSONObject> save){
        this.host=host;this.pages=pages;this.create=create;this.save=save;
        trees=data.optJSONArray("styles");perks=data.optJSONArray("perks");
        loadPage(page);
        dialog=new Dialog(host,android.R.style.Theme_Material_NoActionBar);
        LinearLayout root=column();
        root.setBackground(new Rift(host));
        root.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft()+dp(8),in.getSystemWindowInsetTop()+dp(8),
                in.getSystemWindowInsetRight()+dp(8),in.getSystemWindowInsetBottom()+dp(8));return in;
        });
        LinearLayout head=row();
        TextView back=Rift.text(host," ‹ ",30,Rift.GOLD);
        back.setOnClickListener(v->dialog.dismiss());
        head.addView(back,dp(44),dp(48));
        pageSelector=Rift.text(host,page.optString("name")+(pages==null?"":"  ▾"),18,Rift.IVORY);
        pageSelector.setGravity(Gravity.CENTER_VERTICAL);
        if(pages!=null)pageSelector.setOnClickListener(v->choosePage());
        head.addView(pageSelector,weight());
        TextView apply=Rift.text(host,Language.t("GUARDAR"),14,Rift.GOLD);
        apply.setGravity(Gravity.CENTER);Rift.buttonStyle(apply,true);
        apply.setOnClickListener(v->commit());
        head.addView(apply,dp(100),dp(44));
        root.addView(head);
        hint=Rift.text(host,Language.t("Elige cuatro runas principales y dos secundarias de filas distintas."),14,Rift.IVORY);
        hint.setGravity(Gravity.CENTER);hint.setMinHeight(dp(54));root.addView(hint);
        ScrollView scroll=new ScrollView(host);body=column();scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        dialog.setContentView(root);dialog.show();
        body.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{
            if(r-l!=or-ol && r>l)body.post(this::draw);
        });
    }
    void onClosed(Runnable callback){dialog.setOnDismissListener(d->callback.run());}
    private void loadPage(JSONObject page){
        this.page=page;dirty=false;last=-1;
        java.util.Arrays.fill(secondary,0);
        main=find(page.optInt("primaryStyleId"));sub=find(page.optInt("subStyleId"));
        if(main==null)main=trees.optJSONObject(0);
        if(sub==null || sub==main)sub=trees.optJSONObject(main==trees.optJSONObject(0)?1:0);
        JSONArray old=page.optJSONArray("selectedPerkIds");
        if(old==null)old=new JSONArray();
        for(int i=0;i<4;i++)primary[i]=valid(main,i,old.optInt(i));
        for(int i=0;i<3;i++){
            shards[i]=valid(main,i+4,old.optInt(6+i));
            for(int j=4;j<=5;j++)if(contains(slot(sub,i+1),old.optInt(j))){
                secondary[i]=old.optInt(j);last=i;
            }
        }
    }
    private void choosePage(){
        JSONArray editable=new JSONArray();
        for(int i=0;i<pages.length();i++){
            JSONObject p=pages.optJSONObject(i);
            if(p!=null && p.optBoolean("editable"))editable.put(p);
        }
        Picker.show(host,"Editar página",editable,false,false,p->{
            if(p.optInt("id")==page.optInt("id"))return;
            Runnable change=()->{
                loadPage(p);pageSelector.setText(p.optString("name")+"  ▾");
                hint.setText(Language.t("Elige cuatro runas principales y dos secundarias de filas distintas."));
                draw();
            };
            discardIfNeeded(change);
        },create==null?null:()->discardIfNeeded(()->{dialog.dismiss();create.run();}));
    }
    private void discardIfNeeded(Runnable next){
        if(!dirty){next.run();return;}
        new AlertDialog.Builder(host).setTitle(Language.t("Cambiar página"))
            .setMessage(Language.t("¿Descartar los cambios sin guardar?"))
            .setNegativeButton(Language.t("Cancelar"),null)
            .setPositiveButton(Language.t("Descartar"),(d,w)->next.run()).show();
    }
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private JSONObject find(int id){
        for(int i=0;i<trees.length();i++)if(trees.optJSONObject(i).optInt("id")==id)return trees.optJSONObject(i);
        return null;
    }
    private JSONArray slot(JSONObject tree,int i){return tree.optJSONArray("slots").optJSONArray(i);}
    private boolean contains(JSONArray ids,int id){
        for(int i=0;i<ids.length();i++)if(ids.optInt(i)==id)return true;
        return false;
    }
    private int valid(JSONObject tree,int i,int id){
        JSONArray ids=slot(tree,i);return contains(ids,id)?id:ids.optInt(0);
    }
    private LinearLayout column(){LinearLayout b=new LinearLayout(host);b.setOrientation(LinearLayout.VERTICAL);return b;}
    private LinearLayout row(){LinearLayout b=new LinearLayout(host);b.setGravity(Gravity.CENTER);return b;}
    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
    private void label(LinearLayout box,String title,int color){
        TextView text=Rift.text(host,title,14,color);text.setGravity(Gravity.CENTER);
        text.setPadding(0,dp(12),0,dp(6));box.addView(text,-1,-2);
    }
    private void orb(LinearLayout line,int id,boolean active,int tint,String name,int size,Runnable choose){
        FrameLayout cell=new FrameLayout(host);
        ImageView icon=Rift.image(host,"rune",id);
        GradientDrawable ring=Rift.frame(0xff08101c,active?tint:0xff675840,dp(active?2:1));
        ring.setShape(GradientDrawable.OVAL);icon.setBackground(ring);
        icon.setPadding(dp(3),dp(3),dp(3),dp(3));
        if(!active){
            ColorMatrix grey=new ColorMatrix();grey.setSaturation(0);
            icon.setColorFilter(new ColorMatrixColorFilter(grey));icon.setImageAlpha(155);
        }
        cell.addView(icon,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
        cell.setContentDescription(name);cell.setTooltipText(name);cell.setSelected(active);
        cell.setOnClickListener(v->{choose.run();dirty=true;hint.setText(name);draw();});
        line.addView(cell,new LinearLayout.LayoutParams(0,Math.max(size+dp(8),dp(46)),1));
    }
    private void branch(LinearLayout box,boolean first,int width){
        JSONObject tree=first?main:sub;
        int tint=first?Rift.GOLD:Rift.BLUE;
        label(box,Language.displayName(tree).toUpperCase(java.util.Locale.ROOT),tint);
        LinearLayout bar=row();box.addView(bar);
        for(int id:order){
            JSONObject t=find(id);
            if(t==null || (!first && t==main))continue;
            orb(bar,id,t==tree,tint,Language.displayName(t),Math.min(dp(47),width/5-dp(2)),()->{
                if(t==tree)return;
                if(first){
                    if(sub==t){sub=main;java.util.Arrays.fill(secondary,0);last=-1;}
                    main=t;
                    for(int i=0;i<4;i++)primary[i]=slot(main,i).optInt(0);
                }else{sub=t;java.util.Arrays.fill(secondary,0);last=-1;}
            });
        }
        if(first)label(box,Language.t("Clave"),Rift.GOLD);
        for(int i=first?0:1;i<4;i++)choices(box,first?0:1,i,width);
        if(!first){
            label(box,Language.t("Fragmentos"),Rift.GOLD);
            for(int i=4;i<7;i++)choices(box,2,i,width);
        }
    }
    private void choices(LinearLayout box,int kind,int index,int width){
        JSONArray ids=slot(kind==1?sub:main,index);
        int[] values=kind==0?primary:kind==1?secondary:shards;
        int pos=kind==0?index:kind==1?index-1:index-4;
        LinearLayout line=row();box.addView(line);
        for(int i=0;i<ids.length();i++){
            int id=ids.optInt(i);
            int size=Math.min(dp(index==0?64:kind==2?38:50),width/ids.length()-dp(4));
            orb(line,id,values[pos]==id,kind==1?Rift.BLUE:Rift.GOLD,Picker.name(perks,id),size,()->{
                if(kind==1){
                    if(values[pos]==0 && count()==2)
                        for(int k=0;k<3;k++)if(k!=last && k!=pos)values[k]=0;
                    last=pos;
                }
                values[pos]=id;
            });
        }
        View rule=new View(host);rule.setBackgroundColor(0x554f4634);box.addView(rule,-1,dp(1));
    }
    private int count(){int n=0;for(int x:secondary)if(x>0)n++;return n;}
    private void draw(){
        body.removeAllViews();
        int width=body.getWidth();
        boolean split=width>=dp(336);
        LinearLayout wrap=split?row():column();
        wrap.setGravity(Gravity.TOP);body.addView(wrap);
        for(boolean first:new boolean[]{true,false}){
            LinearLayout b=column();
            if(split)wrap.addView(b,weight());else wrap.addView(b,-1,-2);
            if(split)b.setPadding(dp(3),0,dp(3),0);
            branch(b,first,split?width/2-dp(6):Math.max(width,dp(240)));
        }
    }
    private void commit(){
        if(count()!=2){hint.setText(Language.t("Elige dos runas secundarias de filas distintas."));return;}
        try{
            JSONArray ids=new JSONArray();
            for(int id:primary)ids.put(id);
            for(int id:secondary)if(id>0)ids.put(id);
            for(int id:shards)ids.put(id);
            JSONObject build=new JSONObject().put("primaryStyleId",main.getInt("id"))
                .put("subStyleId",sub.getInt("id")).put("selectedPerkIds",ids);
            dialog.dismiss();save.accept(page,build);
        }catch(JSONException ex){hint.setText(Language.t("Revisa la página seleccionada."));}
    }
}
