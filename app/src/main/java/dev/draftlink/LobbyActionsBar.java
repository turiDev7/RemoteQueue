package dev.draftlink;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Compact actions below the header, outside the scrolling lobby roster. */
final class LobbyActionsBar extends LinearLayout {
    private final TextView[] labels=new TextView[3];
    private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
    LobbyActionsBar(Context context,Runnable changeGame,Runnable updates,Runnable disconnect){
        super(context);
        setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(8),0,dp(8),0);setMinimumHeight(dp(44));
        String[] names={"Cambiar juego","Buscar actualizaciones","Desconectar app"};
        Runnable[] actions={changeGame,updates,disconnect};
        for(int i=0;i<names.length;i++){
            TextView label=new TextView(context);
            label.setGravity(Gravity.CENTER);label.setTextSize(11);label.setTextColor(Rift.GOLD);
            label.setPadding(dp(3),0,dp(3),0);label.setMaxLines(2);
            GradientDrawable background=Rift.frame(0xff102530,0xff86734d,Math.max(1,dp(1)));
            background.setCornerRadius(dp(18));label.setBackground(background);
            label.setOnClickListener(v->actions[indexOfChild(v)].run());
            labels[i]=label;
            LayoutParams cell=new LayoutParams(0,dp(36),1);
            cell.setMargins(dp(2),0,dp(2),0);addView(label,cell);
            label.setText(Language.t(names[i]));
        }
    }
    void setAvailable(boolean available){
        String[] names={"Cambiar juego","Buscar actualizaciones","Desconectar app"};
        for(int i=0;i<labels.length;i++)labels[i].setText(Language.t(names[i]));
        setVisibility(available?View.VISIBLE:View.GONE);
    }
}
