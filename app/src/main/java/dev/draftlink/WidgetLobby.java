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
                .put("first",p.optString("first")).put("second",p.optString("second")));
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
    static void render(RemoteViews view,String selected,boolean visible,android.app.PendingIntent editRoles){
        JSONArray list=members;
        boolean show=visible && selected.equals(game) && list.length()>0;
        view.setViewVisibility(R.id.widget_members,show?View.VISIBLE:View.GONE);
        for(int i=0;i<SLOTS.length;i++){
            JSONObject p=show?list.optJSONObject(i):null;
            view.setOnClickPendingIntent(SLOTS[i],p!=null && p.optBoolean("self")?editRoles:null);
            view.setViewVisibility(SLOTS[i],p==null?View.GONE:View.VISIBLE);
            if(p==null)continue;
            boolean self=p.optBoolean("self");
            String name=self?Language.t("Tú"):p.optString("name");
            String first=p.optString("first"),second=p.optString("second");
            String roles=first.isEmpty()?"—":"① "+role(first);
            if(!second.isEmpty())roles+="\n② "+role(second);
            view.setTextViewText(SLOTS[i],(self?"★ ":"")+name+(self && editRoles!=null?" ✎":"")+"\n"+roles);
            view.setTextColor(SLOTS[i],self?0xff89e4cf:0xffe6c681);
            view.setContentDescription(SLOTS[i],p.optString("name")+", "+preferences(p)+
                (self && editRoles!=null?", "+Language.t("Cambiar posiciones"):""));
        }
    }
}
