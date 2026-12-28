package dev.draftlink;

import org.json.*;
import java.util.function.LongSupplier;

/** Local, offline responses in the same shape as the Valorant bridge. */
final class ValorantDemo {
    private final JSONArray agents,skins,weapons;
    private final JSONArray queues=new JSONArray();
    private String phase="lobby",queue="unrated",selected="",invited="";
    private long transition,selectedAt;
    private long queueStarted;
    private final JSONArray partyChat=new JSONArray().put(new JSONObject().put("name","Luna#EUW").put("body","¡Hola!"));
    private final JSONArray pregameChat=new JSONArray().put(new JSONObject().put("name","Sova#EUW").put("body","¿Qué agente elegimos?"));
    private final DemoChatReplies chatReplies;
    private boolean locked;
    private int matchNumber;
    private final LongSupplier clock;

    ValorantDemo(String json)throws JSONException{this(json,System::currentTimeMillis);}
    void setAgentRoles(JSONObject roles)throws JSONException{
        for(int i=0;i<agents.length();i++){
            JSONObject agent=agents.getJSONObject(i);
            agent.put("role",roles.optString(agent.optString("id")));
        }
    }
    ValorantDemo(String json,LongSupplier clock)throws JSONException{
        this.clock=clock;
        chatReplies=new DemoChatReplies(clock);
        JSONObject catalog=new JSONObject(json);
        agents=catalog.getJSONArray("agents");skins=catalog.getJSONArray("skins");
        weapons=catalog.optJSONArray("weapons");
        for(String q:new String[]{"unrated","competitive","swiftplay","premier","deathmatch","training",
            "skirmish2v2","hurm","spikerush","ggteam","custom"})queues.put(q);
    }

