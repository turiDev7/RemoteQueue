package dev.draftlink;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;

/** Lobby members and their role preferences, shared by the widget and its roster dialog. */
final class WidgetLobby {
    private static volatile String game="", signature="";
    private static volatile JSONArray members=new JSONArray();
    private static final int[] SLOTS={R.id.widget_member_one,R.id.widget_member_two,R.id.widget_member_three,
        R.id.widget_member_four,R.id.widget_member_five};
    private static final int[] NAMES={R.id.widget_member_one_name,R.id.widget_member_two_name,R.id.widget_member_three_name,
        R.id.widget_member_four_name,R.id.widget_member_five_name};
    private static final int[] FIRST={R.id.widget_member_one_first,R.id.widget_member_two_first,R.id.widget_member_three_first,
        R.id.widget_member_four_first,R.id.widget_member_five_first};
    private static final int[] SECOND={R.id.widget_member_one_second,R.id.widget_member_two_second,R.id.widget_member_three_second,
        R.id.widget_member_four_second,R.id.widget_member_five_second};
    private static final int[] ICONS={R.id.widget_member_one_icon,R.id.widget_member_two_icon,R.id.widget_member_three_icon,
        R.id.widget_member_four_icon,R.id.widget_member_five_icon};
    private static final int[] LEVELS={R.id.widget_member_one_level,R.id.widget_member_two_level,R.id.widget_member_three_level,
        R.id.widget_member_four_level,R.id.widget_member_five_level};
    static int[] nameIds(){return NAMES;}

    static JSONObject localMember(String selected){
        if(!selected.equals(game))return null;
        JSONArray list=members;
        for(int i=0;i<list.length();i++){
            JSONObject p=list.optJSONObject(i);
            if(p!=null && p.optBoolean("self"))return p;
        }
        return null;
    }

    static void localIcons(Context c,RemoteViews view,String selected){
        JSONObject p=localMember(selected);
        WidgetRoleIcons.render(c,view,R.id.widget_local_first,p==null?"":p.optString("first"),true);
        WidgetRoleIcons.render(c,view,R.id.widget_local_second,p==null?"":p.optString("second"),false);
    }

    static JSONArray roster(String selected,JSONObject state)throws JSONException{
        JSONArray out=new JSONArray();
        String phase=state.optString("phase");
        if(!java.util.Arrays.asList("Lobby","Matchmaking","lobby","queue").contains(phase))return out;
        JSONArray source=state.optJSONArray("members");
        for(int i=0;source!=null && i<Math.min(5,source.length());i++){
            JSONObject p=source.optJSONObject(i);
            if(p==null)continue;
            boolean self=p.optBoolean("self") || (!state.optString("self").isEmpty() &&
                state.optString("self").equals(p.optString("id")));
            out.put(new JSONObject().put("name",p.optString("name",self?"Tú":"Aliado"))
                .put("self",self).put("leader",p.optBoolean("leader"))
                .put("first",p.optString("first")).put("second",p.optString("second"))
                .put("level",p.optInt("level")).put("profileImage",p.optString("profileImage"))
                .put("profileAsset",p.optString("profileAsset")).put("cardIcon",p.optString("cardIcon"))
                .put("manage",!self && phase.equals("Lobby")?p.optString("manage"):""));
        }
        return out;
    }
    static synchronized boolean update(String selected,JSONObject state)throws JSONException{
        JSONArray next=roster(selected,state);
        String sig=selected+next;
        if(sig.equals(signature))return false;
        game=selected;signature=sig;members=next;return true;
    }
    static synchronized void clear(){game="";signature="";members=new JSONArray();}
    static String role(String value){
        int index=LeagueWidgetDraft.roleIndex(value);
        if(index>=0)return LeagueWidgetDraft.roleLabel(index);
        return "FILL".equalsIgnoreCase(value)?Language.t("Polivalente"):Language.t("Sin asignar");
    }
    static String preferences(JSONObject p){
        String first=p.optString("first"),second=p.optString("second");
        if(first.isEmpty())return Language.t("Sin asignar");
        return role(first)+(second.isEmpty()?"":" / "+role(second));
    }
    static String localRole(String selected){
        if(!selected.equals(game))return "";
        JSONArray list=members;
        for(int i=0;i<list.length();i++){
            JSONObject p=list.optJSONObject(i);
            if(p!=null && p.optBoolean("self") && !p.optString("first").isEmpty())return preferences(p);
        }
        return "";
    }
    static void render(Context c,RemoteViews view,String selected,boolean visible,android.app.PendingIntent editRoles){
        JSONArray list=members;
        boolean show=visible && selected.equals(game) && list.length()>0;
        view.setViewVisibility(R.id.widget_members,show?View.VISIBLE:View.GONE);
        int empty=show?5-list.length():0;
        int left=empty/2,right=empty-left;
        int[] leftSpaces={R.id.widget_member_space_left_one,R.id.widget_member_space_left_two};
        int[] rightSpaces={R.id.widget_member_space_right_one,R.id.widget_member_space_right_two};
        for(int i=0;i<2;i++){
            view.setViewVisibility(leftSpaces[i],i<left?View.VISIBLE:View.GONE);
            view.setViewVisibility(rightSpaces[i],i<right?View.VISIBLE:View.GONE);
        }
        for(int i=0;i<SLOTS.length;i++){
            JSONObject p=show?list.optJSONObject(i):null;
            view.setOnClickPendingIntent(SLOTS[i],p!=null && p.optBoolean("self")?editRoles:null);
            view.setOnClickPendingIntent(NAMES[i],p!=null && !p.optBoolean("self") && !p.optString("manage").isEmpty()
                ?ConnectionWidget.memberAction(c,selected,p.optString("manage")):null);
            view.setViewVisibility(SLOTS[i],p==null?View.GONE:View.VISIBLE);
            if(p==null)continue;
            boolean self=p.optBoolean("self");
            String name=self?Language.t("Tú"):p.optString("name");
            String first=p.optString("first"),second=p.optString("second");
            view.setTextViewText(NAMES[i],(self?"★ ":"")+name+(self && editRoles!=null?" ✎":""));
            view.setTextColor(NAMES[i],self?0xff89e4cf:0xffe6c681);
            WidgetMemberIcons.render(c,view,ICONS[i],p);
            int level=p.optInt("level");
            view.setViewVisibility(LEVELS[i],level>0?View.VISIBLE:View.GONE);
            if(level>0)view.setTextViewText(LEVELS[i],String.valueOf(level));
            WidgetRoleIcons.render(c,view,FIRST[i],first,true);
            WidgetRoleIcons.render(c,view,SECOND[i],second,false);
            view.setContentDescription(SLOTS[i],p.optString("name")+", "+preferences(p)+
                (self && editRoles!=null?", "+Language.t("Cambiar posiciones"):""));
        }
    }
}
