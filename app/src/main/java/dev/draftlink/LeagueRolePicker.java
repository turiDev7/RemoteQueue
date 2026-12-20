package dev.draftlink;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;
import org.json.JSONArray;

/** Icon-based editor for the two lobby position preferences. */
final class LeagueRolePicker extends LinearLayout {
    private String first,second;
    private int slot;
    private final boolean[] priority;
    private Runnable changed;

    LeagueRolePicker(Context context,String first,String second,int slot,JSONArray priorityRoles){
        super(context);
        this.first=first;this.second=second;this.slot=slot==1?1:0;
        priority=new boolean[LeagueRolePreferences.ROLES.length];
        for(int i=0;priorityRoles!=null && i<priorityRoles.length();i++){
            int role=LeagueRolePreferences.index(priorityRoles.optString(i));
            if(role>=0)priority[role]=true;
        }
        setOrientation(VERTICAL);setPadding(dp(12),dp(12),dp(12),dp(12));drawChoices();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    void onChange(Runnable listener){changed=listener;}
    String first(){return first;}
    String second(){return second;}
    boolean valid(){return LeagueRolePreferences.valid(first,second);}

    static FrameLayout badge(Context c,int role,boolean selected,boolean priority){
        float density=c.getResources().getDisplayMetrics().density;
        FrameLayout circle=new FrameLayout(c);
        GradientDrawable bg=new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(selected?0xff10343e:0xff0a1a24);
        bg.setStroke(Math.max(1,Math.round(density*(selected?2:1))),selected?Rift.BLUE:0xff627b83);
        circle.setBackground(bg);
        int size=Math.round(32*density);
        circle.addView(new RoleIcon(c,role,selected,priority),new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
        return circle;
    }
    private String label(int role){
        return role>=0?WidgetLobby.role(LeagueRolePreferences.ROLES[role]):Language.t("Sin elegir");
    }
    private void drawChoices(){
        removeAllViews();
        Context c=getContext();
        LinearLayout slots=new LinearLayout(c);
        addView(slots,-1,-2);
        for(int i=0;i<2;i++){
            final int target=i;
            int role=LeagueRolePreferences.index(i==0?first:second);
            LinearLayout card=new LinearLayout(c);card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(3),dp(4),dp(3),dp(4));
            if(slot==i)card.setBackground(Rift.lobbyPill(c));
            FrameLayout icon=badge(c,role,slot==i,role>=0 && priority[role]);
            card.addView(icon,dp(42),dp(42));
            LinearLayout text=new LinearLayout(c);text.setOrientation(VERTICAL);
            text.setPadding(dp(4),0,0,0);
            text.addView(Rift.text(c,Language.t(i==0?"Posición principal":"Posición secundaria"),11,Rift.IVORY));
            text.addView(Rift.text(c,label(role),14,slot==i?Rift.BLUE:Rift.GOLD));
            card.addView(text,new LayoutParams(0,-2,1));
            card.setSelected(slot==i);
            card.setOnClickListener(v->{slot=target;drawChoices();});
            LayoutParams lp=new LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);slots.addView(card,lp);
        }
        int selected=LeagueRolePreferences.index(slot==0?first:second);
        TextView heading=Rift.text(c,label(selected).toUpperCase(Locale.ROOT),18,Rift.GOLD);
        heading.setGravity(Gravity.CENTER);heading.setPadding(0,dp(14),0,dp(6));addView(heading,-1,-2);
        LinearLayout choices=new LinearLayout(c);choices.setGravity(Gravity.CENTER);
        addView(choices,-1,-2);
        for(int i=0;i<LeagueRolePreferences.ROLES.length;i++){
            final int choice=i;
            LinearLayout item=new LinearLayout(c);item.setGravity(Gravity.CENTER);item.setOrientation(VERTICAL);
            item.addView(badge(c,i,i==selected,priority[i]),dp(42),dp(42));
            TextView name=Rift.text(c,label(i),10,i==selected?Rift.BLUE:Rift.IVORY);
            name.setGravity(Gravity.CENTER);name.setSingleLine();item.addView(name,-1,-2);
            item.setContentDescription(label(i));item.setSelected(i==selected);
            item.setOnClickListener(v->{
                String[] pair=LeagueRolePreferences.select(first,second,slot,choice);
                first=pair[0];second=pair[1];drawChoices();
                if(changed!=null)changed.run();
            });
            choices.addView(item,new LayoutParams(0,-2,1));
        }
    }
}
