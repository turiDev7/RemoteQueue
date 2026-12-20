package dev.draftlink;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.RemoteViews;

/** Small position icons for RemoteViews, where custom Views cannot be used. */
final class WidgetRoleIcons {
    private static final String[] FILES={"Top","Jungle","Mid","Bot","Support"};
    private static final Bitmap[][] CACHE=new Bitmap[6][2];

    static int index(String role){return LeagueRolePreferences.index(role);}

    private static synchronized Bitmap bitmap(Context c,int role,boolean primary){
        if(role<0 || role>=6)return null;
        int variant=primary?0:1;
        if(CACHE[role][variant]!=null)return CACHE[role][variant];
        int color=primary?0xff89e4cf:0xffe6c681;
        Bitmap out=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        if(role<FILES.length){
            try(java.io.InputStream in=c.getAssets().open("roles/"+FILES[role]+".png")){
                Bitmap source=BitmapFactory.decodeStream(in);
                if(source==null)return null;
                paint.setColorFilter(new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN));
                canvas.drawBitmap(source,null,new Rect(2,2,46,46),paint);
            }catch(java.io.IOException e){return null;}
        }else{
            paint.setColor(color);
            Path star=new Path();
            for(int i=0;i<10;i++){
                double angle=Math.PI*i/5-Math.PI/2;
                float radius=i%2==0?19:8;
                float x=24+(float)Math.cos(angle)*radius,y=24+(float)Math.sin(angle)*radius;
                if(i==0)star.moveTo(x,y);else star.lineTo(x,y);
            }
            star.close();canvas.drawPath(star,paint);
        }
        CACHE[role][variant]=out;
        return out;
    }

    static void render(Context c,RemoteViews view,int id,String role,boolean primary){
        int index=index(role);
        Bitmap icon=bitmap(c,index,primary);
        view.setViewVisibility(id,icon==null?View.GONE:View.VISIBLE);
        if(icon!=null){
            view.setImageViewBitmap(id,icon);
            view.setContentDescription(id,Language.t(primary?"Posición principal":"Posición secundaria")+
                " · "+WidgetLobby.role(role));
        }
    }
    private WidgetRoleIcons(){}
}
