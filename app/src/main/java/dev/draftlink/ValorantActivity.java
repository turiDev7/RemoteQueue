package dev.draftlink;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class ValorantActivity extends Activity {
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService images=Executors.newFixedThreadPool(3);
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(16*1024*1024){
        protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    private LinearLayout panel;
    private LobbyActionsBar lobbyDisconnect;
    private UpdateUi updates;
    private TextView status,info;
    private Bridge bridge;
    private ValorantDemo demo;
    private PartyChatDialog partyChat;
    private ChatUnreadMonitor unread;
    private TextView lobbyChatButton;
    private String chatTarget="valorant",openChatTarget="";
    private void updateChatBadge(){ChatBadge.bind(lobbyChatButton,
        chatTarget.equals("valorant-pregame")?"Chat de la elección de agente":"Chat de la sala",unread.count(chatTarget));}
    private void lobbyChatControl(){
        chatTarget="valorant";
        lobbyChatButton=ChatBadge.button(this,true,this::showPartyChat);
        ChatBadge.addToLobby(panel,lobbyChatButton);updateChatBadge();
    }
    private void pregameChatControl(){
        chatTarget="valorant-pregame";
        lobbyChatButton=ChatBadge.button(this,true,this::showPregameChat);
        ChatBadge.addToLobby(panel,lobbyChatButton);updateChatBadge();
    }
    @Override public void onStart(){super.onStart();if(unread!=null)unread.resume();}
    @Override public void onStop(){if(unread!=null)unread.pause();if(partyChat!=null){partyChat.close();partyChat=null;}super.onStop();}
    private void showPartyChat(){
        showValorantChat("valorant","Chat de la sala","valPartyChat","valPartyChatSend");
    }
    private void showPregameChat(){
        showValorantChat("valorant-pregame","Chat de la elección de agente","valPregameChat","valPregameChatSend");
    }
    private void showValorantChat(String target,String title,String read,String write){
        if(partyChat!=null)partyChat.close();
        Bridge client=bridge;
        ValorantDemo preview=demo;
        if(client==null && preview==null)return;
        openChatTarget=target;unread.opened(target);
        partyChat=new PartyChatDialog(this,(action,a,b)->preview!=null?
            preview.send(action,a,b):client.send(action,a,b),title,read,write,()->{
                unread.dismissed(target);if(openChatTarget.equals(target))openChatTarget="";
            });
    }
    private InGameHistory inGameHistory;
    private boolean active,busy;
    private boolean played,demoSuspended;
    private boolean alertStarted,permissionAsked,notificationWarning;
    private String phaseSeen="",agentRole="";
    private long queueSince,selectDeadline;
    private TextView clockText;
    private TextView lockFooter;
    private final DraftCountdown selectClock=new DraftCountdown();
    private final Runnable clockTick=new Runnable(){
        public void run(){
            if(!active)return;
            if(clockText!=null){
                long ms=phaseSeen.equals("queue")?SystemClock.elapsedRealtime()-queueSince:
                    Math.max(0,selectDeadline-SystemClock.elapsedRealtime());
                long seconds=phaseSeen.equals("queue")?ms/1000:(ms+999)/1000;
                clockText.setText(phaseSeen.equals("queue")?
                    String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60):
                    String.format(java.util.Locale.ROOT,"%d s",seconds));
            }
            timer.postDelayed(this,250);
        }
    };
    private final java.util.ArrayDeque<Runnable> pending=new java.util.ArrayDeque<>();
    private String previous="";
    private JSONObject last;
    private final Runnable tick=()->poll();
    private ScrollView viewport;
    private int agentPage;
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        unread=new ChatUnreadMonitor(this,"valorant",this::updateChatBadge);
        if(getIntent().getBooleanExtra("demo",false)){
            try(BufferedReader in=new BufferedReader(new InputStreamReader(getAssets().open("valorant/catalog.json"),"UTF-8"))){
                StringBuilder json=new StringBuilder();String line;
                while((line=in.readLine())!=null)json.append(line);
                demo=new ValorantDemo(json.toString());
                WidgetDemo.attach(this,demo);
                try(java.util.Scanner roles=new java.util.Scanner(getAssets().open("valorant/agent-roles.json"),"UTF-8").useDelimiter("\\A")){
                    demo.setAgentRoles(new JSONObject(roles.next()));
                }
            }catch(Exception e){
                Toast.makeText(this,Language.t("No se pudo cargar la demo."),Toast.LENGTH_LONG).show();
                finish();return;
            }
        }else {bridge=QueueAlerts.connection;ConnectionWidget.selectGame(this,ConnectionWidget.VAL);}
        ScrollView scroll=new ScrollView(this);
        viewport=scroll;
        scroll.setBackground(new ValorantStyle.Backdrop());
        panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16),dp(20),dp(16),dp(20));
        scroll.addView(panel);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Rift.INK);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        AppHeader bar=new AppHeader(this,()->{inGameHistory=null;if(last!=null)render(last);},true);
        root.addView(bar,-1,-2);
        lobbyDisconnect=new LobbyActionsBar(this,this::finish,this::checkLobbyUpdates,this::disconnectLobbyApp);
        root.addView(lobbyDisconnect,-1,-2);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        lockFooter=tileText(Language.t("Fijar agente"),16,ValorantStyle.BASE);
        lockFooter.setGravity(Gravity.CENTER);lockFooter.setBackground(ValorantStyle.frame(ValorantStyle.RED,ValorantStyle.RED,dp(8)));
        LinearLayout.LayoutParams footer=new LinearLayout.LayoutParams(-1,dp(48));
        footer.setMargins(dp(16),dp(6),dp(16),dp(10));root.addView(lockFooter,footer);
        lockFooter.setVisibility(View.GONE);
        setContentView(root);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
            if(b-t!=ob-ot && last!=null && "select".equals(last.optString("phase")))
                v.post(()->{if(last!=null)render(last);});
        });
    }
    @Override public void onResume(){super.onResume();active=true;if(updates!=null)updates.resume();if(demoSuspended)return;if(bridge!=null)Bridge.startHeartbeat(bridge);if(demo!=null)ConnectionMonitor.demo(true);timer.post(tick);timer.post(clockTick);}
    @Override public void onPause(){active=false;if(updates!=null)updates.pause();Bridge.pauseHeartbeat();if(demo!=null)ConnectionMonitor.demo(false);timer.removeCallbacks(tick);timer.removeCallbacks(clockTick);super.onPause();}
    @Override public void onDestroy(){if(unread!=null)unread.close();if(updates!=null)updates.close();WidgetDemo.detach(demo);timer.removeCallbacks(tick);timer.removeCallbacks(clockTick);worker.shutdownNow();images.shutdownNow();super.onDestroy();}
    private void checkLobbyUpdates(){
        if(updates==null){updates=new UpdateUi(this);updates.resume();}
        updates.checkFromLobby(bridge);
    }
    private TextView label(String s,int size,int color){
        TextView t=Rift.text(this,s,size,color);t.setPadding(0,dp(8),0,dp(8));panel.addView(t);return t;
    }
    private void button(String text,Runnable action){
        Button b=new Button(this);b.setText(Language.t(text));b.setTextColor(Rift.GOLD);
        Rift.buttonStyle(b,false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.topMargin=dp(6);
        panel.addView(b,lp);b.setOnClickListener(v->action.run());
    }
    private void poll(){
        if(!active || demoSuspended)return;
        if(bridge==null && demo==null){finish();return;}
        if(!busy)send("valState",null,null,data->{
            if(demoSuspended)return;
            if(data.has("error")){if(info!=null)info.setText(data.optString("error"));else{
                panel.removeAllViews();label("RemoteQueue",30,Rift.GOLD);
                info=label(data.optString("error"),16,Rift.IVORY);
                button("Volver a juegos",this::finish);
            }}else{
                String phase=data.optString("phase");
                if(!phase.equals(phaseSeen)){
                    if(phase.equals("queue"))queueSince=SystemClock.elapsedRealtime();
                    if(phase.equals("select")){
                        agentPage=0;
                        if(demo==null)ValorantAlerts.found(this,data.optString("match"));
                    }
                    if(!phase.equals("select"))selectClock.clear();
                    if(!phase.equals("queue") && !phase.equals("select") && alertStarted){
                        ValorantAlerts.stop(this);alertStarted=false;
                    }
                    phaseSeen=phase;
                }
                if(phase.equals("queue") && data.has("queueElapsedMs"))
                    queueSince=Math.max(1,SystemClock.elapsedRealtime()-data.optLong("queueElapsedMs"));
                long ns=data.optLong("remaining",-1);
                selectDeadline=phase.equals("select")?selectClock.update(data.optString("match","select"),
                    ns<0?-1:ns/1000000,SystemClock.elapsedRealtime()):0;
                if(phase.equals("queue"))ensureQueueAlerts();
                JSONObject signature;
                try{signature=new JSONObject(data.toString());signature.remove("remaining");signature.remove("queueElapsedMs");}
                catch(JSONException e){signature=data;}
                if(!previous.equals(signature.toString())){previous=signature.toString();render(data);}
            }
        });
        timer.removeCallbacks(tick);timer.postDelayed(tick,1800);
    }
    private void ensureQueueAlerts(){
        if(alertStarted || !active || !backgroundAlertsEnabled())return;
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            if(!permissionAsked){
                permissionAsked=true;requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},83);
            }
            return;
        }
        if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
            if(!notificationWarning){
                notificationWarning=true;
                Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();
            }
            return;
        }
        if(demo!=null)return;
        ValorantAlerts.watch(this);
        alertStarted=ValorantAlerts.start(this);
    }
    private void searchWithAlerts(){
        if(demo==null && backgroundAlertsEnabled() && Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED && !permissionAsked){
            permissionAsked=true;requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},84);return;
        }
        beginSearch();
    }
    private void beginSearch(){
        if(demo==null && backgroundAlertsEnabled() && getSystemService(NotificationManager.class).areNotificationsEnabled()){
            ValorantAlerts.watch(this);alertStarted=ValorantAlerts.start(this);
        }
        played=false;
        send("valQueue",null,null,data->{
            if(data.has("error")){
                if(demo==null){ValorantAlerts.stop(this);alertStarted=false;}
                Toast.makeText(this,data.optString("error"),Toast.LENGTH_LONG).show();
            }
        });
    }
    private boolean backgroundAlertsEnabled(){
        return demo!=null?WidgetDemo.valorantAlerts():ValorantAlerts.enabled(this);
    }
    private void setBackgroundAlerts(boolean enabled){
        if(demo!=null)WidgetDemo.valorantAlerts(enabled);
        else{
            ValorantAlerts.setEnabled(this,enabled);
            if(!enabled)alertStarted=false;
            else if("queue".equals(phaseSeen))ensureQueueAlerts();
        }
        previous="";if(active){timer.removeCallbacks(tick);timer.post(tick);}
    }
    private void backgroundAlertSettings(){
        boolean enabled=backgroundAlertsEnabled();
        new AlertDialog.Builder(this).setIcon(enabled?R.drawable.notification_on:R.drawable.notification_off)
            .setMessage(Language.t("Recibe avisos de partida cuando la app esté en segundo plano.")+
                (demo!=null?"\n\n"+Language.t("Demo · Acción simulada"):""))
            .setPositiveButton(Language.t("Cerrar"),null).show();
    }
    private void toggleBackgroundAlerts(){
        boolean enabled=backgroundAlertsEnabled();
        if(!enabled && Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},85);return;
        }
        if(!enabled && !getSystemService(NotificationManager.class).areNotificationsEnabled()){
            Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();return;
        }
        setBackgroundAlerts(!enabled);ConnectionWidget.updateAll(this);
    }
    private void alertControls(){
        panel.addView(new AlertControls(this,true,this::backgroundAlertsEnabled,this::toggleBackgroundAlerts,
            ()->AlertControls.toggleSound(this),this::backgroundAlertSettings),-1,-2);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==12){if(updates!=null)updates.permissionResult();return;}
        if(code==85){
            if(results.length>0 && results[0]==0)setBackgroundAlerts(true);
            else Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();
            return;
        }
        if(code==84){
            if(results.length==0 || results[0]!=0){
                ValorantAlerts.setEnabled(this,false);
                Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();
            }
            beginSearch();return;
        }
        if(code==83 && results.length>0 && results[0]==0 && phaseSeen.equals("queue"))ensureQueueAlerts();
        else if(code==83){
            if(demo==null)ValorantAlerts.setEnabled(this,false);
            previous="";
            Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();
        }
    }
    private void send(String action,Object a,Object b,Consumer<JSONObject> callback){
        if(bridge==null && demo==null)return;
        if(busy){
            if(!action.equals("valState") && pending.size()<4)pending.add(()->send(action,a,b,callback));
            return;
        }
        busy=true;
        worker.execute(()->{
            JSONObject reply;
            try{reply=demo!=null?demo.send(action,a,b):bridge.send(action,a,b);}catch(Exception e){
                if(bridge!=null)ConnectionMonitor.transportFailure(bridge);
                reply=new JSONObject();
                try{reply.put("error","Sin respuesta del PC");}catch(JSONException ignored){}
            }
            JSONObject data=reply;
            runOnUiThread(()->{
                if(isFinishing() || isDestroyed())return;
                busy=false;
                if(bridge!=null && bridge.isRevoked()){
                    setResult(Bridge.RESULT_PC_REVOKED);finish();return;
                }
                if(callback!=null)callback.accept(data);
                else if(data.has("error"))Toast.makeText(this,data.optString("error"),Toast.LENGTH_LONG).show();
                if(!busy && !pending.isEmpty())pending.remove().run();
                if(!action.equals("valState") && active){timer.removeCallbacks(tick);timer.post(tick);}
            });
        });
    }
    private TextView heading(String text,int size,int color){
        TextView t=Rift.text(this,Language.t(text),size,color);
        t.setTypeface(Typeface.create("sans-serif",size>=22?Typeface.BOLD:Typeface.NORMAL));
        t.setPadding(0,dp(5),0,dp(5));panel.addView(t);return t;
    }
    private void gap(int height){panel.addView(new View(this),-1,dp(height));}
    private TextView action(String text,boolean primary,Runnable run){
        TextView t=Rift.text(this,Language.t(text),16,primary?ValorantStyle.BASE:ValorantStyle.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);t.setGravity(Gravity.CENTER);
        t.setBackground(ValorantStyle.frame(primary?ValorantStyle.RED:ValorantStyle.PANEL,
            primary?ValorantStyle.RED:ValorantStyle.LINE,dp(8)));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(8);
        panel.addView(t,lp);t.setOnClickListener(v->run.run());return t;
    }
    private void secondaryPair(String first,Runnable a,String second,Runnable b){
        LinearLayout row=new LinearLayout(this);panel.addView(row);
        String[] names={first,second};Runnable[] actions={a,b};
        for(int i=0;i<2;i++){
            TextView t=tileText(Language.t(names[i]),14,ValorantStyle.WHITE);
            t.setGravity(Gravity.CENTER);t.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,ValorantStyle.LINE,dp(8)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
            lp.setMargins(i==0?0:dp(4),dp(8),i==0?dp(4):0,0);row.addView(t,lp);
            Runnable run=actions[i];t.setOnClickListener(v->run.run());
        }
    }
    private void backLink(){
        TextView t=tileText(Language.t(demo!=null?"Salir de la demo":"Volver a juegos"),13,ValorantStyle.MUTED);
        t.setGravity(Gravity.CENTER);panel.addView(t,-1,dp(42));t.setOnClickListener(v->finish());
    }
    private void invite(){
        send("valFriends",null,null,r->{
            if(r.has("error")){Toast.makeText(this,r.optString("error"),Toast.LENGTH_LONG).show();return;}
            JSONArray friends=r.optJSONArray("friends");
            if(friends!=null)ValorantFriendsPicker.show(this,r,
                callback->send("valFriends",null,null,callback),
                f->send("valInvite",f.optString("id"),null,null));
        });
    }
    private void collection(){
        send("valCollection",null,null,r->{
            if(r.has("error")){Toast.makeText(this,r.optString("error"),Toast.LENGTH_LONG).show();return;}
            skinCollection(r.optJSONArray("weapons"));
        });
    }
    private TextView tileText(String text,int size,int color){
        TextView t=Rift.text(this,text,size,color);
        t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;
    }
    private View memberCard(JSONObject p,boolean self,JSONObject agent){
        FrameLayout card=new FrameLayout(this);
        card.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,self?ValorantStyle.RED:ValorantStyle.LINE,dp(8)));
        card.setClipToOutline(true);
        if(p!=null && !p.optString("cardImage").isEmpty()){
            ImageView banner=new ImageView(this);banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.setAlpha(.32f);card.addView(banner,new FrameLayout.LayoutParams(-1,-1));load(banner,p.optString("cardImage"));
        }
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8),dp(6),dp(8),dp(6));
        card.addView(row,new FrameLayout.LayoutParams(-1,-1));
        ImageView icon=new ImageView(this);icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setBackground(ValorantStyle.frame(ValorantStyle.BASE,ValorantStyle.LINE,dp(5)));icon.setClipToOutline(true);
        LinearLayout portrait=new LinearLayout(this);
        portrait.setOrientation(LinearLayout.VERTICAL);portrait.setGravity(Gravity.CENTER);
        portrait.addView(icon,dp(38),dp(42));
        if(p!=null && agent==null && p.optInt("level")>0){
            TextView badge=Rift.text(this,String.valueOf(p.optInt("level")),10,ValorantStyle.WHITE);
            badge.setGravity(Gravity.CENTER);portrait.addView(badge);
        }
        row.addView(portrait,dp(38),-2);
        if(p!=null){
            if(agent!=null)load(icon,agent.optString("image"));
            else if(!p.optString("cardIcon").isEmpty())load(icon,p.optString("cardIcon"));
            else if(!p.optString("cardImage").isEmpty())load(icon,p.optString("cardImage"));
        }
        LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(dp(7),0,0,0);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        String name=p==null?Language.t("Espacio libre"):p.optString("name");
        if(name.isEmpty())name=Language.t(self?"Tú":"Aliado");
        TextView title=tileText(name,14,ValorantStyle.WHITE);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(title);
        String sub=p==null?"+":agent!=null?agent.optString("name")+" · "+selectionState(p.optString("state")):
            p.optString("state").isEmpty()?Language.t("Listo"):selectionState(p.optString("state"));
        TextView detail=Rift.text(this,sub,11,self?ValorantStyle.RED:ValorantStyle.MUTED);
        detail.setTypeface(Typeface.DEFAULT);
        detail.setSingleLine();detail.setEllipsize(android.text.TextUtils.TruncateAt.END);text.addView(detail);
        return card;
    }
    private void roster(JSONArray members,String self,JSONArray agents){
        LinearLayout row=null;
        int count=agents==null?5:Math.min(5,members==null?0:members.length());
        for(int i=0;i<count;i++){
            if(i%2==0){row=new LinearLayout(this);panel.addView(row);}
            JSONObject p=members==null?null:members.optJSONObject(i);
            JSONObject agent=p==null?null:find(agents,p.optString("agent"));
            View card=memberCard(p,p!=null && self.equals(p.optString("id")),agent);
            if(agents==null && p!=null && !self.equals(p.optString("id")) && !p.optString("profile").isEmpty()){
                TextView more=tileText("⋮",18,ValorantStyle.WHITE);more.setGravity(Gravity.CENTER);
                more.setContentDescription(Language.t("Ver historial y rango")+" · "+p.optString("name"));
                ((FrameLayout)card).addView(more,new FrameLayout.LayoutParams(dp(28),dp(40),Gravity.END|Gravity.CENTER_VERTICAL));
                card.setPadding(0,0,dp(26),0);
                more.setOnClickListener(v->{
                    PopupMenu menu=new PopupMenu(this,v);
                    menu.getMenu().add(Language.t("Ver historial y rango"));
                    menu.setOnMenuItemClickListener(item->{HistoryActivity.openProfile(this,true,demo!=null,
                        p.optString("profile"),p.optString("name"));return true;});
                    menu.show();
                });
            }
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(68),1);
            lp.setMargins(0,dp(4),dp(6),dp(4));row.addView(card,lp);
            if(i==count-1 && i%2==0)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        }
    }
    private void render(JSONObject data){
        lobbyChatButton=null;
        String chatPhase=data.optString("phase");
        String selectedChat=chatPhase.equals("lobby") || chatPhase.equals("queue")?"valorant":
            chatPhase.equals("select")?"valorant-pregame":"";
        unread.select(selectedChat,(action,a,b)->{
            ValorantDemo preview=demo;Bridge client=bridge;
            if(selectedChat.equals("valorant-pregame"))action="valPregameChat";
            else if(selectedChat.equals("valorant"))action="valPartyChat";
            if(preview!=null)return preview.send(action,a,b);
            return client==null?null:client.send(action,a,b);
        });
        WidgetSummary.rememberMode(this,data.optString("queue"));
        if(demo==null)ConnectionWidget.publish(this,ConnectionWidget.VAL,data.optString("phase"),0);
        last=data;panel.removeAllViews();clockText=null;
        if(lockFooter!=null){lockFooter.setVisibility(View.GONE);lockFooter.setOnClickListener(null);}
        String phase=data.optString("phase");
        if(partyChat!=null && !chatPhase.equals(openChatTarget)){
            partyChat.close();partyChat=null;openChatTarget="";
        }
        lobbyDisconnect.setAvailable(phase.equals("lobby"));
        if(!phase.equals("game"))inGameHistory=null;
        status=heading(phase.equals("game")?"En partida":phase.equals("select")?"Elección de agente":
            phase.equals("queue")?"En cola":"Sala",28,ValorantStyle.WHITE);
        View accent=new View(this);accent.setBackgroundColor(ValorantStyle.RED);panel.addView(accent,dp(42),dp(3));
        gap(8);info=heading("",14,ValorantStyle.MUTED);
        if(phase.equals("game")){
            played=true;info.setText(Language.t("Partida en curso"));
            action("Buscar actualizaciones",false,()->{if(updates!=null)updates.check(true);});
            action("Historial y rango",false,()->HistoryActivity.open(this,true,demo!=null));
            if(inGameHistory==null)inGameHistory=new InGameHistory(this,true,demo!=null);
            panel.addView(inGameHistory,-1,-2);
            if(demo!=null)action("Finalizar partida de prueba",true,()->send("valDemoFinish",null,null,null));
            else action("Desconectar",false,this::disconnect);
        }else if(phase.equals("select")){
            renderSelection(data);
        }else if(phase.equals("queue")){
            info.setText(Language.t("Buscando partida"));
            heading(modeName(data.optString("queue")),18,ValorantStyle.WHITE);
            FrameLayout radar=new FrameLayout(this);panel.addView(radar,-1,dp(240));
            radar.addView(new ValorantStyle.Radar(this),new FrameLayout.LayoutParams(-1,-1));
            clockText=tileText("00:00",38,ValorantStyle.WHITE);clockText.setGravity(Gravity.CENTER);
            radar.addView(clockText,new FrameLayout.LayoutParams(-1,dp(62),Gravity.CENTER));
            if("competitive".equals(data.optString("queue")))panel.addView(new QueueRankCard(this,true,demo!=null,bridge,0),-1,-2);
            action("Cancelar búsqueda",false,()->send("valCancel",null,null,null));
            lobbyChatControl();
            alertControls();
            action("Historial y rango",false,()->HistoryActivity.openQueue(this,true,demo));
            action("Colección de aspectos",false,this::collection);
            if(demo==null)action("Ajustar aviso permanente",false,()->ValorantAlerts.watchNotificationSettings(this));
        }else{
            info.setText(Language.t("Organiza tu equipo y busca partida."));
            alertControls();
            JSONArray queues=data.optJSONArray("queues");
            TextView mode=tileText(Language.t("Modo de juego")+"  ·  "+modeName(data.optString("queue"))+"  ▾",16,ValorantStyle.WHITE);
            mode.setPadding(dp(12),0,dp(12),0);mode.setGravity(Gravity.CENTER_VERTICAL);
            mode.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,ValorantStyle.LINE,dp(8)));
            panel.addView(mode,-1,dp(54));
            if(queues!=null && data.optBoolean("owner"))mode.setOnClickListener(v->showModes(queues,data.optString("queue")));
            if("competitive".equals(data.optString("queue")))panel.addView(new QueueRankCard(this,true,demo!=null,bridge,0,true),-1,-2);
            JSONArray members=data.optJSONArray("members");
            heading(Language.t("Tu equipo")+"  ("+(members==null?0:members.length())+"/5)",18,ValorantStyle.WHITE);
            roster(members,data.optString("self"),null);
            if(demo!=null && data.has("invited"))heading(Language.t("Invitación de ")+data.optString("invited"),14,ValorantStyle.MUTED);
            action(played?"Jugar de nuevo":"Buscar partida",true,this::searchWithAlerts);
            secondaryPair("Invitar amigos",this::invite,"Colección de aspectos",this::collection);
            lobbyChatControl();
        }
        backLink();
        if(phase.equals("lobby"))action("Historial y rango",false,()->HistoryActivity.open(this,true,demo!=null));
    }
    private void renderSelection(JSONObject data){
        if(!data.optBoolean("pickReady",true))info.setText(Language.t("Espera unos segundos antes de elegir agente"));
        JSONObject map=data.optJSONObject("map");
        FrameLayout banner=new FrameLayout(this);
        banner.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,ValorantStyle.LINE,dp(8)));
        banner.setClipToOutline(true);panel.addView(banner,-1,dp(115));
        if(map!=null){
            ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.addView(image,new FrameLayout.LayoutParams(-1,-1));load(image,map.optString("image"));
        }
        LinearLayout overlay=new LinearLayout(this);overlay.setGravity(Gravity.CENTER_VERTICAL);
        overlay.setPadding(dp(10),0,dp(10),0);overlay.setBackgroundColor(0xb5101319);
        banner.addView(overlay,new FrameLayout.LayoutParams(-1,dp(36),Gravity.BOTTOM));
        TextView mapName=tileText(Language.t("Mapa")+" · "+(map==null?Language.t("Desconocido"):map.optString("name")),16,ValorantStyle.WHITE);
        overlay.addView(mapName,new LinearLayout.LayoutParams(0,-2,1));
        if(data.has("remaining") && !data.isNull("remaining")){
            clockText=tileText("",18,ValorantStyle.RED);overlay.addView(clockText);
        }
        JSONArray team=data.optJSONArray("team"),agents=data.optJSONArray("agents");
        heading("Tu equipo",18,ValorantStyle.WHITE);
        compactRoster(team,data.optString("self"),agents);
        pregameChatControl();
        heading("Filtrar por rol",16,ValorantStyle.MUTED);
        LinearLayout tabs=new LinearLayout(this);panel.addView(tabs);
        for(String role:ValorantAgents.ROLES){
            TextView tab=tileText(Language.t(agentRoleLabel(role)),11,role.equals(agentRole)?ValorantStyle.BASE:ValorantStyle.WHITE);
            tab.setGravity(Gravity.CENTER);tab.setSingleLine();tab.setPadding(0,0,0,0);
            tab.setBackground(ValorantStyle.frame(role.equals(agentRole)?ValorantStyle.RED:ValorantStyle.PANEL,
                role.equals(agentRole)?ValorantStyle.RED:ValorantStyle.LINE,dp(18)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(36),1);lp.rightMargin=dp(2);
            tabs.addView(tab,lp);
            tab.setOnClickListener(v->{agentRole=role;agentPage=0;render(data);});
        }
        java.util.Set<String> occupied=new java.util.HashSet<>();
        JSONObject self=null;
        for(int i=0;team!=null && i<team.length();i++){
            JSONObject player=team.optJSONObject(i);
            if(data.optString("self").equals(player.optString("id")))self=player;
            else if("locked".equals(player.optString("state")))occupied.add(player.optString("agent"));
        }
        java.util.List<JSONObject> items=ValorantAgents.filter(agents,agentRole);
        int columns=Math.max(3,Math.min(6,getResources().getConfiguration().screenWidthDp/60));
        int space=Math.max(0,ScreenSpace.remaining(panel,viewport,getResources().getConfiguration().screenHeightDp-110)-dp(42));
        int minimum=dp(60);
        int rows=Math.max(1,space/minimum);
        if(items.size()>rows*columns)rows=Math.max(1,(space-dp(42))/minimum);
        int pageSize=rows*columns;
        int pages=Math.max(1,(items.size()+pageSize-1)/pageSize);
        agentPage=Math.min(agentPage,pages-1);
        int start=agentPage*pageSize,end=Math.min(items.size(),start+pageSize);
        int tileHeight=Math.min(dp(78),Math.max(minimum, (space-(pages>1?dp(42):0))/rows));
        LinearLayout row=null;
        for(int i=start;i<end;i++){
            if((i-start)%columns==0){row=new LinearLayout(this);panel.addView(row);}
            JSONObject item=items.get(i);
            boolean available=item.optBoolean("available",true) && !occupied.contains(item.optString("id"));
            boolean selected=self!=null && self.optString("agent").equals(item.optString("id"));
            LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);tile.setPadding(dp(3),dp(4),dp(3),dp(4));
            tile.setBackground(ValorantStyle.frame(selected?ValorantStyle.DARK_RED:ValorantStyle.PANEL,
                selected?ValorantStyle.RED:ValorantStyle.LINE,dp(7)));
            FrameLayout portrait=new FrameLayout(this);
            tile.addView(portrait,-1,Math.max(dp(24),tileHeight-dp(25)));
            ImageView icon=new ImageView(this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setAlpha(available?1f:.38f);portrait.addView(icon,new FrameLayout.LayoutParams(-1,-1));load(icon,item.optString("image"));
            if(!available){
                TextView lock=tileText("🔒",9,ValorantStyle.MUTED);
                portrait.addView(lock,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
            }
            TextView name=tileText(item.optString("name"),11,ValorantStyle.WHITE);
            name.setGravity(Gravity.CENTER);name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(name);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,tileHeight-dp(4),1);
            lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(tile,lp);
            if(data.optBoolean("pickReady",true) && available && (self==null || !"locked".equals(self.optString("state"))))
                tile.setOnClickListener(v->send("valSelect",item.optString("id"),null,null));
        }
        if((end-start)%columns!=0 && row!=null)for(int j=(end-start)%columns;j<columns;j++){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,tileHeight-dp(4),1);
            lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(new View(this),lp);
        }
        if(pages>1){
            LinearLayout nav=new LinearLayout(this);panel.addView(nav,-1,dp(40));
            TextView prev=tileText("‹",20,ValorantStyle.WHITE),next=tileText("›",20,ValorantStyle.WHITE);
            TextView page=tileText((agentPage+1)+" / "+pages,14,ValorantStyle.MUTED);
            for(TextView t:new TextView[]{prev,page,next}){t.setGravity(Gravity.CENTER);nav.addView(t,new LinearLayout.LayoutParams(0,-1,1));}
            prev.setEnabled(agentPage>0);next.setEnabled(agentPage+1<pages);
            prev.setContentDescription(Language.t("Volver"));next.setContentDescription(Language.t("Siguiente"));
            prev.setOnClickListener(v->{agentPage--;render(data);});next.setOnClickListener(v->{agentPage++;render(data);});
        }
        if(self!=null && "selected".equals(self.optString("state")) && lockFooter!=null){
            String agent=self.optString("agent");lockFooter.setVisibility(View.VISIBLE);
            lockFooter.setEnabled(data.optBoolean("pickReady",true));
            lockFooter.setText(Language.t("Fijar agente"));
            lockFooter.setOnClickListener(v->send("valLock",agent,null,null));
        }
    }
    private void compactRoster(JSONArray team,String self,JSONArray agents){
        LinearLayout row=new LinearLayout(this);panel.addView(row);
        for(int i=0;team!=null && i<Math.min(5,team.length());i++){
            JSONObject player=team.optJSONObject(i),agent=find(agents,player.optString("agent"));
            boolean mine=self.equals(player.optString("id"));
            FrameLayout card=new FrameLayout(this);
            card.setBackground(ValorantStyle.frame(ValorantStyle.PANEL,mine?ValorantStyle.RED:ValorantStyle.LINE,dp(6)));
            card.setClipToOutline(true);
            if(!player.optString("cardImage").isEmpty()){
                ImageView banner=new ImageView(this);banner.setAlpha(.3f);
                banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(banner,new FrameLayout.LayoutParams(-1,-1));load(banner,player.optString("cardImage"));
            }
            LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);col.setGravity(Gravity.CENTER);
            card.addView(col,new FrameLayout.LayoutParams(-1,-1));
            ImageView icon=new ImageView(this);col.addView(icon,dp(38),dp(38));
            if(agent!=null)load(icon,agent.optString("image"));
            else if(!player.optString("cardIcon").isEmpty())load(icon,player.optString("cardIcon"));
            TextView name=tileText(mine?Language.t("Tú"):player.optString("name",Language.t("Aliado")),10,
                mine?ValorantStyle.RED:ValorantStyle.WHITE);
            name.setGravity(Gravity.CENTER);name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(name,-1,-2);
            if(agent!=null){
                TextView selected=Rift.text(this,agent.optString("name"),10,ValorantStyle.MUTED);
                selected.setTypeface(Typeface.DEFAULT);selected.setGravity(Gravity.CENTER);selected.setSingleLine();col.addView(selected);
            }
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(78),1);
            lp.setMargins(0,dp(4),dp(4),dp(4));row.addView(card,lp);
        }
    }
    private void disconnect(){
        setResult(RESULT_FIRST_USER);finish();
    }
    private void disconnectLobbyApp(){
        if(demo==null){disconnect();return;}
        WidgetDemo.detach(demo);
        demoSuspended=true;lobbyDisconnect.setAvailable(false);timer.removeCallbacks(tick);timer.removeCallbacks(clockTick);ConnectionMonitor.demo(false);
        panel.removeAllViews();clockText=null;lockFooter.setVisibility(View.GONE);
        heading("App desconectada",28,ValorantStyle.WHITE);
        heading("La sala se conserva.",16,ValorantStyle.MUTED);
        action("Reconectar app",true,()->{
            demoSuspended=false;WidgetDemo.attach(this,demo);ConnectionMonitor.demo(true);previous="";timer.post(tick);timer.post(clockTick);
        });
    }
    private String selectionState(String state){
        switch(state){
            case "selected":return Language.t("Preseleccionado");
            case "locked":return Language.t("Fijado");
            case "empty":return Language.t("Sin elegir");
            default:return state;
        }
    }
    static String modeName(String queue){
        switch(queue.toLowerCase(java.util.Locale.ROOT)){
            case "unrated":return Language.t("Sin clasificación");
            case "competitive":return Language.t("Competitivo");
            case "swiftplay":return "Swiftplay";
            case "spikerush":return "Spike Rush";
            case "deathmatch":return Language.t("Combate a muerte");
            case "ggteam":return Language.t("Escalada de armas");
            case "hurm":return Language.t("Combate a muerte por equipos");
            case "premier":return "Premier";
            case "skirmish2v2":return "Skirmish: 2v2";
            case "training":return Language.t("Entrenamiento básico");
            case "custom":return Language.t("Partida personalizada");
            case "abilitydraftarena":return "Gauntlet: Glitched";
            case "dodgeball":return "Knockout";
            case "fortcollins":return "Retake";
            case "valaram":return "All Random One Site";
            default:return queue;
        }
    }
    private void showModes(JSONArray queues,String selected){
        java.util.Set<String> available=new java.util.LinkedHashSet<>();
        for(int i=0;i<queues.length();i++)available.add(queues.optString(i));
        java.util.Set<String> remaining=new java.util.LinkedHashSet<>(available);
        ScrollView scroll=new ScrollView(this);
        LinearLayout groups=new LinearLayout(this);
        groups.setOrientation(LinearLayout.VERTICAL);
        groups.setPadding(dp(12),dp(8),dp(12),dp(12));
        scroll.setBackground(new Rift(this));
        scroll.addView(groups);
        Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        String[][] sections={{"Núcleo","unrated","competitive","swiftplay","premier"},
            {"Tiempo limitado"},{"Calentamiento","skirmish2v2","deathmatch","training"},
            {"Arcade","hurm","spikerush","ggteam"},{"Personalizada","custom"}};
        for(String[] section:sections)
            for(int i=1;i<section.length;i++)remaining.remove(section[i]);
        for(int s=0;s<sections.length;s++){
            java.util.List<String> entries=new java.util.ArrayList<>();
            for(int i=1;i<sections[s].length;i++){
                String key=sections[s][i];
                entries.add(key);remaining.remove(key);
            }
            if(s==1){
                for(String key:new String[]{"abilitydraftarena","dodgeball","fortcollins","valaram","newmap"})
                    if(remaining.remove(key))entries.add(key);
                for(String key:remaining)entries.add(key);
                remaining.clear();
            }
            TextView heading=Rift.text(this,Language.t(sections[s][0]).toUpperCase(java.util.Locale.ROOT),24,Rift.IVORY);
            heading.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD));
            heading.setPadding(dp(3),dp(14),0,dp(8));
            groups.addView(heading);
            if(entries.isEmpty()){
                TextView empty=Rift.text(this,Language.t("Sin modos disponibles"),14,0xff82939b);
                empty.setPadding(dp(12),dp(10),0,dp(10));
                groups.addView(empty);
            }
            for(String key:entries){
                boolean enabled=available.contains(key),active=key.equals(selected);
                LinearLayout row=new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12),0,dp(8),0);
                row.setBackground(Rift.queueRow(active));
                TextView name=Rift.text(this,modeName(key).toUpperCase(java.util.Locale.ROOT),16,
                    enabled?Rift.IVORY:0xff82939b);
                row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                if(active){
                    TextView check=Rift.text(this,"✓",26,Rift.IVORY);
                    row.addView(check);
                }else if(!enabled){
                    ImageView lock=new ImageView(this);
                    lock.setImageResource(android.R.drawable.ic_lock_lock);
                    lock.setColorFilter(0xff82939b);
                    row.addView(lock,dp(22),dp(22));
                }
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(40));
                lp.topMargin=dp(4);groups.addView(row,lp);
                if(enabled)row.setOnClickListener(v->{
                    dialog.dismiss();
                    if(!active)send("valQueueType",key,null,null);
                });
            }
        }
        Button cancel=new Button(this);
        cancel.setText(Language.t("Volver"));Rift.buttonStyle(cancel,false);
        cancel.setOnClickListener(v->dialog.dismiss());
        LinearLayout content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);content.setBackground(new Rift(this));
        content.addView(cancel,-1,-2);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        dialog.setContentView(content);
        dialog.show();
        Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(getResources().getDisplayMetrics().widthPixels-dp(32),
                (int)(getResources().getDisplayMetrics().heightPixels*.85f));
        }
    }
    private void skinCollection(JSONArray weapons){
        if(weapons==null)return;
        Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new Rift(this));root.setPadding(dp(12),dp(10),dp(12),dp(10));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=Rift.text(this,Language.t("Colección de aspectos"),22,Rift.GOLD);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        Button close=new Button(this);close.setText(Language.t("Cerrar"));Rift.buttonStyle(close,false);
        close.setOnClickListener(v->dialog.dismiss());header.addView(close);root.addView(header);
        ScrollView scroll=new ScrollView(this);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        renderWeapons(content,weapons);
        dialog.setContentView(root);dialog.show();
        Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(getResources().getDisplayMetrics().widthPixels-dp(16),
                (int)(getResources().getDisplayMetrics().heightPixels*.92f));
        }
    }
    private String weaponCategory(String category){
        switch(category){
            case "Pistols":return Language.t("Armas cortas");
            case "SMGs":return "SMG";
            case "Shotguns":return Language.t("Escopetas");
            case "Rifles":return "Rifles";
            case "Sniper Rifles":return Language.t("Fusiles de precisión");
            case "Heavy Weapons":return Language.t("Armas pesadas");
            case "Melee":return Language.t("Cuerpo a cuerpo");
            default:return category;
        }
    }
    private void renderWeapons(LinearLayout content,JSONArray weapons){
        content.removeAllViews();
        java.util.LinkedHashSet<String> categories=new java.util.LinkedHashSet<>(java.util.Arrays.asList(
            "Pistols","SMGs","Shotguns","Rifles","Sniper Rifles","Heavy Weapons","Melee"));
        for(int i=0;i<weapons.length();i++)categories.add(weapons.optJSONObject(i).optString("category"));
        for(String category:categories){
            java.util.ArrayList<JSONObject> group=new java.util.ArrayList<>();
            for(int i=0;i<weapons.length();i++){
                JSONObject weapon=weapons.optJSONObject(i);
                if(category.equals(weapon.optString("category")))group.add(weapon);
            }
            if(group.isEmpty())continue;
            TextView title=Rift.text(this,weaponCategory(category).toUpperCase(java.util.Locale.ROOT),18,Rift.GOLD);
            title.setPadding(dp(3),dp(14),0,dp(5));content.addView(title);
            LinearLayout row=null;
            for(int i=0;i<group.size();i++){
                if(i%2==0){
                    row=new LinearLayout(this);content.addView(row,new LinearLayout.LayoutParams(-1,-2));
                }
                JSONObject weapon=group.get(i);
                LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(5),dp(5),dp(5),dp(6));
                card.setBackground(Rift.frame(0xff122633,0xff385665,dp(1)));
                ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                card.addView(image,-1,dp(72));load(image,weapon);
                TextView name=Rift.text(this,weapon.optString("weaponName"),16,Rift.IVORY);
                card.addView(name);
                TextView skin=Rift.text(this,weapon.optString("name"),12,Rift.GOLD);
                skin.setMaxLines(2);card.addView(skin);
                card.setOnClickListener(v->send("valWeaponSkins",weapon.optString("weapon"),null,data->{
                    if(data.has("error")){Toast.makeText(this,data.optString("error"),Toast.LENGTH_LONG).show();return;}
                    showWeaponSkins(weapon, data.optJSONArray("skins"),content);
                }));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(card,lp);
                if(i==group.size()-1 && i%2==0)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
            }
        }
    }
    private void showWeaponSkins(JSONObject weapon,JSONArray skins,LinearLayout content){
        if(skins==null)return;
        java.util.ArrayList<JSONObject> items=new java.util.ArrayList<>();
        for(int i=0;i<skins.length();i++)items.add(skins.optJSONObject(i));
        items.sort((a,b)->{
            int available=Boolean.compare(b.optBoolean("available"),a.optBoolean("available"));
            return available!=0?available:Boolean.compare(b.optBoolean("equipped"),a.optBoolean("equipped"));
        });
        ListView list=new ListView(this);
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return items.size();}
            public Object getItem(int i){return items.get(i);}
            public long getItemId(int i){return i;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int i){return items.get(i).optBoolean("available");}
            public View getView(int i,View old,ViewGroup parent){
                JSONObject skin=items.get(i);
                LinearLayout row;
                if(old==null){
                    row=new LinearLayout(ValorantActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(6),dp(4),dp(6),dp(4));
                    ImageView image=new ImageView(ValorantActivity.this);
                    image.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(image,dp(116),dp(60));
                    TextView text=Rift.text(ValorantActivity.this,"",16,Rift.IVORY);
                    text.setPadding(dp(8),0,0,0);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
                }else row=(LinearLayout)old;
                ImageView image=(ImageView)row.getChildAt(0);
                TextView text=(TextView)row.getChildAt(1);
                boolean available=skin.optBoolean("available");
                image.setImageDrawable(null);image.setAlpha(available?1f:.4f);
                load(image,skin);
                text.setText((available?"":"🔒  ")+skin.optString("name")+(skin.optBoolean("equipped")?"  ✓":""));
                return row;
            }
        });
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(weapon.optString("weaponName"))
            .setView(list).setNegativeButton(Language.t("Cerrar"),null).create();
        list.setOnItemClickListener((parent,view,index,id)->{
            JSONObject skin=items.get(index);
            if(!skin.optBoolean("available"))return;
            if(skin.optBoolean("equipped")){dialog.dismiss();return;}
            list.setEnabled(false);
            send("valEquip",skin.optString("weapon"),skin.optString("chroma"),result->{
                if(result.has("error")){
                    list.setEnabled(true);Toast.makeText(this,result.optString("error"),Toast.LENGTH_LONG).show();return;
                }
                dialog.dismiss();
                send("valCollection",null,null,updated->{
                    if(updated.has("error")){Toast.makeText(this,updated.optString("error"),Toast.LENGTH_LONG).show();return;}
                    JSONArray weapons=updated.optJSONArray("weapons");
                    if(weapons!=null)renderWeapons(content,weapons);
                });
            });
        });
        dialog.show();Rift.skin(dialog);
    }
    private JSONObject find(JSONArray list,String id){
        for(int i=0;list!=null && i<list.length();i++)if(list.optJSONObject(i).optString("id").equalsIgnoreCase(id))return list.optJSONObject(i);
        return null;
    }
    private String agentRoleLabel(String role){
        switch(role){
            case "Duelist":return "Duelista";
            case "Initiator":return "Iniciador";
            case "Controller":return "Controlador";
            case "Sentinel":return "Centinela";
            default:return "Todos";
        }
    }
    private void agentPicker(JSONArray items,Consumer<JSONObject> choose){
        if(items==null)return;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8),dp(8),dp(8),0);root.setBackground(new Rift(this));
        HorizontalScrollView strip=new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs=new LinearLayout(this);strip.addView(tabs);root.addView(strip);
        ListView list=new ListView(this);
        java.util.List<JSONObject> rows=ValorantAgents.filter(items,"");
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return rows.size();}
            public Object getItem(int i){return rows.get(i);}
            public long getItemId(int i){return i;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int i){return rows.get(i).optBoolean("available",true);}
            public View getView(int i,View old,ViewGroup parent){
                JSONObject item=rows.get(i);
                LinearLayout row=new LinearLayout(ValorantActivity.this);
                row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(6),dp(8),dp(6));
                ImageView image=new ImageView(ValorantActivity.this);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                boolean available=item.optBoolean("available",true);
                image.setAlpha(available?1f:.4f);
                row.addView(image,dp(64),dp(64));load(image,item.optString("image"));
                LinearLayout text=new LinearLayout(ValorantActivity.this);text.setOrientation(LinearLayout.VERTICAL);
                text.setPadding(dp(8),0,0,0);
                text.addView(Rift.text(ValorantActivity.this,(!available?"🔒  ":"")+item.optString("name"),16,Rift.IVORY));
                String role=item.optString("role");
                if(!role.isEmpty())text.addView(Rift.text(ValorantActivity.this,agentRoleLabel(role),13,Rift.GOLD));
                row.addView(text);return row;
            }
        };
        list.setAdapter(adapter);
        root.addView(list,-1,Math.min(dp(420),getResources().getDisplayMetrics().heightPixels*55/100));
        TextView[] buttons=new TextView[ValorantAgents.ROLES.length];
        for(int i=0;i<buttons.length;i++){
            final int index=i;
            TextView tab=Rift.text(this,Language.t(agentRoleLabel(ValorantAgents.ROLES[i])),13,Rift.IVORY);
            tab.setGravity(Gravity.CENTER);tab.setPadding(dp(8),0,dp(8),0);
            Rift.buttonStyle(tab,i==0);buttons[i]=tab;
            tabs.addView(tab,-2,dp(40));
            tab.setOnClickListener(v->{
                for(int j=0;j<buttons.length;j++)Rift.buttonStyle(buttons[j],j==index);
                rows.clear();rows.addAll(ValorantAgents.filter(items,ValorantAgents.ROLES[index]));
                adapter.notifyDataSetChanged();list.setSelection(0);
            });
        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Agentes")).setView(root)
            .setNegativeButton(Language.t("Cerrar"),null).show();
        list.setOnItemClickListener((p,v,i,id)->{dialog.dismiss();choose.accept(rows.get(i));});
        Rift.skin(dialog);
    }
    private void load(ImageView image,JSONObject item){
        String url=item.optString("image");
        int tile=item.optInt("tile",-1);
        if(demo==null || tile<0 || tile>=96 || !url.matches("valorant/collection-[0-9]+[.]jpg")){
            load(image,url);return;
        }
        String key=url+"#"+tile;
        image.setTag(key);
        Bitmap cached=cache.get(key);if(cached!=null){image.setImageBitmap(cached);return;}
        images.execute(()->{
            try(InputStream in=getAssets().open(url)){
                BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(in,false);
                if(decoder==null)return;
                try{
                    int x=(tile%8)*256,y=(tile/8)*112;
                    Bitmap bmp=decoder.decodeRegion(new android.graphics.Rect(x,y,x+256,y+112),null);
                    if(bmp!=null){
                        cache.put(key,bmp);
                        image.post(()->{if(key.equals(image.getTag()))image.setImageBitmap(bmp);});
                    }
                }finally{decoder.recycle();}
            }catch(IOException ignored){}
        });
    }
    private void load(ImageView image,String url){
        image.setTag(url);
        if(demo!=null && url!=null && url.matches("valorant/[a-z0-9-]+\\.png")){
            Bitmap cached=cache.get(url);if(cached!=null){image.setImageBitmap(cached);return;}
            images.execute(()->{
                try(InputStream in=getAssets().open(url)){
                    Bitmap bmp=BitmapFactory.decodeStream(in);
                    if(bmp!=null){cache.put(url,bmp);image.post(()->{if(url.equals(image.getTag()))image.setImageBitmap(bmp);});}
                }catch(IOException ignored){}
            });
            return;
        }
        if(url==null || !url.startsWith("https://media.valorant-api.com/"))return;
        Bitmap cached=cache.get(url);if(cached!=null){image.setImageBitmap(cached);return;}
        images.execute(()->{
            try{
                {
                    Bitmap bmp=SecureImages.load(url,2);
                    if(bmp!=null){cache.put(url,bmp);image.post(()->image.setImageBitmap(bmp));}
                }
            }catch(IOException ignored){}
        });
    }
}
