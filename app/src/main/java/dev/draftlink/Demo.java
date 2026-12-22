package dev.draftlink;

import org.json.*;

final class Demo {
    private String partyType="closed";
    private String invitedFriend="";
    private String phase="Lobby",turn="ban";
    private long started;
    private long penaltyUntil;
    private int champion,ban,hover,skin,queue=400,pageId=1;
    private final java.util.Set<Integer> simulatedBans=new java.util.LinkedHashSet<>();
    private long banStarted;
    private final int[] bench={103,22,64};
    private static final int[] ARAM_CHOICES={30,103,22};
    private long benchCooldownUntil;
    private int allyChampion=64;
    private int[] spells={14,4};
    private String first="MIDDLE",second="TOP";
    private String third="JUNGLE";
    private final String[] positions={"MIDDLE","JUNGLE","TOP","BOTTOM","UTILITY"};
    private final String[] positionSwaps={"","AVAILABLE","AVAILABLE","AVAILABLE","AVAILABLE"};
    private final String[] orderSwaps={"","AVAILABLE","AVAILABLE","AVAILABLE","AVAILABLE"};
    private final long[] roleSent=new long[5],orderSent=new long[5];
    private final int[] pickOrders={5,1,2,3,4};
    private int pickOrder=5;
    private final int[] draftPicks=new int[10];
    private static final int[] DRAFT_ORDER={1,-1,-2,2,3,-3,-4,5,-5};
    private static final int[] ALLY_CHAMPIONS={0,64,86,51,40};
    private static final int[] ENEMY_CHAMPIONS={103,22,157,122,99};
    private static final int DEMO_PICK_MS=2500;
    private int draftStep;
    private final java.util.function.LongSupplier clock;
    private boolean autoAccept;
    private long autoAcceptAt;
    private final JSONObject classic;
    private final JSONArray quickSlots=new JSONArray();
    private final java.util.List<Integer> lobbyGuests=new java.util.ArrayList<>(java.util.Arrays.asList(0,1,2,3));
    private int guestLeader=-1;
    private final JSONArray chat=new JSONArray();
    private final JSONArray lobbyChat=new JSONArray().put(new JSONObject().put("name","Luna#EUW").put("body","¡Hola!"));
    private DemoChatReplies chatReplies;
    private final JSONObject catalog,skins;
    private final JSONArray pages=new JSONArray(),invites=new JSONArray();

