package dev.draftlink;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.BooleanSupplier;

/** Compact notification and sound controls shared by both games. */
final class AlertControls extends LinearLayout {
    private final BooleanSupplier notifications;
    private final ImageView bell,speaker;
    private final TextView label;
    private final boolean valorant;
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    AlertControls(Context c,boolean valorant,BooleanSupplier notifications,Runnable toggle,Runnable sound,Runnable settings){
        super(c);
        this.valorant=valorant;this.notifications=notifications;
        setGravity(Gravity.CENTER);setOrientation(HORIZONTAL);
        LinearLayout notice=new LinearLayout(c);notice.setGravity(Gravity.CENTER);
        notice.setPadding(dp(9),0,dp(9),0);
        bell=new ImageView(c);notice.addView(bell,dp(20),dp(20));
        label=new TextView(c);label.setTextSize(13);label.setPadding(dp(5),0,0,0);
        notice.addView(label);
        notice.setOnClickListener(v->{toggle.run();refresh();});
        if(settings!=null)notice.setOnLongClickListener(v->{settings.run();return true;});
        addView(notice,-2,dp(36));
        speaker=new ImageView(c);
        LinearLayout soundButton=new LinearLayout(c);soundButton.setGravity(Gravity.CENTER);
        soundButton.addView(speaker,dp(21),dp(21));
        LayoutParams p=new LayoutParams(dp(40),dp(36));p.setMarginStart(dp(6));
        addView(soundButton,p);
        soundButton.setOnClickListener(v->{sound.run();refresh();});
        speaker.setTag(soundButton);bell.setTag(notice);
        refresh();
    }
    void refresh(){
        boolean on=notifications.getAsBoolean(),audio=MatchSound.enabled(getContext());
        int active=valorant?ValorantStyle.WHITE:Rift.GOLD,muted=0xff9aaeb8;
        bell.setImageResource(on?R.drawable.notification_on:R.drawable.notification_off);
        bell.setImageTintList(ColorStateList.valueOf(on?active:muted));
        label.setText(Language.t("Notificaciones")+(on?" ✓":" ×"));
        label.setTextColor(on?active:muted);
        View notice=(View)bell.getTag();
        notice.setContentDescription(Language.t("Notificaciones")+" · "+Language.t(on?"Activados":"Desactivados"));
        notice.setSelected(on);
        speaker.setImageResource(audio?R.drawable.widget_sound_on:R.drawable.widget_sound_off);
        speaker.setImageTintList(ColorStateList.valueOf(audio?active:muted));
        View soundButton=(View)speaker.getTag();
        soundButton.setContentDescription(Language.t(audio?"Silenciar sonido":"Activar sonido"));
        soundButton.setSelected(audio);
        if(valorant){
            notice.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,on?ValorantStyle.RED:ValorantStyle.LINE,dp(8)));
            soundButton.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,ValorantStyle.LINE,dp(8)));
        }else{
            notice.setBackground(ConnectionStyle.background(getContext(),false));
            soundButton.setBackground(ConnectionStyle.background(getContext(),false));
        }
    }
    static void toggleSound(Context c){
        MatchSound.setEnabled(c,!MatchSound.enabled(c));
        ConnectionWidget.updateAll(c);
    }
}
