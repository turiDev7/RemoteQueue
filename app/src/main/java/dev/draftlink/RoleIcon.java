package dev.draftlink;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.InputStream;
import java.io.IOException;

final class RoleIcon extends View {
    private final int role;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean selected;
    private final boolean priority;
    private static final String[] files={"Top","Jungle","Mid","Bot","Support"};
    private static final Bitmap[] icons=new Bitmap[files.length];
    private Bitmap icon;

    RoleIcon(Context context,int role,boolean selected){
        this(context,role,selected,false);
    }
    RoleIcon(Context context,int role,boolean selected,boolean priority){
        super(context);
        this.role=role;
        this.selected=selected;
        this.priority=priority;
        if(role>=0 && role<files.length){
            if(icons[role]==null){
                try(InputStream in=context.getAssets().open("roles/"+files[role]+".png")){
                    icons[role]=BitmapFactory.decodeStream(in);
                }catch(IOException ignored){}
            }
            icon=icons[role];
        }
    }
    private void shape(Canvas c,int... xy){
        Path p=new Path();p.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
        p.close();c.drawPath(p,paint);
    }
    protected void onDraw(Canvas c){
        super.onDraw(c);
        float size=Math.min(getWidth(),getHeight());
        c.save();c.translate((getWidth()-size)/2,(getHeight()-size)/2);
        c.scale(size/48,size/48);
        if(role<0){
            paint.setColor(Rift.GOLD);paint.setTextSize(25);paint.setTextAlign(Paint.Align.CENTER);
            c.drawText("?",24,33,paint);c.restore();return;
        }
        if(priority){
            paint.setColor(Rift.BLUE);
            shape(c,36,1,42,7,36,13,30,7);
            paint.setColor(Rift.INK);
            shape(c,36,4,39,7,36,10,33,7);
        }
        if(selected){
            paint.setColor(Rift.GOLD);
            c.drawRect(15,46,33,48,paint);
        }
        if(icon!=null){
            paint.setColor(Color.WHITE);
            paint.setFilterBitmap(true);
            if(selected)paint.setColorFilter(new PorterDuffColorFilter(Rift.BLUE,PorterDuff.Mode.SRC_IN));
            c.drawBitmap(icon,null,new RectF(6,6,42,42),paint);
            paint.setColorFilter(null);
            c.restore();return;
        }
        c.translate(5,11);c.scale(1.18f,1.18f);
        paint.setColor(selected?Rift.BLUE:0xffc7bca4);
        switch(role){
            case 0:
                shape(c,4,4,28,4,23,9,9,9,9,23,4,28);
                shape(c,28,10,28,28,10,28,15,23,23,23,23,15);
                shape(c,13,13,20,13,13,20);
                break;
            case 1:
                shape(c,16,29,8,21,3,7,10,12,15,22);
                shape(c,17,28,16,13,24,3,23,17);
                shape(c,20,27,24,18,30,12,27,23);
                break;
            case 2:
                shape(c,4,4,21,4,16,9,9,9,9,16,4,21);
                shape(c,28,11,28,28,11,28,16,23,23,23,23,16);
                shape(c,24,3,30,3,8,29,2,29);
                break;
            case 3:
                shape(c,4,4,22,4,17,9,9,9,9,17,4,22);
                shape(c,28,4,28,28,4,28,9,23,23,23,23,9);
                shape(c,12,12,20,12,20,20,12,20);
                break;
            case 4:
                shape(c,16,3,20,9,16,14,12,9);
                shape(c,2,8,11,12,14,19,8,17);
                shape(c,30,8,21,12,18,19,24,17);
                shape(c,16,14,20,21,16,30,12,21);
                break;
            default:
                shape(c,13,3,19,3,18,12,25,6,29,11,21,16,30,20,27,25,18,20,19,29,13,29,14,20,5,25,2,20,11,16,3,11,7,6,14,12);
        }
        c.restore();
    }
}