    Demo(String sample,String roster)throws JSONException{this(sample,roster,"{}");}
    Demo(String sample,String roster,String classicRoster) throws JSONException {
        this(sample,roster,classicRoster,()->System.nanoTime()/1000000L);
    }
    Demo(String sample,String roster,String classicRoster,java.util.function.LongSupplier clock) throws JSONException {
        this.clock=clock;
        chatReplies=new DemoChatReplies(clock);
        catalog=new JSONObject(sample);skins=new JSONObject(roster);
        classic=new JSONObject(classicRoster);
        quickSlots.put(new JSONObject().put("championId",103).put("positionPreference","MIDDLE").put("skinId",103000).put("spell1",14).put("spell2",4));
        quickSlots.put(new JSONObject().put("championId",64).put("positionPreference","JUNGLE").put("skinId",64000).put("spell1",11).put("spell2",4));
        catalog.put("favorites",new JSONObject().put("30",new JSONArray().put("BOTTOM").put("JUNGLE"))
            .put("103",new JSONArray().put("MIDDLE")).put("222",new JSONArray().put("BOTTOM")));
        for(int i=1;i<=2;i++)pages.put(new JSONObject().put("id",i).put("name",Language.t(i==1?"Valor · Superior":"Precisión · ADC"))
            .put("editable",true).put("primaryStyleId",i==1?8400:8000).put("subStyleId",i==1?8000:8400)
            .put("selectedPerkIds",new JSONArray(i==1?"[8437,8446,8429,8451,8009,9104,5008,5010,5001]":"[8005,8009,9104,8014,8446,8429,5005,5008,5011]")));
        chat.put(new JSONObject().put("name","Luna#EUW").put("body","¡Hola!"));
    }
    private void resetLobbyMembers(){
        lobbyGuests.clear();lobbyGuests.addAll(java.util.Arrays.asList(0,1,2,3));guestLeader=-1;
    }
    private JSONArray wardrobe() throws JSONException {
        JSONArray source=skins.optJSONArray(String.valueOf(champion));
        JSONArray result=source==null?new JSONArray():new JSONArray(source.toString());
        if(champion==164)for(int i=0;i<result.length();i++){
            JSONObject entry=result.getJSONObject(i);
            if(entry.optInt("id")==164002)entry.put("chromas",new JSONArray()
                .put(new JSONObject().put("id",164003).put("name","Tanzanita").put("available",true))
                .put(new JSONObject().put("id",164004).put("name","Aguamarina").put("available",false))
                .put(new JSONObject().put("id",164005).put("name","Obsidiana").put("available",true)));
        }
        return result;
    }
    private boolean equippedHasChromas() throws JSONException {
        JSONArray list=wardrobe();
        for(int i=0;i<list.length();i++){
            JSONObject entry=list.getJSONObject(i);
            JSONArray variants=entry.optJSONArray("chromas");
            if(variants==null || variants.length()==0 || !entry.optBoolean("available",true))continue;
            if(entry.optInt("id")==skin)return true;
            for(int j=0;j<variants.length();j++)if(variants.getJSONObject(j).optInt("id")==skin)return true;
        }
        return false;
    }
    synchronized void setAutoAccept(boolean enabled){
        if(autoAccept!=enabled)autoAcceptAt=0;
        autoAccept=enabled;
    }
    private void swap(boolean role,int target){
        if(role){String old=positions[0];positions[0]=positions[target];positions[target]=old;}
        else {int old=pickOrders[0];pickOrders[0]=pickOrders[target];pickOrders[target]=old;pickOrder=pickOrders[0];}
    }
    private void resetDraft(){
        java.util.Arrays.fill(draftPicks,0);
        simulatedBans.clear();
        draftStep=0;turn="ban";champion=ban=hover=skin=0;banStarted=0;
        int[] initial={5,1,2,3,4};
        System.arraycopy(initial,0,pickOrders,0,initial.length);
        pickOrder=pickOrders[0];
    }
    private int draftCell(){
        if(draftStep>=DRAFT_ORDER.length)return -1;
        if(draftStep==7 && pickOrder>=4)return 0;
        int order=DRAFT_ORDER[draftStep];
        if(order<0)return 5+(-order-1);
        for(int i=0;i<pickOrders.length;i++)if(pickOrders[i]==order)return i;
        return -1;
    }
    private int finalAlly(){
        int partnerOrder=pickOrder==4?5:4;
        for(int i=1;i<5;i++)if(pickOrders[i]==partnerOrder)return i;
        return -1;
    }
    private JSONArray demoPickOrder()throws JSONException{
        JSONArray result=new JSONArray();
        if(queue==2400 || queue==450)return result;
        boolean picking=turn.equals("pick") || turn.equals("waiting");
        for(int step=0;step<DRAFT_ORDER.length;step++){
            int order=DRAFT_ORDER[step];
            java.util.List<Integer> cells=new java.util.ArrayList<>();
            if(step==7){
                for(int cell=0;cell<5;cell++)if(pickOrders[cell]==4 || pickOrders[cell]==5)cells.add(cell);
            }else if(order<0)cells.add(5+(-order-1));
            else for(int cell=0;cell<5;cell++)if(pickOrders[cell]==order)cells.add(cell);
            String status=step<draftStep || turn.isEmpty()?"done":
                picking && step==draftStep?"current":picking && step==draftStep+1?"next":"upcoming";
            for(int cell:cells)result.put(new JSONObject().put("cellId",cell).put("side",cell<5?"ally":"enemy")
                .put("turn",step+1).put("first",step==0).put("status",status));
        }
        return result;
    }
    private int demoChampion(int cell){
        int preferred=cell<5?ALLY_CHAMPIONS[cell]:ENEMY_CHAMPIONS[cell-5];
        boolean taken=preferred==ban;
        for(int picked:draftPicks)if(picked==preferred && picked>0)taken=true;
        if(!taken && preferred>0)return preferred;
        for(int id:new int[]{22,40,51,64,86,99,103,122,157,30}){
            boolean used=id==ban;
            for(int picked:draftPicks)if(picked==id)used=true;
            if(!used)return id;
        }
        return 0;
    }
    private void advanceDraft(long now){
        if(turn.equals("intent") && now-started>=6000){
            turn="waiting";started+=6000;
        }
        while(turn.equals("waiting") && draftStep<DRAFT_ORDER.length){
            int cell=draftCell();
            if(cell==0){turn="pick";started=now;return;}
            if(now-started<DEMO_PICK_MS)return;
            if(cell>0)draftPicks[cell]=demoChampion(cell);
            if(draftStep==7)for(int i=1;i<5;i++)
                if((pickOrders[i]==4 || pickOrders[i]==5) && draftPicks[i]==0)
                    draftPicks[i]=demoChampion(i);
            draftStep++;started+=DEMO_PICK_MS;
        }
        if(turn.equals("waiting") && draftStep>=DRAFT_ORDER.length)turn="";
    }
    synchronized JSONObject send(String action,Object a,Object b)throws JSONException{
        if(action.equals("widgetDraft"))return send("state",null,null);
        pages.getJSONObject(0).put("name",Language.t("Valor · Superior"));
        pages.getJSONObject(1).put("name",Language.t("Precisión · ADC"));
        switch(action){
            case "roles":
                if(!phase.equals("Lobby") || !LeagueRolePreferences.supported(queue) ||
                    !(a instanceof String) || !(b instanceof String) || !LeagueRolePreferences.valid((String)a,(String)b))
                    return new JSONObject().put("error","Posiciones no disponibles");
                first=(String)a;second=(String)b;break;
            case "classicRoles":
                if(queue!=4310 || !(a instanceof JSONArray) || ((JSONArray)a).length()!=3)
                    return new JSONObject().put("error","Acción no disponible");
                first=((JSONArray)a).getString(0);second=((JSONArray)a).getString(1);third=((JSONArray)a).getString(2);break;
            case "lobby":
                if(!phase.equals("Lobby"))resetLobbyMembers();
                queue=(Integer)a;
                if(queue==420 && lobbyGuests.size()>1){
                    while(lobbyGuests.size()>1)lobbyGuests.remove(lobbyGuests.size()-1);
                    if(guestLeader!=-1 && !lobbyGuests.contains(guestLeader))guestLeader=-1;
                }
                phase="Lobby";partyType="closed";break;
            case "leave":phase="None";partyType="closed";resetLobbyMembers();break;
            case "kick":case "promote":
                if(!phase.equals("Lobby") || guestLeader!=-1 || !(a instanceof String))
                    return new JSONObject().put("error","Acción no disponible");
                int guest=-1;
                for(int index:lobbyGuests)if(("demo-"+index).equals(a))guest=index;
                if(guest<0)return new JSONObject().put("error","Acción no disponible");
                if(action.equals("kick"))lobbyGuests.remove(Integer.valueOf(guest));
                else guestLeader=guest;
                break;
            case "partyType":
                if(!phase.equals("Lobby") || guestLeader!=-1 || !("open".equals(a)||"closed".equals(a)))
                    return new JSONObject().put("error","Acción no disponible");
                partyType=(String)a;break;
            case "reply":
                if("accept".equals(b)){phase="Lobby";queue=450;}
                invites.remove(0);break;
            case "quickChampions": {
                JSONArray available=new JSONArray(),all=catalog.getJSONArray("champions");
                for(int i=0;i<all.length();i++)if(all.getJSONObject(i).optInt("id")<1000)available.put(all.getJSONObject(i));
                return new JSONObject().put("champions",available);
            }
            case "quickSlot": {
                if(queue!=480 || !(a instanceof Integer) || (Integer)a<0 || (Integer)a>1 || !(b instanceof JSONObject))
                    return new JSONObject().put("error","Acción no disponible");
                JSONObject change=(JSONObject)b,slot=quickSlots.getJSONObject((Integer)a);
                String field=change.optString("field");
                if(!java.util.Arrays.asList("championId","positionPreference","spell1","spell2").contains(field))
                    return new JSONObject().put("error","Acción no disponible");
                slot.put(field,change.get("value"));
                if(field.equals("championId"))slot.put("skinId",slot.optInt("championId")*1000);
                break;
            }
            case "catalog":
                if(queue!=4310)return catalog;
                JSONObject classicCatalog=new JSONObject(catalog.toString());
                classicCatalog.put("champions",classic.getJSONArray("champions")).put("spells",classic.getJSONArray("spells"));
                return classicCatalog;
            case "championFavorites":return new JSONObject().put("favorites",catalog.getJSONObject("favorites"));
            case "friends":return new JSONObject("{friends:[{name:'Luna#EUW',id:'1',online:true,folder:'General'},{name:'Draco#MID',id:'2',folder:'General'}]}");
            case "invite":
                if(!phase.equals("Lobby") || guestLeader!=-1 || !"1".equals(a))
                    return new JSONObject().put("error","Amigo no disponible");
                if(queue==420 && lobbyGuests.size()+1>=LeagueLobbySize.capacity(queue))
                    return new JSONObject().put("error","Sala llena");
                invitedFriend="Luna#EUW";break;
            case "pages":return new JSONObject().put("pages",pages).put("canCreate",pages.length()<3)
                .put("freeSlots",Math.max(0,3-pages.length()));
            case "createPage":
                if(pages.length()>=3)return new JSONObject().put("error","Página sin espacios disponibles");
                JSONObject build=(JSONObject)b;
                JSONObject page=new JSONObject(build.toString()).put("id",pages.length()+1)
                    .put("name",(String)a).put("editable",true);
                pages.put(page);pageId=pages.length();break;
            case "runes":pageId=(Integer)a;break;
            case "savePage":
                for(String key:new String[]{"primaryStyleId","subStyleId","selectedPerkIds"})
                    pages.getJSONObject((Integer)a-1).put(key,((JSONObject)b).get(key));
                break;
            case "spell":
                int index=(Integer)a;
                if(spells[1-index]==(Integer)b)spells[1-index]=spells[index];
                spells[index]=(Integer)b;break;
            case "search":
                if(System.nanoTime()/1000000L<penaltyUntil)return new JSONObject().put("error","Penalización de cola");
                phase="Matchmaking";started=System.nanoTime()/1000000L;break;
            case "skipPenalty":penaltyUntil=0;break;
            case "cancel":case "decline":phase="Lobby";break;
            case "playAgain":phase="Lobby";break;
            case "leaveAfterGame":phase="None";break;
            case "practice":case "accept":
                phase=queue==480?"InProgress":"ChampSelect";
                resetDraft();started=clock.getAsLong();
                if(queue==2400 || queue==450){allyChampion=64;turn="pick";bench[0]=30;bench[1]=103;bench[2]=22;benchCooldownUntil=0;}
                break;
            case "dodge":
                penaltyUntil=System.nanoTime()/1000000L+360000;
                phase="Lobby";turn="ban";champion=ban=hover=skin=0;
                java.util.Arrays.fill(positionSwaps,"AVAILABLE");
                java.util.Arrays.fill(orderSwaps,"AVAILABLE");
                String[] initial={"MIDDLE","JUNGLE","TOP","BOTTOM","UTILITY"};
                for(int i=0;i<5;i++)positions[i]=initial[i];
                resetDraft();break;
            case "demoSwap":
                if("position".equals(a))positionSwaps[1]="RECEIVED";
                else orderSwaps[1]="RECEIVED";
                break;
            case "lobbyChat":case "lobbyChatSend":
                if(!phase.equals("Lobby") && !phase.equals("Matchmaking"))return new JSONObject().put("error","No hay sala activa");
                if(action.equals("lobbyChatSend")){
                    if(!(a instanceof String) || ((String)a).trim().isEmpty() || ((String)a).length()>400)
                        return new JSONObject().put("error","Mensaje inválido");
                    lobbyChat.put(new JSONObject().put("self",true).put("name",Language.t("Tú")).put("body",((String)a).trim()));
                    chatReplies.schedule(lobbyChat);
                    return new JSONObject().put("ok",true);
                }
                chatReplies.update(lobbyChat);
                return new JSONObject().put("conversationId","demo-lobby").put("messages",lobbyChat);
            case "chat":chatReplies.update(chat);return new JSONObject().put("conversationId","demo-draft").put("messages",chat);
            case "chatSend":
                chat.put(new JSONObject().put("self",true).put("name",Language.t("Tú")).put("body",String.valueOf(a)));
                chatReplies.schedule(chat,"Raptor");break;
            case "position":case "order":
                boolean role=action.equals("position");
                int target=(Integer)a-(role?100:200);
                if(target<1 || target>4)break;
                String[] swaps=role?positionSwaps:orderSwaps;
                if("request".equals(b)){
                    swaps[target]="SENT";
                    (role?roleSent:orderSent)[target]=System.nanoTime()/1000000L;
                }
                else {
                    if("accept".equals(b))swap(role,target);
                    swaps[target]="AVAILABLE";
                }
                break;
            case "hover":
                if(simulatedBans.contains(a))return new JSONObject().put("error","Campeón vetado");
                hover=(Integer)a;break;
            case "demoBanHover":
                if(phase.equals("ChampSelect") && hover>0 && (turn.equals("intent") || turn.equals("pick"))){
                    simulatedBans.add(hover);hover=0;
                }
                break;
            case "bench":
                if(System.nanoTime()/1000000L<benchCooldownUntil)break;
                for(int i=0;i<bench.length;i++)if(bench[i]==(Integer)a){
                    int old=champion;champion=bench[i];bench[i]=old;break;
                }
                benchCooldownUntil=System.nanoTime()/1000000L+3000;
                skin=champion*1000;break;
            case "trade":
                int oldChampion=champion;champion=allyChampion;allyChampion=oldChampion;skin=champion*1000;break;
            case "ban":
                if(simulatedBans.contains(a))return new JSONObject().put("error","Campeón vetado");
                ban=(Integer)a;turn="intent";hover=0;started=banStarted=clock.getAsLong();break;
            case "pick":
                if(simulatedBans.contains(a))return new JSONObject().put("error","Campeón vetado");
                if(queue==2400 || queue==450){
                    boolean offered=false;
                    for(int choice:ARAM_CHOICES)if(Integer.valueOf(choice).equals(a))offered=true;
                    if(champion!=0 || !offered)return new JSONObject().put("error","Acción no disponible");
                }
                turn="";champion=(Integer)a;skin=champion*1000;hover=0;
                if(queue==2400 || queue==450)started=clock.getAsLong();
                if(queue!=2400 && queue!=450 && draftCell()==0){
                    if(draftStep==7){
                        int partner=finalAlly();
                        if(partner>0)draftPicks[partner]=demoChampion(partner);
                    }
                    draftPicks[0]=champion;draftStep++;turn="waiting";started=clock.getAsLong();
                    advanceDraft(started);
                }
                if(queue==2400 || queue==450){int slot=0;for(int choice:ARAM_CHOICES)if(choice!=champion)bench[slot++]=choice;bench[2]=64;} break;
            case "skins":
                return new JSONObject().put("skins",wardrobe());
            case "skin":
                if(!(a instanceof Integer) || champion==0)return new JSONObject().put("error","Acción no disponible");
                boolean allowed=false;
                JSONArray options=wardrobe();
                for(int i=0;i<options.length();i++){
                    JSONObject option=options.getJSONObject(i);
                    if(!option.optBoolean("available",true))continue;
                    if(option.optInt("id")==((Integer)a))allowed=true;
                    JSONArray colors=option.optJSONArray("chromas");
                    for(int j=0;colors!=null && j<colors.length();j++){
                        JSONObject color=colors.getJSONObject(j);
                        if(color.optInt("id")==((Integer)a) && color.optBoolean("available")){
                            boolean sameSkin=option.optInt("id")==skin;
                            for(int k=0;k<colors.length();k++)if(colors.getJSONObject(k).optInt("id")==skin)sameSkin=true;
                            if(sameSkin)allowed=true;
                        }
                    }
                }
                if(!allowed)return new JSONObject().put("error","Acción no disponible");
                skin=(Integer)a;break;
            case "state":
                for(int i=1;i<5;i++){
                    long now=System.nanoTime()/1000000L;
                    if(positionSwaps[i].equals("SENT") && now-roleSent[i]>2500){
                        swap(true,i);positionSwaps[i]="AVAILABLE";
                    }
                    if(orderSwaps[i].equals("SENT") && now-orderSent[i]>2500){
                        swap(false,i);orderSwaps[i]="AVAILABLE";
                    }
                }
                long now=System.nanoTime()/1000000L;
                if(queue==480 && phase.equals("InProgress") && now-started>12000)phase="EndOfGame";
                if(phase.equals("Matchmaking") && now-started>15000){phase="ReadyCheck";started=now;autoAcceptAt=0;}
                if(phase.equals("ReadyCheck") && autoAccept){
                    if(autoAcceptAt==0)autoAcceptAt=now+java.util.concurrent.ThreadLocalRandom.current().nextLong(1000,2001);
                    if(now>=autoAcceptAt){phase=queue==480?"InProgress":"ChampSelect";resetDraft();started=clock.getAsLong();autoAcceptAt=0;
                        if(queue==2400 || queue==450){turn="pick";allyChampion=64;bench[0]=30;bench[1]=103;bench[2]=22;benchCooldownUntil=0;}}
                }else autoAcceptAt=0;
                long draftNow=clock.getAsLong();
                if(phase.equals("ChampSelect") && queue!=2400 && queue!=450)advanceDraft(draftNow);
                if(phase.equals("ChampSelect") && turn.isEmpty() && draftNow-started>=2500){
                    phase="GameStart";started=draftNow;
                }else if(phase.equals("GameStart") && draftNow-started>=4000){
                    phase="InProgress";started=draftNow;
                }
                JSONObject state=new JSONObject().put("phase",phase).put("turn",turn).put("actionId",turn.equals("ban")?1:2);
                if(queue==4310)state.put("classic",true);
                if(phase.equals("Matchmaking"))state.put("queueElapsedMs",Math.max(0,now-started));
                if(phase.equals("ReadyCheck"))state.put("readyPending",true).put("readyTotalMs",10000)
                    .put("readyRemainingMs",Math.max(0,10000-(now-started)));
                int penalty=(int)Math.max(0,(penaltyUntil-System.nanoTime()/1000000L+999)/1000);
                state.put("penaltySeconds",penalty).put("dodgePenaltySeconds",penalty);
                JSONArray members=new JSONArray().put(new JSONObject().put("name",Language.t("Tú")).put("self",true)
                    .put("leader",guestLeader==-1).put("first",first).put("second",second).put("icon",29));
                String[] names={"Luna#EUW","Draco#MID","Raptor","Scuttle Crab"};
                String[] roles={"JUNGLE","TOP","BOTTOM","UTILITY"};
                for(int i:lobbyGuests){
                    if(!(queue==400 || queue==420 || queue==440) && i>0)continue;
                    members.put(new JSONObject().put("name",names[i]).put("first",roles[i])
                        .put("second","FILL").put("icon",new int[]{7,12,16,29}[i])
                        .put("profile","demo-"+i)
                        .put("leader",guestLeader==i).put("manage",guestLeader==-1?"demo-"+i:""));
                }
                state.put("invites",invites).put("queue",queue).put("first",first).put("second",second).put("third",third).put("members",members);
                if(!invitedFriend.isEmpty() && phase.equals("Lobby"))state.put("invitedFriend",invitedFriend);
                if(queue==480 && phase.equals("Lobby"))state.put("quickSlots",quickSlots).put("quickPartySize",1);
                if(phase.equals("Lobby"))state.put("partyType",partyType).put("canChangePrivacy",guestLeader==-1);
                if(queue==400 || queue==420 || queue==440){
                    state.put("priorityRoles",new JSONArray().put("JUNGLE").put("UTILITY"));
                    state.put("autofill","possible");
                }
                boolean aram=queue==2400 || queue==450;
                if(!aram){
                    int firstCell=0;
                    for(int i=0;i<pickOrders.length;i++)if(pickOrders[i]==1)firstCell=i;
                    state.put("firstPick",new JSONObject().put("side","ally").put("cellId",firstCell));
                    state.put("pickOrder",demoPickOrder());
                }
                JSONArray enemies=new JSONArray();
                for(int i=5;i<10;i++)enemies.put(new JSONObject().put("cellId",i).put("championId",aram?0:draftPicks[i]));
                state.put("enemy",enemies);
                JSONArray allyBans=new JSONArray(),enemyBans=new JSONArray();
                if(ban>0)allyBans.put(new JSONObject().put("cellId",0).put("championId",ban));
                for(int id:simulatedBans)if(enemyBans.length()<5)
                    enemyBans.put(new JSONObject().put("cellId",5+enemyBans.length()).put("championId",id));
                if(ban>0 && !aram && draftNow-banStarted>=1500){
                    int[] samples={22,64,86,40,103,157,122,99,11};
                    for(int i=0;i<samples.length;i++){
                        if(samples[i]==ban)continue;
                        int cell=i+1;
                        JSONObject entry=new JSONObject().put("cellId",cell).put("championId",samples[i]);
                        if(cell<5)allyBans.put(entry);
                        else if(enemyBans.length()<5)enemyBans.put(new JSONObject()
                            .put("cellId",5+enemyBans.length()).put("championId",samples[i]));
                    }
                }
                state.put("banTeams",new JSONObject().put("ally",allyBans).put("enemy",enemyBans));
                state.put("locked",champion).put("skin",skin).put("page",pages.getJSONObject(pageId-1))
                    .put("spells",new JSONArray().put(spells[0]).put(spells[1])).put("hover",hover);
                if(champion>0){
                    state.put("canChooseChroma",equippedHasChromas());
                    JSONArray skinOptions=wardrobe();
                    for(int i=0;i<skinOptions.length();i++){
                        JSONObject option=skinOptions.getJSONObject(i);
                        JSONArray colors=option.optJSONArray("chromas");
                        if(option.optInt("id")==skin)state.put("skinBase",skin);
                        for(int j=0;colors!=null && j<colors.length();j++)
                            if(colors.getJSONObject(j).optInt("id")==skin)state.put("skinBase",option.optInt("id"));
                    }
                }
                int duration=turn.equals("intent")?6000:turn.equals("waiting")?DEMO_PICK_MS:30000;
                state.put("localCell",0).put("draftStage",turn.equals("ban")?"ban":turn.equals("intent")?"planning":turn.equals("pick") || turn.equals("waiting")?"pick":"finalization")
                    .put("totalMs",turn.isEmpty()?0:duration)
                    .put("activeActions",new JSONArray());
                JSONArray active=state.getJSONArray("activeActions");
                if(turn.equals("ban") || turn.equals("pick"))
                    active.put(new JSONObject().put("cellId",0).put("type",turn).put("order",turn.equals("ban")?1:aram?pickOrder:draftStep+1));
                else if(turn.equals("waiting") && draftCell()>0)
                    active.put(new JSONObject().put("cellId",draftCell()).put("type","pick").put("order",draftStep+1));
                if(!aram && turn.equals("pick") && draftStep==7 && finalAlly()>0)
                    active.put(new JSONObject().put("cellId",finalAlly()).put("type","pick").put("order",draftStep+1));
                if(!turn.isEmpty())state.put("remainingMs",Math.max(0,duration-(draftNow-started)));
                JSONArray team=new JSONArray();
                for(int row=0;row<5;row++){
                    int i=aram?row:(row==4?0:row+1);
                    if(i==0)team.put(new JSONObject().put("cellId",0).put("name",Language.t("Tú")).put("assignedPosition",aram?"":positions[0])
                        .put("spell1Id",spells[0]).put("spell2Id",spells[1]).put("championId",champion).put("pickHover",turn.equals("pick")?hover:0));
                    else team.put(new JSONObject().put("cellId",i).put("name",new String[]{"","Luna#EUW","Draco#MID","Raptor","Scuttle Crab"}[i]).put("assignedPosition",aram?"":positions[i])
                        .put("championId",aram?new int[]{0,allyChampion,86,51,40}[i]:draftPicks[i])
                        .put("pickHover",!aram && ((turn.equals("waiting") && draftCell()==i) ||
                            (turn.equals("pick") && draftStep==7 && finalAlly()==i))?demoChampion(i):0)
                        .put("spell1Id",i==1?11:7).put("spell2Id",4));
                }
                state.put("team",team);
                if(queue==2400 || queue==450){
                    state.put("aram",true).put("benchCooldownMs",Math.max(0,benchCooldownUntil-System.nanoTime()/1000000L));
                    if(champion==0){
                        JSONArray choices=new JSONArray();
                        for(int choice:ARAM_CHOICES)choices.put(choice);
                        state.put("choices",choices).put("choiceActionId",2);
                    }
                    JSONArray available=new JSONArray();
                    for(int id:bench)if(id>0)available.put(id);
                    state.put("benchEnabled",true).put("bench",available)
                        .put("championTrades",new JSONArray().put(new JSONObject().put("id",1).put("cellId",1).put("state","AVAILABLE")));
                }
                JSONArray roleRequests=new JSONArray(),orderRequests=new JSONArray();
                for(int i=1;i<5;i++){
                    roleRequests.put(new JSONObject().put("id",100+i).put("cellId",i).put("state",positionSwaps[i]));
                    orderRequests.put(new JSONObject().put("id",200+i).put("cellId",i).put("state",orderSwaps[i]));
                }
                state.put("positionSwaps",roleRequests).put("pickOrderSwaps",orderRequests);
                return state;
        }
        return new JSONObject().put("ok",true);
    }
}
