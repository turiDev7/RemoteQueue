package dev.draftlink;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.text.*;
import android.text.style.ReplacementSpan;
import android.widget.TextView;

final class ChatBadge {
    static String countLabel(int count){return count<=0?"":count>=9?"9+":String.valueOf(count);}
    static void bind(TextView view,String title,int count){
        if(view==null)return;
        String label=Language.t(title),badge=countLabel(count);
        Drawable icon=view.getContext().getDrawable(R.drawable.ic_chat);
        int size=Math.round(16*view.getResources().getDisplayMetrics().density);
        if(icon!=null){icon=icon.mutate();icon.setTint(view.getCurrentTextColor());icon.setBounds(0,0,size,size);}
        view.setCompoundDrawables(icon,null,null,null);
        view.setCompoundDrawablePadding(Math.round(5*view.getResources().getDisplayMetrics().density));
        if(badge.isEmpty())view.setText(label);
        else{
            SpannableString text=new SpannableString(label+"  \uFFFC");
            text.setSpan(new Pill(badge,view.getResources().getDisplayMetrics().density),text.length()-1,text.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            view.setText(text);
        }
        view.setContentDescription(label+(count>0?" · "+count+" "+Language.t("mensajes sin leer"):""));
    }
    private static final class Pill extends ReplacementSpan {
        private final String label;
        private final float density;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Pill(String label,float density){this.label=label;this.density=density;}
        private float width(){return Math.max(17*density,paint.measureText(label)+8*density);}
        private void style(Paint source){paint.set(source);paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextSize(10*density);paint.setAntiAlias(true);}
        @Override public int getSize(Paint source,CharSequence text,int start,int end,Paint.FontMetricsInt fm){
            style(source);return (int)Math.ceil(width());
        }
        @Override public void draw(Canvas canvas,CharSequence text,int start,int end,float x,int top,int y,int bottom,Paint source){
            style(source);float w=width(),center=y+(paint.ascent()+paint.descent())/2;
            paint.setColor(0xffe6c681);
            canvas.drawRoundRect(x,center-8*density,x+w,center+8*density,8*density,8*density,paint);
            paint.setColor(0xff101820);paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(label,x+w/2,y,paint);
        }
    }
}
