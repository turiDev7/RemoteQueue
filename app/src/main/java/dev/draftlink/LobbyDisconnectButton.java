package dev.draftlink;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Compact action below the header, outside the scrolling lobby roster. */
final class LobbyDisconnectButton extends FrameLayout {
    private final TextView label;
    private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
    LobbyDisconnectButton(Context context,Runnable action){
        super(context);
        setPadding(0,0,dp(16),0);
        label=new TextView(context);
        label.setGravity(Gravity.CENTER);
        label.setTextSize(12);
        label.setTextColor(Rift.GOLD);
        label.setPadding(dp(12),0,dp(12),0);
        GradientDrawable background=Rift.frame(0xff102530,0xff86734d,Math.max(1,dp(1)));
        background.setCornerRadius(dp(18));
        label.setBackground(background);
        label.setOnClickListener(v->action.run());
        addView(label,new LayoutParams(-2,dp(36),Gravity.END|Gravity.CENTER_VERTICAL));
        setMinimumHeight(dp(44));
        setAvailable(false);
    }
    void setAvailable(boolean available){
        label.setText(Language.t("Desconectar app"));
        setVisibility(available?View.VISIBLE:View.GONE);
    }
}
