package dev.draftlink;

import org.json.*;

final class DraftPickOrder {
    static JSONObject forCell(JSONObject state,int cell){
        JSONArray order=state.optJSONArray("pickOrder");
        for(int i=0;order!=null && i<order.length();i++){
            JSONObject item=order.optJSONObject(i);
            if(item!=null && item.optInt("cellId",-1)==cell)return item;
        }
        return null;
    }
    static String label(JSONObject pick){
        if(pick==null)return "";
        if(pick.optBoolean("first"))return Language.t("Primera elección")+
            (pick.optString("status").equals("current")?" · "+Language.t("Eligiendo…"):"");
        String status=pick.optString("status");
        int turn=pick.optInt("turn");
        if(status.equals("done"))return "";
        if(status.equals("current"))return Language.t("Eligiendo…")+" · #"+turn;
        if(status.equals("next"))return Language.t("Siguiente")+" · #"+turn;
        return Language.t("Turno")+" #"+turn;
    }
    private DraftPickOrder(){}
}