    private String agent(String name){
        for(int i=0;i<agents.length();i++){
            JSONObject item=agents.optJSONObject(i);
            if(name.equals(item.optString("name")))return item.optString("id");
        }
        return "";
    }
    private JSONObject find(JSONArray list,String key,String value){
        for(int i=0;i<list.length();i++){
            JSONObject item=list.optJSONObject(i);
            if(value.equals(item.optString(key)))return item;
        }
        return null;
    }
    private JSONObject error(String message)throws JSONException{return new JSONObject().put("error",message);}
    private JSONObject ok()throws JSONException{return new JSONObject().put("ok",true);}
    private JSONArray collection()throws JSONException{
        JSONArray result=new JSONArray();
        for(int i=0;weapons!=null && i<weapons.length();i++){
            JSONObject weapon=weapons.optJSONObject(i),equipped=null;
            for(int j=0;j<skins.length();j++){
                JSONObject skin=skins.optJSONObject(j);
                if(weapon.optString("weapon").equals(skin.optString("weapon")) && skin.optBoolean("equipped")){
                    equipped=skin;break;
                }
            }
            JSONObject entry=new JSONObject().put("weapon",weapon.optString("weapon"))
                .put("weaponName",weapon.optString("weaponName")).put("category",weapon.optString("category"));
            if(equipped!=null)for(String key:new String[]{"skin","chroma","name","image","tile"})
                entry.put(key,equipped.get(key));
            result.put(entry);
        }
        return result;
    }
    private JSONArray weaponSkins(String weapon){
        java.util.ArrayList<JSONObject> result=new java.util.ArrayList<>();
        for(int i=0;i<skins.length();i++){
            JSONObject skin=skins.optJSONObject(i);
            if(weapon.equals(skin.optString("weapon")))result.add(skin);
        }
        result.sort((a,b)->{
            int available=Boolean.compare(b.optBoolean("available"),a.optBoolean("available"));
            return available!=0?available:Boolean.compare(b.optBoolean("equipped"),a.optBoolean("equipped"));
        });
        return new JSONArray(result);
    }
    private void update(){
        if(transition==0 || clock.getAsLong()<transition)return;
        transition=0;
        if(phase.equals("queue")){phase="select";selected="";locked=false;selectedAt=clock.getAsLong();matchNumber++;}
        else if(phase.equals("select") && locked)phase="game";
    }
    synchronized JSONObject send(String action,Object a,Object b)throws JSONException{
        update();
        String value=a==null?"":a.toString();
        switch(action){
            case "valState":{
                JSONObject state=new JSONObject().put("phase",phase).put("self","self").put("queue",queue)
                    .put("queues",queues).put("owner",true);
                JSONArray members=new JSONArray();
                String[] players={"Tú","Luna#EUW","Draco#MID"};
                for(int i=0;i<players.length;i++)members.put(new JSONObject()
                    .put("id",i==0?"self":"ally"+(i-1)).put("name",players[i])
                    .put("profile",i==0?"":"ally"+(i-1))
                    .put("cardImage","valorant/card-"+(i+1)+".png").put("cardIcon","valorant/card-"+(i+1)+".png").put("level",new int[]{87,124,56}[i]).put("ready",true));
                state.put("members",members);
                if(phase.equals("queue"))state.put("queueElapsedMs",Math.max(0,clock.getAsLong()-queueStarted));
                if(phase.equals("select")){
                    state.put("match","demo-"+matchNumber);
                    state.put("pickReady",clock.getAsLong()-selectedAt>=5000);
                    JSONArray team=new JSONArray();
                    team.put(new JSONObject().put("id","self").put("agent",selected)
                        .put("name","Tú").put("cardImage","valorant/card-1.png")
                        .put("state",locked?"locked":selected.isEmpty()?"empty":"selected"));
                    String[] names={"Sage","Sova","Phoenix","Omen"};
                    for(int i=0;i<names.length;i++)team.put(new JSONObject().put("id","ally"+i)
                        .put("name",i<2?players[i+1]:"Aliado "+(i+2))
                        .put("cardImage","valorant/card-"+(i%3+1)+".png")
                        .put("agent",agent(names[i])).put("state","locked"));
                    state.put("team",team).put("agents",agents)
                        .put("map",new JSONObject().put("name","Ascent").put("image","valorant/map-ascent.png"))
                        .put("remaining",Math.max(0,60000-(clock.getAsLong()-selectedAt))*1000000L);
                }
                if(!invited.isEmpty())state.put("invited",invited);
                return state;
            }
            case "valPartyChat":case "valPartyChatSend":
                if(!phase.equals("lobby") && !phase.equals("queue"))return error("No hay sala activa");
                if(action.equals("valPartyChatSend")){
                    if(!(a instanceof String) || value.trim().isEmpty() || value.length()>400)return error("Mensaje inválido");
                    partyChat.put(new JSONObject().put("self",true).put("name",Language.t("Tú")).put("body",value.trim()));
                    chatReplies.schedule(partyChat);
                    return ok();
                }
                chatReplies.update(partyChat);
                return new JSONObject().put("conversationId","demo-valorant-lobby").put("messages",partyChat);
            case "valPregameChat":case "valPregameChatSend":
                if(!phase.equals("select"))return error("No hay una elección de agente activa");
                if(action.equals("valPregameChatSend")){
                    if(!(a instanceof String) || value.trim().isEmpty() || value.length()>400)return error("Mensaje inválido");
                    pregameChat.put(new JSONObject().put("self",true).put("name",Language.t("Tú")).put("body",value.trim()));
                    chatReplies.schedule(pregameChat);
                    return ok();
                }
                chatReplies.update(pregameChat);
                return new JSONObject().put("conversationId","demo-valorant-select-"+matchNumber).put("messages",pregameChat);
            case "valQueue":
                if(!phase.equals("lobby"))return error("Ya estás en cola");
                phase="queue";queueStarted=clock.getAsLong();transition=queueStarted+15000;return ok();
            case "valCancel":
                if(!phase.equals("queue"))return error("No estás en cola");
                phase="lobby";transition=0;return ok();
            case "valQueueType":
                for(int i=0;i<queues.length();i++)if(value.equals(queues.optString(i))){queue=value;return ok();}
                return error("Cola no disponible");
            case "valSelect":{
                if(phase.equals("select") && clock.getAsLong()-selectedAt<5000)
                    return error("Espera unos segundos antes de elegir agente");
                JSONObject item=find(agents,"id",value);
                if(!phase.equals("select") || locked || item==null || !item.optBoolean("available"))
                    return error("Agente no disponible");
                for(String name:new String[]{"Sage","Sova","Phoenix","Omen"})
                    if(value.equals(agent(name)))return error("Agente no disponible");
                selected=value;return ok();
            }
            case "valLock":
                if(phase.equals("select") && clock.getAsLong()-selectedAt<5000)
                    return error("Espera unos segundos antes de elegir agente");
                if(!phase.equals("select") || selected.isEmpty() || !selected.equals(value))
                    return error("Preselecciona primero el agente");
                locked=true;transition=clock.getAsLong()+2000;return ok();
            case "valDemoFinish":
                phase="lobby";transition=0;return ok();
            case "valFriends":
                return new JSONObject().put("friends",new JSONArray()
                    .put(new JSONObject().put("id","friend1").put("name","Luna#EUW").put("online",true)
                        .put("inGame",true).put("mode","competitive").put("allyScore",11).put("enemyScore",12)
                        .put("cardImage","valorant/card-1.png").put("cardIcon","valorant/card-1.png"))
                    .put(new JSONObject().put("id","friend2").put("name","Nova#EUW").put("online",true)
                        .put("cardImage","valorant/card-2.png").put("cardIcon","valorant/card-2.png"))
                    .put(new JSONObject().put("id","friend3").put("name","Draco#MID").put("online",false)));
            case "valInvite":
                if(!value.equals("friend1") && !value.equals("friend2"))return error("Amigo no disponible");
                invited=value.equals("friend1")?"Luna#EUW":"Nova#EUW";return ok();
            case "valSkins":return new JSONObject().put("skins",skins);
            case "valCollection":return new JSONObject().put("weapons",collection());
            case "valWeaponSkins":return new JSONObject().put("skins",weaponSkins(value));
            case "valEquip":{
                JSONObject chosen=null;
                for(int i=0;i<skins.length();i++){
                    JSONObject skin=skins.optJSONObject(i);
                    if(value.equals(skin.optString("weapon")) && b!=null && b.toString().equals(skin.optString("chroma")))chosen=skin;
                }
                if(chosen==null || !chosen.optBoolean("available"))return error("Aspecto no disponible");
                for(int i=0;i<skins.length();i++){
                    JSONObject skin=skins.optJSONObject(i);
                    if(value.equals(skin.optString("weapon")))skin.put("equipped",skin==chosen);
                }
                return ok();
            }
            default:return error("Acción desconocida");
        }
    }
}
