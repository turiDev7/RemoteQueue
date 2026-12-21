package dev.draftlink;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import org.json.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static android.content.SharedPreferences connectionPreferences(android.content.Context context){
        // Activity.getPreferences uses the full class name when the Dev application ID has a suffix.
        String prefix=context.getPackageName()+".";
        String name=MainActivity.class.getName();
        return context.getSharedPreferences(name.startsWith(prefix)?name.substring(prefix.length()):name,MODE_PRIVATE);
    }
    private boolean alertsBound;
    private final android.content.ServiceConnection alertsConnection=new android.content.ServiceConnection(){
        @Override public void onServiceConnected(android.content.ComponentName name,android.os.IBinder service){}
        @Override public void onServiceDisconnected(android.content.ComponentName name){}
    };
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler timer = new Handler(Looper.getMainLooper());
    private LinearLayout panel,dock,root;
    private CheckBox autoAccept;
    private final java.util.ArrayDeque<Runnable> waiting=new java.util.ArrayDeque<>();
    private TextView status, info;
    private AppHeader headerRow;
    private LobbyActionsBar lobbyDisconnect;
    private Bridge bridge;
    private String game="";
    private boolean reconnectAttempted;
    private boolean reconnecting, manualReconnect, manualReconnectOnly;
    private boolean pairingOptionsRequested, savedRejected;
    private final Runnable networkRetry=this::onNetworkRetry;
    private boolean adoptSharedConnection(){
        Bridge shared=QueueAlerts.connection;
        if(!visible || bridge!=null || demo!=null || demoMenu || pairingOptionsRequested ||
            shared==null || shared.isRevoked() ||
            getPreferences(MODE_PRIVATE).getBoolean("appDisconnected",false))return false;
        // A widget or background service may reconnect while the pairing screen is open.
        // Invalidate any older reconnect attempt before displaying the connected UI.
        generation++;
        busy=false;reconnecting=false;manualReconnect=false;
        connected(shared);
        return true;
    }
    private void onNetworkRetry(){
        if(adoptSharedConnection())return;
        if(visible && bridge==null && demo==null && !demoMenu && !manualReconnectOnly){
            timer.removeCallbacks(retryConnection);timer.post(retryConnection);
        }
    }
    private final Runnable retryConnection=new Runnable(){
        public void run(){
            if(adoptSharedConnection())return;
            if(!visible || manualReconnectOnly || pairingOptionsRequested || savedRejected || demoMenu || bridge!=null || demo!=null || new PairStore(MainActivity.this).load()==null)return;
            reconnectSaved(false);
            timer.postDelayed(this,15000);
        }
    };
    private Demo demo;
    private InGameHistory inGameHistory;
    private boolean demoSuspended;
    private String widgetGame="";
    private boolean demoMenu, valorantPreview;
    private boolean demoBackgroundAlerts;
    private JSONObject catalog;
    private JSONObject referenceCatalog=new JSONObject();
    private long catalogRetryAt;
    private String pendingPickerTurn;
    private int pendingPickerId;
    private JSONObject latest,artwork;
    private boolean busy, visible;
    private String previous = "";
    private int generation,mode=1,stateFailures;
    private long queueStart;
    private Chronometer queueClock;
    private final DraftCountdown readyClock=new DraftCountdown();
    private long readyDeadline,readyDuration=10000;
    private long draftDeadline;
    private final DraftCountdown countdown=new DraftCountdown();
    private long draftDuration;
    private final DraftCountdown penaltyClock=new DraftCountdown();
    private long penaltyDeadline;
    private boolean penaltyDodge,penaltySeen;
    private AlertDialog penaltyDialog;
    private TextView penaltyDialogTime,penaltyNotice;
    private final Runnable tickPenalty=new Runnable(){
        public void run(){
            long seconds=penaltyRemaining();
            if(penaltyDialogTime!=null)penaltyDialogTime.setText(formatPenalty(seconds));
            if(penaltyNotice!=null)penaltyNotice.setText(penaltyTitle()+" · "+formatPenalty(seconds));
            if(seconds==0){
                if(penaltyDialog!=null)penaltyDialog.dismiss();
                return;
            }
            if(visible)timer.postDelayed(this,250);
        }
    };
    private TextView draftClock;
    private ProgressBar draftProgressBar;
    private final java.util.ArrayList<TextView> pickClocks=new java.util.ArrayList<>();
    private static final int ENEMY_TURN=0xffff626b;
    private final Runnable tickDraftClock=new Runnable(){
        public void run(){
            if(!visible || draftClock==null || draftDeadline==0)return;
            long seconds=Math.max(0,(draftDeadline-SystemClock.elapsedRealtime()+999)/1000);
            String time=seconds<60?Long.toString(seconds):
                String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
            if(!time.contentEquals(draftClock.getText()))draftClock.setText(time);
            for(TextView clock:pickClocks)if(!time.contentEquals(clock.getText()))clock.setText(time);
            if(draftProgressBar!=null && draftDuration>0)
                draftProgressBar.setProgress((int)Math.min(1000,Math.max(0,
                    (draftDeadline-SystemClock.elapsedRealtime())*1000/draftDuration)),false);
            timer.postDelayed(this,50);
        }
    };
    private AlertDialog chatDialog;
    private PartyChatDialog partyChat;
    private ChatUnreadMonitor unread;
    private TextView lobbyChatButton,draftChatButton;
    private void updateChatBadges(){
        ChatBadge.bind(lobbyChatButton,"Chat de la sala",unread.count("lobby"));
        ChatBadge.bind(draftChatButton,"Champ Select Chat",unread.count("draft"));
    }
    private void selectChat(String channel){
        unread.select(channel,(action,a,b)->{
            Demo preview=demo;Bridge client=bridge;
            if(preview!=null)return preview.send(action,a,b);
            return client==null?null:client.send(action,a,b);
        });
    }
    @Override public void onStart(){super.onStart();if(unread!=null)unread.resume();}
    @Override public void onStop(){if(unread!=null)unread.pause();if(partyChat!=null){partyChat.close();partyChat=null;}super.onStop();}
    private void showPartyChat(){
        if(partyChat!=null)partyChat.close();
        Bridge client=bridge;
        Demo preview=demo;
        if(client==null && preview==null)return;
        unread.opened("lobby");
        partyChat=new PartyChatDialog(this,(action,a,b)->preview!=null?
            preview.send(action,a,b):client.send(action,a,b),false,()->unread.dismissed("lobby"));
    }
    private boolean readyWaiting;
    private TextView chatHistory;
    private EditText chatInput;
    private ScrollView chatScroll;
    private String chatPrevious="";
    private boolean chatLoading;
    private final Runnable chatPoll=()->refreshChat();
    private UpdateUi updates;
    private String currentPhase="";
    private final int[] queues={480,400,420,440,4310,2400,450,1700,-1,1750};
    private final String[] modes={"Swiftplay","Draft Pick","Ranked Solo/Duo","Ranked Flex","Classic 5v5","ARAM: Mayhem","ARAM","Arena clásica","Practice Tool","Arena 3x6"};
    private final String[] categories={"Summoner’s Rift · 5v5","Classic Rift","ARAM","Arena","Entrenamiento"};
    private final int[] group={0,0,0,0,1,2,2,3,4,3};
    private final String[] roles={"TOP","JUNGLE","MIDDLE","BOTTOM","UTILITY","FILL"};
    private final String[] positions={"Superior","Jungla","Central","Inferior","Apoyo","Polivalente"};
    private final Runnable poll = () -> request("state", null, null);

    public void onCreate(Bundle state) {
        super.onCreate(state);
        unread=new ChatUnreadMonitor(this,"league",this::updateChatBadges);
        readWidgetIntent(getIntent());
        Language.init(this);
        try{artwork=new JSONObject(skinData());}catch(Exception e){artwork=new JSONObject();}
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("demo.json"),"UTF-8"))){
            referenceCatalog=new JSONObject(in.readLine());
        }catch(Exception ignored){}
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(new Rift(this));
        scroll.setFillViewport(true);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(20), dp(16), dp(14));
        scroll.addView(panel);
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Rift.INK);
        autoAccept=new CheckBox(this);
        autoAccept.setText(Language.t("Autoaceptar partidas"));
        autoAccept.setTextColor(Rift.IVORY);
        autoAccept.setPadding(dp(16),0,dp(16),0);
        autoAccept.setChecked(QueueAlerts.autoAccept(this));
        autoAccept.setVisibility(View.GONE);
        autoAccept.setOnCheckedChangeListener((button,checked)->{
            if(demo!=null)demo.setAutoAccept(checked);
            else {
                QueueAlerts.setAutoAccept(this,checked);
                QueueAlerts.syncAutoAccept(checked);
                if(checked)QueueAlerts.kickAutoAccept(this);
            }
            if(currentPhase.equals("ReadyCheck")){
                previous="";if(latest!=null)render(latest);
            }
        });
        root.addView(autoAccept,-1,-2);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        dock=new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackgroundColor(0xff020a13);
        root.addView(dock,-1,-2);
        root.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        setContentView(root);
        headerRow=new AppHeader(this,this::refreshLanguage);
        root.addView(headerRow,0,new LinearLayout.LayoutParams(-1,-2));
        lobbyDisconnect=new LobbyActionsBar(this,this::changeLobbyGame,()->updates.check(true),this::disconnectLobbyApp);
        root.addView(lobbyDisconnect,1,new LinearLayout.LayoutParams(-1,-2));
        status = label("", 34, 0xffffe2a8);
        status.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);
        info = label("", 15, 0xffffce89);
        manualReconnectOnly=getPreferences(MODE_PRIVATE).getBoolean("appDisconnected",false);
        pairing();
        updates=new UpdateUi(this);
        updates.start(getIntent());
    }
    protected void onNewIntent(android.content.Intent intent){
        super.onNewIntent(intent);
        readWidgetIntent(intent);
        if(bridge!=null && !widgetGame.isEmpty())timer.post(this::openWidgetGame);
        if(updates!=null && Updates.UPDATE.equals(intent.getAction()))updates.start(intent);
    }
    private void readWidgetIntent(android.content.Intent intent){
        if(ConnectionWidget.OPEN_GAME.equals(intent.getAction())){
            String selected=intent.getStringExtra("game");
            if(ConnectionWidget.LOL.equals(selected) || ConnectionWidget.VAL.equals(selected))widgetGame=selected;
        }
    }
    private void openWidgetGame(){
        String selected=widgetGame;widgetGame="";
        if(selected.equals(ConnectionWidget.LOL))openLeague();
        else if(selected.equals(ConnectionWidget.VAL)){
            game="valorant";
            startActivityForResult(new android.content.Intent(this,ValorantActivity.class),14);
        }
    }

    private String skinData()throws java.io.IOException{return assetLine("art/skins.json");}
    private String assetLine(String path)throws java.io.IOException{
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open(path),"UTF-8"))){
            return in.readLine();
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void add(View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin = dp(10);
        panel.addView(v, lp);
    }
    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(Language.t(s));
        t.setTextColor(color);
        t.setShadowLayer(4,0,2,0xff000000);
        t.setTextSize(size);
        add(t);
        return t;
    }
    private void section(String s) { TextView t=label(s,16,Rift.IVORY);t.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);t.setBackgroundColor(0xbb03101b);t.setPadding(dp(10),dp(8),dp(10),dp(8)); }
    private EditText field(String s, boolean secret) {
        EditText e = new EditText(this);
        e.setHint(s);
        e.setSaveEnabled(false);
        e.setInputType(secret ? 129 : 2);
        e.setSingleLine();
        add(e);
        return e;
    }
    private Button button(String title, Runnable fn) {
        Button b = new Button(this);
        b.setText(Language.t(title));
        b.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);
        b.setAllCaps(true);
        b.setTextColor(Rift.GOLD);
        boolean accent=title.startsWith("Escanear") || title.equals("Buscar partida") || title.equals("Aceptar")
            || title.equals("Confirmar") || title.startsWith("Elegir campeón");
        if(accent)b.setTextColor(Rift.IVORY);
        b.setMinHeight(dp(54));
        b.setTextSize(16);
        Rift.buttonStyle(b,accent);
        b.setOnClickListener(v -> fn.run());
        add(b);
        return b;
    }
    private void connectionButton(String title,int icon,boolean accent,Runnable action){
        LinearLayout b=new LinearLayout(this);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(54));
        b.setPadding(dp(12),0,dp(12),0);
        b.setBackground(ConnectionStyle.background(this,accent));
        b.setFocusable(true);
        b.setContentDescription(Language.t(title));
        b.setOnClickListener(v->action.run());
        b.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                info.setClassName("android.widget.Button");
            }
        });
        if(icon!=0){
            ImageView image=new ImageView(this);
            image.setImageResource(icon);
            if(accent)image.setColorFilter(Rift.IVORY);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            b.addView(image,dp(24),dp(24));
            View separator=new View(this);separator.setBackgroundColor(0x887db7b7);
            LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(dp(1),dp(23));
            line.setMargins(dp(10),0,dp(10),0);b.addView(separator,line);
        }
        TextView text=new TextView(this);
        text.setText(Language.t(title));text.setTextColor(accent?Rift.IVORY:Rift.GOLD);
        text.setTextSize(17);text.setTypeface(android.graphics.Typeface.SERIF,accent?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
        text.setGravity(Gravity.CENTER);
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        b.addView(text,-2,-2);add(b);
    }
    private void connectionCaption(String text){
        TextView caption=label(Language.t(text).replace(". ",".\n"),text.startsWith("Haz doble")?14:16,Rift.IVORY);
        caption.setGravity(Gravity.CENTER);
        caption.setTypeface(android.graphics.Typeface.SERIF);
        caption.setPadding(dp(8),dp(8),dp(8),dp(8));
    }
    private void clear() {
        placeAutoAccept(false);
        if(lobbyDisconnect!=null)lobbyDisconnect.setAvailable(false);
        headerRow.setCompact(false);
        panel.setPadding(dp(16),dp(20),dp(16),dp(14));
        root.setBackgroundColor(Rift.INK);
        headerRow.setVisibility(View.VISIBLE);
        status.setVisibility(View.VISIBLE);
        status.setGravity(Gravity.START);
        status.setTextSize(34);
        LinearLayout.LayoutParams statusParams=(LinearLayout.LayoutParams)status.getLayoutParams();
        statusParams.topMargin=0;status.setLayoutParams(statusParams);
        info.setVisibility(View.VISIBLE);
        dock.setBackgroundColor(0xff020a13);
        dock.removeAllViews();panel.removeViews(2,panel.getChildCount()-2);
        View scroll=(View)panel.getParent();
        if(!(scroll.getBackground() instanceof Rift))scroll.setBackground(new Rift(this));
    }
    private void placeAutoAccept(boolean aboveMode){
        ViewGroup parent=(ViewGroup)autoAccept.getParent();
        ViewGroup destination=aboveMode?panel:(ViewGroup)headerRow.getParent();
        if(parent==destination)return;
        if(parent!=null)parent.removeView(autoAccept);
        autoAccept.setPadding(aboveMode?0:dp(16),0,aboveMode?0:dp(16),0);
        if(aboveMode){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.bottomMargin=dp(12);panel.addView(autoAccept,Math.min(2,panel.getChildCount()),lp);
        }else destination.addView(autoAccept,2,new LinearLayout.LayoutParams(-1,-2));
    }
    private void refreshLanguage(){
        inGameHistory=null;
        autoAccept.setText(Language.t("Autoaceptar partidas"));
        if(demo!=null && latest!=null){render(latest);return;}
        if(bridge==null){pairing();return;}
        if(game.equals("lol") && latest!=null){previous="";render(latest);return;}
        chooseGame();
    }
    private void pairing() {
        if(unread!=null)selectChat("");
        ConnectionMonitor.demo(false);
        demoSuspended=false;
        demoMenu=false;
        autoAccept.setVisibility(View.GONE);
        if(bridge!=null){
            manualReconnectOnly=true;
            getPreferences(MODE_PRIVATE).edit().putBoolean("appDisconnected",true).apply();
        }
        generation++;
        status.setTextSize(34);
        currentPhase=""; queueStart=0; dismissReady();
        penaltyClock.clear();penaltyDeadline=0;penaltySeen=false;penaltyDodge=false;penaltyNotice=null;
        timer.removeCallbacks(tickPenalty);if(penaltyDialog!=null)penaltyDialog.dismiss();
        stateFailures=0;
        timer.removeCallbacks(poll);
        Bridge closing=bridge;
        if(closing!=null || pairingOptionsRequested || savedRejected)ConnectionService.stop(this);
        if(closing!=null || pairingOptionsRequested || savedRejected)Bridge.stopHeartbeat();
        if(closing!=null){
            QueueAlerts.connection=null;
            QueueAlerts.stopBackground(this);
            stopAlerts();
        }
        if(closing!=null)worker.execute(()->{
            try{closing.send("suspend",null,null);}catch(Exception ignored){}
        });
        bridge = null;
        if(updates!=null)updates.disconnected();
        game="";
        if(demo!=null)QueueAlerts.demoNotice(this,LeagueAlertPhase.Kind.NONE);
        WidgetDemo.detach(demo);demo=null;
        catalog=null; latest=null; waiting.clear();
        busy = false;
        previous = "";
        clear();
        root.setBackground(new HomeBackdrop(this));
        ((View)panel.getParent()).setBackgroundColor(android.graphics.Color.TRANSPARENT);
        status.setText(Language.t("Conecta tu PC"));
        status.setGravity(Gravity.CENTER);
        status.setTextSize(36);
        LinearLayout.LayoutParams statusParams=(LinearLayout.LayoutParams)status.getLayoutParams();
        statusParams.topMargin=dp(36);status.setLayoutParams(statusParams);
        info.setText(Language.t(""));
        info.setVisibility(View.GONE);
        PairStore saved=new PairStore(this);
        if(saved.load()!=null && !pairingOptionsRequested){
            status.setText(Language.t("PC guardado"));
            connectionCaption(savedRejected?"El PC ya no reconoce este vínculo. Puedes vincularlo de nuevo.":
                manualReconnectOnly?"La app está desconectada.":"Conectando al último PC guardado…");
            connectionButton("Conectar al último PC guardado",0,true,()->reconnectSaved(true));
            connectionButton("Vincular con PIN o QR",R.drawable.ic_qr,false,()->{
                pairingOptionsRequested=true;pairing();
            });
            connectionExtras();return;
        }
        connectionCaption("Haz doble clic en el icono de RemoteQueue de la bandeja de Windows. Usa la misma red que tu PC.");
        connectionButton("Escanear código QR",R.drawable.ic_qr,true, () -> {
            if (checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.CAMERA},7);
            else scan();
        });
        LinearLayout divider=new LinearLayout(this);divider.setGravity(Gravity.CENTER_VERTICAL);
        divider.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        divider.addView(new MenuAccent(this,Rift.GOLD,true),dp(12),dp(12));
        divider.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        add(divider);
        connectionCaption("O introduce el PIN de 8 cifras");
        EditText code = field("0000 0000",false);
        LinearLayout.LayoutParams codeParams=(LinearLayout.LayoutParams)code.getLayoutParams();
        codeParams.setMargins(dp(10),0,dp(10),dp(10));code.setLayoutParams(codeParams);
        code.setBackground(ConnectionStyle.background(this,false));
        code.setMinHeight(dp(54));
        code.setTextColor(Rift.IVORY);code.setHintTextColor(0xff9db7c2);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
        code.setTextSize(28);
        code.setLetterSpacing(0.18f);
        code.setGravity(Gravity.CENTER);
        connectionButton("Conectar con PIN",0,true, () -> {
            String pin=code.getText().toString();
            if(pin.length()!=8) {connectionStatus("Faltan cifras del PIN");return;}
            code.setText(Language.t(""));
            connect(pin);
        });
        if(new PairStore(this).load()!=null)connectionButton("Conectar al último PC guardado",0,false,()->reconnectSaved(true));
        if(saved.load()!=null)connectionButton("Volver al PC guardado",0,false,()->{
            pairingOptionsRequested=false;pairing();
            if(visible && !manualReconnectOnly && !savedRejected)timer.post(retryConnection);
        });
        connectionExtras();
    }
    private void connectionExtras(){
        connectionButton("Probar sin PC (Demo)",R.drawable.ic_gamepad,false,()->{if(!busy)showDemoGames();});
        connectionButton("Buscar actualizaciones",R.drawable.ic_refresh,false,()->{if(updates!=null)updates.check(true);});
    }
    private void showDemoGames(){
        demoMenu=true;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Elige un juego"))
            .setItems(new String[]{"League of Legends","VALORANT"},(d,i)->{
                if(i==1){
                    valorantPreview=true;
                    android.content.Intent intent=new android.content.Intent(this,ValorantActivity.class);
                    intent.putExtra("demo",true);
                    startActivityForResult(intent,15);
                    return;
                }
                demoMenu=false;
                try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("demo.json"),"UTF-8"))){
                    demo=new Demo(reader.readLine(),artwork.toString(),assetLine("classic-roster.json"));
                    WidgetDemo.attach(this,demo);
                    ConnectionMonitor.demo(true);
                    demoBackgroundAlerts=false;
                    autoAccept.setChecked(false);
                    autoAccept.setVisibility(View.VISIBLE);
                    poll.run();
                }catch(Exception e){info.setText(Language.t("No se pudo cargar la demo."));}
            }).setNegativeButton(Language.t("Cancelar"),null).create();
        dialog.setOnDismissListener(d->{
            if(!valorantPreview){
                demoMenu=false;
                if(demo==null && bridge==null && visible)timer.post(retryConnection);
            }
        });
        dialog.show();Rift.skin(dialog);
    }
    private void scan(){startActivityForResult(new android.content.Intent(this,Scanner.class),8);}
    public void onRequestPermissionsResult(int n,String[] p,int[] grants){
        super.onRequestPermissionsResult(n,p,grants);
        if(n==7 && grants.length>0 && grants[0]==0) scan();
        else if(n==12){if(updates!=null)updates.permissionResult();}
        else if(n==19){
            if(grants.length>0 && grants[0]==0 && demo!=null){demoBackgroundAlerts=true;WidgetDemo.leagueAlerts(true);previous="";}
            else if(grants.length>0 && grants[0]==0 && game.equals("lol") && bridge!=null)enableBackgroundAlerts();
            else Rift.skin(new AlertDialog.Builder(this).setTitle(Language.t("Permiso de notificaciones"))
                .setMessage(Language.t("Permite las notificaciones para recibir los avisos de partida."))
                .setNegativeButton(Language.t("Cancelar"),null)
                .setPositiveButton(Language.t("Abrir ajustes"),(d,w)->{
                    android.content.Intent intent=new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
                    startActivity(intent);
                }).show());
        }
        else if(n==20){
            if(grants.length>0 && grants[0]==0){
                if(demo!=null){demoBackgroundAlerts=true;WidgetDemo.leagueAlerts(true);}
                else enableBackgroundAlerts();
            }
            else{
                QueueAlerts.setBackgroundEnabled(this,false);
                Toast.makeText(this,Language.t("Permite las notificaciones para recibir los avisos de partida."),Toast.LENGTH_LONG).show();
            }
            request("search",null,null);
        }
        else info.setText(Language.t("Puedes usar el PIN sin dar acceso a la cámara."));
    }
    protected void onActivityResult(int n,int result,android.content.Intent data){
        super.onActivityResult(n,result,data);
        if(n==8 && result==RESULT_OK && data!=null) connect(data.getStringExtra("code"));
        if(n==14 && result==Bridge.RESULT_PC_REVOKED)forgetRevoked();
        else if(n==14 && result==RESULT_FIRST_USER){rememberAppDisconnect("valorant");pairing();}
        if(n==15){
            valorantPreview=false;
            showDemoGames();
        }
    }
    private void connect(String code){
        if(busy || code==null) return;
        busy=true;
        connectionStatus("Buscando el PC…");
        int session=generation;
        worker.execute(()->{
            Bridge candidate;
            try {candidate=code.length()==8?Bridge.discover(code):new Bridge(code).claim();}
            catch(Exception e){candidate=null;}
            Bridge result=candidate;
            runOnUiThread(()->{
                if(session!=generation)return;
                busy=false;
                if(result==null){connectionStatus("Comprueba la red y los códigos. Si el PIN falla, prueba el QR.");return;}
                bridge=result;
                new PairStore(this).save(result.savedCode());
                connected(result);
            });
        });
    }
    private void connectionStatus(String message){
        info.setVisibility(View.VISIBLE);
        info.setText(Language.t(message));
    }
    private void reconnectSaved(boolean manual){
        String code=new PairStore(this).load();
        if(code==null || demoMenu || bridge!=null || demo!=null)return;
        if(!manual && (savedRejected || pairingOptionsRequested))return;
        if(manual && (!busy || reconnecting)){
            manualReconnect=true;
            connectionStatus("Buscando el PC guardado…");
        }
        if(busy)return;
        busy=true;
        reconnecting=true;
        int session=generation;
        worker.execute(()->{
            Bridge candidate;
            boolean revoked=false;
            try{candidate=Bridge.reconnect(code);}catch(Bridge.RevokedException e){candidate=null;revoked=true;}
            catch(Exception e){candidate=null;}
            Bridge result=candidate;
            boolean expired=revoked;
            runOnUiThread(()->{
                if(session!=generation)return;
                if(adoptSharedConnection())return;
                busy=false;
                reconnecting=false;
                if(result!=null){
                    manualReconnectOnly=false;
                    savedRejected=false;pairingOptionsRequested=false;
                    new PairStore(this).save(result.savedCode());
                    connected(result);
                }else if(expired){
                    savedRejected=true;pairingOptionsRequested=false;
                    new PairStore(this).markRevoked();
                    pairing();
                    connectionStatus("El PC generó códigos nuevos. Vincula el móvil de nuevo.");
                }else if(manualReconnect || !pairingOptionsRequested)
                    connectionStatus("No se pudo conectar al PC guardado. Comprueba que RemoteQueue esté abierto y ambos dispositivos estén en la misma red.");
                manualReconnect=false;
            });
        });
    }
    private void connected(Bridge result){
                savedRejected=false;pairingOptionsRequested=false;
                manualReconnectOnly=false;
                timer.removeCallbacks(retryConnection);
                bridge=result;
                DevUpdateJob.schedule(this);
                if(visible)Bridge.startHeartbeat(result);
                if(updates!=null)updates.connected(result);
                QueueAlerts.connection=result;
                String resume=getPreferences(MODE_PRIVATE).getString("resumeAfterAppDisconnect","");
                getPreferences(MODE_PRIVATE).edit().remove("resumeAfterAppDisconnect").remove("appDisconnected").apply();
                if(visible){
                    ConnectionService.start(this);
                    timer.post(()->{if(visible)ConnectionService.requestPermission(this);});
                }
                game="";
                chooseGame();
                if(!widgetGame.isEmpty()){timer.post(this::openWidgetGame);return;}
                if(visible && QueueAlerts.backgroundEnabled(this))QueueAlerts.startBackground(this);
                if(resume.equals("lol")){openLeague();return;}
                if(resume.equals("valorant")){
                    game="valorant";
                    startActivityForResult(new android.content.Intent(this,ValorantActivity.class),14);return;
                }
                if((QueueAlerts.autoAccept(this) || QueueAlerts.backgroundEnabled(this)) && getPreferences(MODE_PRIVATE).getBoolean("resumeLeague",false))
                    openLeague();
    }
    private void leaveLeague(){
        QueueAlerts.syncAutoAccept(false);
        getPreferences(MODE_PRIVATE).edit().putBoolean("resumeLeague",false).apply();
        chooseGame();
    }
    private void rememberAppDisconnect(String gameName){
        getPreferences(MODE_PRIVATE).edit().putBoolean("appDisconnected",true)
            .putString("resumeAfterAppDisconnect",gameName).apply();
        manualReconnectOnly=true;
    }
    private void disconnectLobbyApp(){
        if(demo!=null){
            WidgetDemo.detach(demo);
            demoSuspended=true;generation++;busy=false;waiting.clear();timer.removeCallbacks(poll);ConnectionMonitor.demo(false);
            autoAccept.setVisibility(View.GONE);clear();status.setText(Language.t("App desconectada"));
            section("La sala se conserva.");
            button("Reconectar app",()->{
                demoSuspended=false;WidgetDemo.attach(this,demo);ConnectionMonitor.demo(true);previous="";poll.run();
            });
            return;
        }
        rememberAppDisconnect("lol");pairing();
    }
    private void changeLobbyGame(){
        if(demo!=null){pairing();showDemoGames();}
        else leaveLeague();
    }
    private void backFromModes(){
        if(demo!=null){pairing();showDemoGames();}
        else leaveLeague();
    }
    private void openLeague(){
        if(demo==null)ConnectionWidget.selectGame(this,ConnectionWidget.LOL);
        else WidgetDemo.attach(this,demo);
        getPreferences(MODE_PRIVATE).edit().putBoolean("resumeLeague",true).apply();
        game="lol";
        autoAccept.setChecked(QueueAlerts.autoAccept(this));
        QueueAlerts.syncAutoAccept(QueueAlerts.autoAccept(this));
        autoAccept.setText(Language.t("Autoaceptar partidas"));
        autoAccept.setVisibility(View.VISIBLE);
        startAlerts();
        clear();status.setText(Language.t("PC conectado"));
        previous="";poll.run();
    }
    private void chooseGame(){
        if(unread!=null)selectChat("");
        game="";
        autoAccept.setVisibility(View.GONE);
        timer.removeCallbacks(poll);
        stopAlerts();
        clear();status.setText(Language.t("Elige un juego"));info.setText(Language.t(""));
        button("League of Legends",this::openLeague);
        button("VALORANT",()->{
            game="valorant";
            startActivityForResult(new android.content.Intent(this,ValorantActivity.class),14);
        });
        if(BuildConfig.REMOTEQUEUE_DEV && bridge!=null)button("Buscar actualizaciones",()->updates.check(true));
        button("Desconectar",this::pairing);
        timer.removeCallbacks(checkConnection);
        if(visible && bridge!=null)timer.postDelayed(checkConnection,1500);
    }
    private final Runnable checkConnection=new Runnable(){
        public void run(){
            Bridge client=bridge;
            if(!visible || client==null || demo!=null || !game.isEmpty())return;
            if(client.isRevoked()){forgetRevoked();return;}
            if(busy){timer.postDelayed(this,1500);return;}
            worker.execute(()->{
                try{client.send("ping",null,null);}catch(Exception ignored){ConnectionMonitor.transportFailure(client);}
                runOnUiThread(()->{
                    if(!visible || bridge!=client || !game.isEmpty())return;
                    if(client.isRevoked())forgetRevoked();
                    else timer.postDelayed(checkConnection,1500);
                });
            });
        }
    };
    private void forgetRevoked(){
        ConnectionService.stop(this);
        savedRejected=true;pairingOptionsRequested=false;
        new PairStore(this).markRevoked();
        getPreferences(MODE_PRIVATE).edit().putBoolean("resumeLeague",false).apply();
        QueueAlerts.connection=null;
        QueueAlerts.stopBackground(this);
        ValorantAlerts.stop(this);
        bridge=null;
        pairing();
        connectionStatus("El PC generó códigos nuevos. Vincula el móvil de nuevo.");
    }
    private void startAlerts(){
        if(!alertsBound)alertsBound=bindService(new android.content.Intent(this,QueueAlerts.class),alertsConnection,BIND_AUTO_CREATE);
    }
    private void stopAlerts(){
        if(alertsBound){unbindService(alertsConnection);alertsBound=false;}
    }

    private void enableBackgroundAlerts(){
        QueueAlerts.setBackgroundEnabled(this,true);
        if(!QueueAlerts.startBackground(this)){
            QueueAlerts.setBackgroundEnabled(this,false);
            Toast.makeText(this,Language.t("No se pudieron iniciar los avisos en segundo plano"),Toast.LENGTH_LONG).show();
        }
        previous="";
    }
    private void searchWithAlerts(){
        if(demo!=null?!demoBackgroundAlerts:!QueueAlerts.backgroundEnabled(this)){
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},20);return;
            }
            if(demo!=null){demoBackgroundAlerts=true;WidgetDemo.leagueAlerts(true);}
            else enableBackgroundAlerts();
        }
        request("search",null,null);
    }

    private void backgroundAlertSettings(){
        boolean enabled=demo!=null?demoBackgroundAlerts:QueueAlerts.backgroundEnabled(this);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this)
            .setTitle(Language.t("Avisos en segundo plano"))
            .setMessage(Language.t("Recibe avisos de partida y selección de campeón mientras Android mantenga la app activa. El sistema puede suspender los avisos en segundo plano.")+
                (demo!=null?"\n\n"+Language.t("Demo · Acción simulada"):""))
            .setPositiveButton(Language.t(enabled?"Detener avisos":"Activar avisos"),(d,w)->{
                previous="";
                if(demo!=null){
                    if(!enabled && Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},19);return;
                    }
                    demoBackgroundAlerts=!enabled;
                    WidgetDemo.leagueAlerts(!enabled);
                    if(enabled)QueueAlerts.demoNotice(this,LeagueAlertPhase.Kind.NONE);
                    return;
                }
                if(enabled){
                    QueueAlerts.setBackgroundEnabled(this,false);QueueAlerts.stopBackground(this);return;
                }
                if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},19);return;
                }
                enableBackgroundAlerts();
            }).setNegativeButton(Language.t("Cancelar"),null);
        if(demo==null)dialog.setNeutralButton(Language.t("Ajustes de batería"),(d,w)->{
            try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}
            catch(android.content.ActivityNotFoundException ignored){}
        });
        Rift.skin(dialog.show());
    }
    private void backgroundAlertControl(){
        TextView background=Rift.text(this,Language.t("Avisos en segundo plano")+" · "+
            Language.t((demo!=null?demoBackgroundAlerts:QueueAlerts.backgroundEnabled(this))?"Activados":"Desactivados"),13,Rift.GOLD);
        background.setGravity(Gravity.CENTER);background.setPadding(0,dp(4),0,dp(8));
        background.setOnClickListener(v->backgroundAlertSettings());add(background);
    }
    public void onResume() {
        super.onResume();visible=true;QueueAlerts.inApp=true;
        ConnectionMonitor.listen(networkRetry);
        if(demo!=null && !demoSuspended)ConnectionMonitor.demo(true);
        if(bridge!=null && bridge.isRevoked()){forgetRevoked();return;}
        if(game.equals("lol"))previous="";
        QueueAlerts.resumeMonitoring();
        if(updates!=null)updates.resume();
        if(demoMenu)return;
        if(adoptSharedConnection())return;
        if(demo==null && bridge!=null && QueueAlerts.backgroundEnabled(this))QueueAlerts.startBackground(this);
        if(bridge!=null){Bridge.startHeartbeat(bridge);ConnectionService.start(this);}
        if(game.equals("lol") && bridge!=null && demo==null)startAlerts();
        if(!reconnectAttempted && bridge==null && demo==null){
            reconnectAttempted=true;
        }
        timer.removeCallbacks(retryConnection);
        timer.removeCallbacks(tickDraftClock);timer.post(tickDraftClock);
        timer.removeCallbacks(tickPenalty);timer.post(tickPenalty);
        if(bridge==null && demo==null)timer.post(retryConnection);
        if(demoSuspended)return;
        if(demo!=null || game.equals("lol"))poll.run();
        else if(bridge!=null && game.equals("valorant"))chooseGame();
        else if(bridge!=null)timer.post(checkConnection);
        if(chatDialog!=null && chatDialog.isShowing())timer.post(chatPoll);
    }
    public void onPause() { visible=false; ConnectionMonitor.unlisten(networkRetry); Bridge.pauseHeartbeat(); if(demo!=null)ConnectionMonitor.demo(false); QueueAlerts.inApp=false; if(updates!=null)updates.pause(); timer.removeCallbacks(checkConnection);timer.removeCallbacks(poll);timer.removeCallbacks(chatPoll);timer.removeCallbacks(retryConnection);timer.removeCallbacks(tickDraftClock);timer.removeCallbacks(tickPenalty); super.onPause(); }
    public void onDestroy() { if(unread!=null)unread.close(); WidgetDemo.detach(demo);stopAlerts(); if(demo!=null)QueueAlerts.demoNotice(this,LeagueAlertPhase.Kind.NONE); timer.removeCallbacks(chatPoll); timer.removeCallbacks(tickPenalty); if(chatDialog!=null)chatDialog.dismiss(); if(penaltyDialog!=null)penaltyDialog.dismiss(); generation++; if(updates!=null)updates.close(); worker.shutdownNow(); super.onDestroy(); }

    private void request(String action, Object a, Object b) {
        if (bridge == null && demo == null) return;
        if(action.equals("state") && demo==null && !game.equals("lol"))return;
        if (busy) {
            if (!action.equals("state") && waiting.size()<8) waiting.add(()->request(action,a,b));
            return;
        }
        busy = true;
        timer.removeCallbacks(poll);
        int session = generation;
        Bridge client = bridge;
        Demo preview=demo;
        boolean read = action.equals("state");
        boolean query=action.equals("skins") || action.equals("catalog") || action.equals("championFavorites") || action.equals("pages") || action.equals("friends") || action.equals("chat") || action.equals("quickChampions");
        if (!read) info.setText(Language.t(query?"Cargando…":"Enviando…"));
        worker.execute(() -> {
            JSONObject result;
            try {
                result = preview==null?client.send(action,a,b):preview.send(action,a,b);
                if(preview==null && read && "ReadyCheck".equals(result.optString("phase")) &&
                    QueueAlerts.autoAccept(this)){
                    QueueAlerts.syncAutoAccept(true);
                    QueueAlerts.kickAutoAccept(this);
                }
            }
            catch (Exception e) {
                result = null;
                if(client!=null && preview==null)ConnectionMonitor.transportFailure(client);
            }
            JSONObject data = result;
            runOnUiThread(() -> {
                if (session != generation) return;
                busy = false;
                if(read && demo==null && !game.equals("lol"))return;
                if(read && (data==null || data.has("error"))){
                    String error=data==null?"":data.optString("error");
                    if(client!=null && error.contains("Código incorrecto")){
                        forgetRevoked();
                        return;
                    }
                    // Keep the last valid screen through temporary PC or League errors.
                    if(data==null && client!=null)ConnectionMonitor.transportFailure(client);
                    stateFailures++;
                    if(stateFailures>=3){
                        info.setVisibility(View.VISIBLE);
                        info.setText(Language.t(data==null?"Reconectando con el PC…":"Esperando al cliente de League…"));
                    }
                    if(data==null && client!=null && stateFailures%5==0){
                        recoverLeagueConnection(client,session);
                        return;
                    }
                    if(!waiting.isEmpty()){waiting.remove().run();return;}
                    if(visible)timer.postDelayed(poll,stateFailures<3?1200:Math.min(6000,1200L*stateFailures));
                    return;
                }
                if(read && stateFailures>0){
                    stateFailures=0;
                    info.setText(Language.t(""));
                    if(data.optString("phase").equals("ChampSelect"))info.setVisibility(View.GONE);
                }
                if(action.equals("catalog") && (data==null || data.has("error"))){
                    info.setText("");
                    catalogRetryAt=SystemClock.elapsedRealtime()+5000;
                    if(pendingPickerTurn!=null){
                        pendingPickerTurn=null;
                        Toast.makeText(this,Language.t("No se pudieron cargar los campeones y runas. Inténtalo de nuevo."),Toast.LENGTH_LONG).show();
                    }
                } else if(action.equals("championFavorites") && (data==null || data.has("error"))){
                    info.setText("");
                    showChampionPicker((String)a,(Integer)b);
                } else if (data == null || data.has("error")) {
                    if(action.equals("accept")||action.equals("decline")){
                        readyWaiting=false;previous="";if(latest!=null)render(latest);
                    }
                    if(action.equals("chatSend") && chatDialog!=null){
                        if(chatInput.getText().length()==0)chatInput.setText(String.valueOf(a));
                        Toast.makeText(this,"No se pudo enviar el mensaje. Inténtalo de nuevo.",Toast.LENGTH_LONG).show();
                    }
                    info.setText(Language.t(data == null ? "Sin respuesta. Comprueba el PC y la red." : data.optString("error")));
                    if(!read)Toast.makeText(this,info.getText(),Toast.LENGTH_LONG).show();
                } else if(query){
                    info.setText(Language.t(""));
                    if(action.equals("quickChampions")){
                        int slot=(Integer)a;
                        if(latest!=null && latest.has("quickSlots"))
                            Picker.showChampions(this,"Elegir campeón",data.optJSONArray("champions"),null,false,
                                c->quickChange(slot,"championId",c.optInt("id")));
                    } else if(action.equals("catalog")){
                        catalog=data;
                        catalogRetryAt=0;
                        if(latest!=null)render(latest);
                        if(pendingPickerTurn!=null){
                            String turn=pendingPickerTurn;int id=pendingPickerId;pendingPickerTurn=null;
                            if(latest!=null && turn.equals(latest.optString("turn")) && id==latest.optInt("actionId")){
                                request("championFavorites",turn,id);
                                return;
                            }
                        }
                    } else if(action.equals("championFavorites")){
                        if(catalog!=null && data.optJSONObject("favorites")!=null)
                            try{catalog.put("favorites",data.optJSONObject("favorites"));}catch(org.json.JSONException ignored){}
                        showChampionPicker((String)a,(Integer)b);
                    } else if(action.equals("friends")){
                        JSONArray list=data.optJSONArray("friends");
                        if(list==null || (list.length()==0 && (data.optJSONArray("folders")==null || data.optJSONArray("folders").length()==0))) info.setText(Language.t("No hay amigos disponibles."));
                        else FriendsPicker.show(this,list,data.optJSONArray("folders"),f->request("invite",f.optString("id"),null));
                    } else if(action.equals("skins")){
                        JSONArray list=data.optJSONArray("skins");
                        if(list==null || list.length()==0)notice("No hay aspectos disponibles");
                        else if(Boolean.TRUE.equals(b)){
                            if(latest==null || !Picker.equippedChromas(this,list,latest.optInt("skin"),demo==null?bridge:null,
                                item->request("skin",item.optInt("id"),a)))notice("El aspecto equipado no tiene cromas disponibles");
                        }
                        else Picker.skins(this,list,artwork.optJSONArray(String.valueOf(a)),
                            latest==null?0:latest.optInt("skin"),demo==null?bridge:null,
                            item->request("skin",item.optInt("id"),a));
                    } else pages(data.optJSONArray("pages"),Boolean.TRUE.equals(a),data.optBoolean("canCreate",true));
                } else if (read) {
                    updatePenalty(data);
                    String phase=data.optString("phase");
                    long now=SystemClock.elapsedRealtime();
                    if(phase.equals("Matchmaking")){
                        if(data.has("queueElapsedMs")){
                            long sampled=Math.max(1,now-Math.max(0,data.optLong("queueElapsedMs")));
                            if(queueStart==0 || Math.abs(sampled-queueStart)>1500)queueStart=sampled;
                            if(queueClock!=null)queueClock.setBase(queueStart);
                        }
                    }else{queueStart=0;queueClock=null;}
                    if(phase.equals("ReadyCheck")){
                        readyDuration=Math.max(1,data.optLong("readyTotalMs",10000));
                        long sample=data.optLong("readyRemainingMs",-1);
                        if(sample>=0)readyDeadline=readyClock.update("ready",sample,now);
                        else if(readyDeadline==0)readyDeadline=readyClock.update("ready",readyDuration,now);
                        if(readyRing!=null)readyRing.update(readyDeadline,readyDuration);
                        if(data.has("readyPending") && !data.optBoolean("readyPending") && !readyWaiting){
                            dismissReady();readyWaiting=true;previous="";
                        }
                    }else{readyClock.clear();readyDeadline=0;readyDuration=10000;}
                    data.remove("queueElapsedMs");data.remove("readyRemainingMs");data.remove("readyTotalMs");
                    if(data.optString("phase").equals("ChampSelect")){
                        long remaining=data.has("remainingMs")?Math.max(0,data.optLong("remainingMs")-data.optLong("timerAgeMs",0)):-1;
                        String turnKey=data.optString("draftId")+":"+data.optString("draftStage");
                        JSONArray actions=data.optJSONArray("activeActions");
                        if(actions!=null && actions.length()>0){
                            JSONObject first=actions.optJSONObject(0);
                            if(first!=null)turnKey+=":"+first.optString("type")+":"+first.optInt("order");
                        }
                        draftDeadline=countdown.update(turnKey,remaining,SystemClock.elapsedRealtime());
                        draftDuration=data.optLong("totalMs",0);
                        data.remove("remainingMs");data.remove("timerAgeMs");
                        timer.removeCallbacks(tickDraftClock);
                        timer.post(tickDraftClock);
                    }else{
                        countdown.clear();draftDeadline=0;draftDuration=0;draftClock=null;draftProgressBar=null;timer.removeCallbacks(tickDraftClock);
                    }
                    if(!data.optString("phase").equals("ChampSelect") && chatDialog!=null)chatDialog.dismiss();
                    String signature=data.toString()+(phase.equals("Matchmaking") && queueStart>0?":queueClock":"")+(draftDeadline>0?":timed":"")+
                        (penaltyRemaining()>0?":penalty:"+penaltyDodge:"")+
                        (QueueAlerts.autoFailed?":autoRetry":"");
                    if (!previous.equals(signature)) {
                        previous = signature;
                        info.setText(Language.t(""));
                        latest=data;
                        render(data);
                    }
                    if(data.optString("phase").equals("ChampSelect") && catalog==null &&
                        SystemClock.elapsedRealtime()>=catalogRetryAt){
                        request("catalog",null,null);
                        return;
                    }
                } else if(action.equals("accept")||action.equals("decline")){
                    if(action.equals("accept"))QueueAlerts.notifyAccepted(this);
                    dismissReady();
                    readyWaiting=true;previous="";if(latest!=null)render(latest);
                    info.setText(Language.t(action.equals("accept")?"Esperando al resto de jugadores…":"Partida rechazada"));
                } else if(action.equals("chatSend")){
                    timer.removeCallbacks(chatPoll);timer.post(chatPoll);
                } else if(action.equals("lobby")){
                    previous="";
                    info.setText(Language.t("Sala creada"));
                } else info.setText(Language.t(demo==null?"Acción enviada":"Demo · Acción simulada"));
                if(!waiting.isEmpty()){waiting.remove().run();return;}
                if(visible)timer.postDelayed(poll,read?1200:20);
            });
        });
    }

    private void recoverLeagueConnection(Bridge client,int session){
        String code=new PairStore(this).load();
        if(code==null){if(visible)timer.postDelayed(poll,6000);return;}
        busy=true;
        worker.execute(()->{
            Bridge candidate;
            try{candidate=Bridge.reconnect(code);}catch(Exception e){candidate=null;}
            Bridge result=candidate;
            runOnUiThread(()->{
                if(session!=generation || bridge!=client)return;
                busy=false;
                if(result!=null){
                    client.adoptAddress(result);
                    if(visible)Bridge.startHeartbeat(client);
                    if(game.equals("lol"))QueueAlerts.syncAutoAccept(QueueAlerts.autoAccept(this));
                    new PairStore(this).save(client.savedCode());
                }
                if(!waiting.isEmpty()){waiting.remove().run();return;}
                if(visible)timer.postDelayed(poll,result==null?6000:20);
            });
        });
    }

    private void dismissReady(){
        readyWaiting=false;
        if(readyDialog!=null){readyDialog.dismiss();readyDialog=null;readyRing=null;}
    }
    private Dialog readyDialog;
    private ReadyRing readyRing;
    private void showReady(){
        if(readyWaiting){status.setText(Language.t("Esperando al resto de jugadores…"));return;}
        status.setText(Language.t("Partida encontrada"));
        if(readyDialog!=null){
            if(readyRing!=null)readyRing.update(readyDeadline,readyDuration);
            return;
        }
        readyDialog=new Dialog(this);
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Rift.INK);
        box.setPadding(dp(16),dp(4),dp(16),dp(8));
        readyRing=new ReadyRing(this);
        readyRing.update(readyDeadline,readyDuration);
        box.addView(readyRing,-1,dp(280));
        for(String action:new String[]{"accept","decline"}){
            boolean yes=action.equals("accept");
            Button b=new Button(this);
            b.setText(Language.t(yes?"ACEPTAR":"RECHAZAR"));
            b.setTextColor(yes?Rift.BLUE:Rift.GOLD);
            b.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);
            Rift.buttonStyle(b,yes);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));
            lp.leftMargin=dp(4);lp.rightMargin=dp(4);
            box.addView(b,lp);
            b.setOnClickListener(v->{
                if(busy)return;
                for(int i=0;i<box.getChildCount();i++)if(box.getChildAt(i) instanceof Button)box.getChildAt(i).setEnabled(false);
                request(action,null,null);
            });
        }
        readyDialog.setContentView(box);
        readyDialog.setCancelable(false);
        readyDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        readyDialog.show();
    }
    private void spacer(){
        panel.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(12),1));
    }
    private String position(String role){
        int index=roleIndex(role);
        if(index>=0)return Language.t(positions[index]);
        return role.isEmpty()?Language.t("Sin asignar"):role;
    }
    private void notice(String text){Toast.makeText(this,Language.t(text),Toast.LENGTH_SHORT).show();}
    private void invitations(JSONObject state){
        JSONArray list=state.optJSONArray("invites");
        for(int i=0;list!=null && i<list.length();i++){
            JSONObject invitation=list.optJSONObject(i);
            String modeName="Partida";
            for(int k=0;k<queues.length;k++)if(queues[k]==invitation.optInt("queue"))modeName=modes[k];
            section("Invitación de "+invitation.optString("name")+" · "+modeName);
            LinearLayout actions=new LinearLayout(this);
            for(String op:new String[]{"accept","decline"}){
                boolean yes=op.equals("accept");
                Button b=button(yes?"Aceptar":"Rechazar",()->request("reply",invitation.optString("id"),op));
                if(yes&&!invitation.optBoolean("allowed",true)){b.setEnabled(false);b.setAlpha(.45f);}
                panel.removeView(b);actions.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
            }
            add(actions);
        }
    }
    private void menuLink(String title,Runnable action){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        TextView link=Rift.text(this,Language.t(title).toUpperCase(java.util.Locale.ROOT),15,Rift.GOLD);
        link.setGravity(Gravity.CENTER);link.setPadding(dp(10),0,dp(10),0);
        row.addView(link,-2,dp(44));
        row.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        row.setOnClickListener(v->action.run());add(row);
    }
    private void modes(boolean back){
        clear();status.setText(Language.t("Crear sala"));
        autoAccept.setVisibility(View.GONE);
        if(!back && latest!=null)invitations(latest);
        LinearLayout tabs=new LinearLayout(this);
        for(int i=0;i<4;i++){
            int category=i;
            boolean chosen=group[mode]==i;
            LinearLayout tile=new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);
            tile.addView(new ModeIcon(this,i,chosen),dp(48),dp(48));
            String caption=i==0?"SUMMONER’S\nRIFT":i==1?"LEAGUE\nCLASSIC":categories[i].toUpperCase(java.util.Locale.ROOT);
            TextView name=Rift.text(this,caption,12,chosen?0xffffe2a8:Rift.GOLD);
            name.setGravity(Gravity.CENTER);name.setMaxLines(2);
            tile.addView(name,-1,dp(34));
            tile.addView(new MenuAccent(this,chosen?Rift.GOLD:0x00000000,false),dp(52),dp(6));
            tile.setOnClickListener(v->{
                for(int k=0;k<group.length;k++)if(group[k]==category){mode=k;break;}
                modes(back);
            });
            tabs.addView(tile,new LinearLayout.LayoutParams(0,dp(92),1));
        }
        add(tabs);
        TextView training=control("✧  "+Language.t(categories[4]),group[mode]==4?Rift.BLUE:Rift.GOLD,()->{
            for(int k=0;k<group.length;k++)if(group[k]==4){mode=k;break;}
            modes(back);
        });
        LinearLayout trainingRow=new LinearLayout(this);trainingRow.setGravity(Gravity.CENTER_VERTICAL);
        trainingRow.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        training.setTextSize(15);
        trainingRow.addView(training,dp(172),dp(34));
        trainingRow.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        add(trainingRow);
        panel.addView(new MenuAccent(this,Rift.GOLD,false),-1,dp(7));
        TextView description=Rift.text(this,Language.t(new String[]{
            "Partidas en la Grieta del Invocador.","Versión clásica de League of Legends.",
            "Combate en el Abismo de los Lamentos.","Combates en la Arena.","Practica con tu campeón."
        }[group[mode]]),14,Rift.IVORY);
        description.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.ITALIC);
        description.setPadding(dp(6),dp(5),dp(6),dp(8));add(description);
        for(int i=0;i<modes.length;i++){
            if(group[i]!=group[mode])continue;
            int index=i;
            boolean selected=mode==i;
            LinearLayout choice=new LinearLayout(this);choice.setGravity(Gravity.CENTER_VERTICAL);
            choice.setPadding(dp(12),0,dp(8),0);
            choice.setBackground(Rift.queueRow(selected));
            if(selected)choice.addView(new MenuAccent(this,Rift.BLUE,true),dp(32),dp(32));
            else choice.addView(Rift.text(this,"◇",22,Rift.GOLD),dp(32),-2);
            LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(dp(6),0,0,0);
            TextView title=Rift.text(this,modes[i].toUpperCase(java.util.Locale.ROOT)+(modeUnavailable(i)?" · 🔒":""),17,selected?Rift.BLUE:Rift.IVORY);
            title.setLetterSpacing(.06f);labels.addView(title);
            if(selected && (i==0 || i==4)){
                TextView detail=Rift.text(this,Language.t(i==0?"Campeones elegidos antes de buscar":"Selección y catálogo de la versión clásica"),14,Rift.IVORY);
                detail.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.ITALIC);
                labels.addView(detail);
            }
            choice.addView(labels);
            choice.setOnClickListener(v->{mode=index;modes(back);});
            panel.addView(choice,-1,dp(selected && i==0?48:38));
        }
        spacer();
        Button confirm=button("Confirmar",()->request("lobby",queues[mode],null));
        confirm.setEnabled(!modeUnavailable(mode));
        confirm.setTextSize(18);confirm.setMinHeight(dp(48));
        if(back)menuLink("Volver a la sala",()->render(latest));
        else menuLink("Volver",this::backFromModes);
        if(!back)button(MatchSound.enabled(this)?"Sonido de partida: activado":"Sonido de partida: silenciado",()->{
            MatchSound.setEnabled(this,!MatchSound.enabled(this));
            modes(false);
        });
    }
    private boolean modeUnavailable(int index){
        JSONArray unavailable=latest==null?null:latest.optJSONArray("unavailableModes");
        for(int i=0;unavailable!=null && i<unavailable.length();i++)
            if(unavailable.optInt(i)==queues[index])return true;
        return false;
    }
    private void member(JSONObject p,boolean showRoles){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Rift.lobbyCard(this));
        row.setPadding(dp(8),dp(3),dp(8),dp(3));
        ImageView avatar=new ImageView(this);
        Picker.profile(avatar,p.optInt("icon"));
        avatar.setBackground(Rift.frame(Rift.INK,Rift.GOLD,dp(1)));
        avatar.setPadding(4,4,4,4);
        avatar.setClipToOutline(true);
        avatar.setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View view,android.graphics.Outline out){out.setRoundRect(0,0,view.getWidth(),view.getHeight(),dp(3));}
        });
        row.addView(avatar,dp(40),dp(40));
        View divider=new View(this);divider.setBackgroundColor(0xff806e47);
        LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(dp(1),dp(34));
        line.leftMargin=dp(8);row.addView(divider,line);
        LinearLayout names=new LinearLayout(this);names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(10),0,0,0);
        TextView name=Rift.text(this,p.optString("name"),18,0xffffe2a8);
        name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        names.addView(name);
        row.addView(names,new LinearLayout.LayoutParams(0,-2,1));
        if(p.optBoolean("leader")){
            TextView crown=Rift.text(this,"♛",20,Rift.GOLD);
            row.addView(crown,dp(26),-2);
        }
        String target=p.optString("manage");
        String profile=p.optString("profile");
        if(!target.isEmpty() || !profile.isEmpty()){
            TextView actions=Rift.text(this,"⋮",22,Rift.GOLD);
            actions.setGravity(Gravity.CENTER);
            actions.setContentDescription(Language.t("Gestionar a ")+p.optString("name"));
            actions.setOnClickListener(v->manageMember(v,p.optString("name"),target,profile));
            row.addView(actions,dp(44),dp(44));
        }
        if(!showRoles){addLobbyMember(row);return;}
        LinearLayout preferences=new LinearLayout(this);
        preferences.setGravity(Gravity.CENTER_VERTICAL);
        for(String key:new String[]{"first","second"}){
            int role=roleIndex(p.optString(key));
            RoleIcon icon=new RoleIcon(this,role,false);
            String label=position(p.optString(key));
            icon.setContentDescription(label);
            preferences.addView(icon,dp(24),dp(24));
            TextView text=Rift.text(this,label,12,Rift.GOLD);
            text.setPadding(0,0,dp(8),0);preferences.addView(text);
        }
        names.addView(preferences);addLobbyMember(row);
    }
    private void addLobbyMember(View row){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(4);panel.addView(row,lp);
    }
    private void lobbyTeamHeader(JSONObject state,int count){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=Rift.text(this,Language.t("Equipo")+" · "+count+
            (group[mode]==3?"":"/"+LeagueLobbySize.capacity(queues[mode])),20,Rift.GOLD);
        row.addView(heading,-2,-2);
        row.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        View privacy=lobbyPrivacy(state);
        if(privacy!=null)row.addView(privacy,-2,-2);
        add(row);
    }
    private View lobbyPrivacy(JSONObject state){
        String type=state.optString("partyType");
        if(!type.equals("open") && !type.equals("closed"))return null;
        boolean open=type.equals("open"),canChange=state.optBoolean("canChangePrivacy");
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=Rift.text(this,open?"Sala abierta":"Sala cerrada",11,Rift.GOLD);
        label.setPadding(dp(4),0,0,0);
        row.addView(label,-2,-2);
        LobbyPrivacyToggle toggle=new LobbyPrivacyToggle(this,open);
        row.addView(toggle,dp(48),dp(32));
        row.setContentDescription(Language.t(open?"Sala abierta":"Sala cerrada")+". "+
            Language.t(open?"Los amigos pueden unirse sin invitación":"Solo con invitación"));
        row.setEnabled(canChange);
        if(canChange)row.setOnClickListener(v->request("partyType",open?"closed":"open",null));
        return row;
    }
    private void manageMember(View anchor,String name,String target,String profile){
        LinearLayout options=new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setPadding(dp(6),dp(6),dp(6),dp(6));
        PopupWindow menu=new PopupWindow(options,dp(208),-2,true);
        menu.setBackgroundDrawable(Rift.frame(Rift.INK,Rift.GOLD,dp(1)));
        menu.setOutsideTouchable(true);menu.setElevation(dp(8));
        if(!profile.isEmpty()){
            TextView item=Rift.text(this,Language.t("Ver historial y rango"),16,Rift.GOLD);
            item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(12),0,dp(8),0);
            options.addView(item,-1,dp(44));
            item.setOnClickListener(v->{menu.dismiss();HistoryActivity.openProfile(this,false,demo!=null,profile,name);});
        }
        for(int i=0;!target.isEmpty() && i<2;i++){
            final boolean kick=i==0;
            String label=Language.t(kick?"Expulsar":"Dar liderazgo");
            TextView item=Rift.text(this,label,16,kick?0xffffa69a:Rift.GOLD);
            item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(12),0,dp(8),0);
            options.addView(item,-1,dp(44));
            item.setOnClickListener(v->{
                menu.dismiss();
                String message=String.format(java.util.Locale.ROOT,
                    Language.t(kick?"¿Expulsar a %s de la sala?":"¿Dar el liderazgo a %s?"),name);
                Rift.skin(new AlertDialog.Builder(this).setTitle(label).setMessage(message)
                    .setNegativeButton(Language.t("Cancelar"),null)
                    .setPositiveButton(Language.t("Confirmar"),(d,w)->request(kick?"kick":"promote",target,null)).show());
            });
        }
        menu.showAsDropDown(anchor,-dp(160),0);
    }
    private void refreshChat(){
        AlertDialog dialog=chatDialog;
        if(!visible || dialog==null || !dialog.isShowing() || (bridge==null && demo==null))return;
        if(busy || chatLoading){
            timer.postDelayed(chatPoll,500);
            return;
        }
        chatLoading=true;
        Bridge client=bridge;
        Demo preview=demo;
        worker.execute(()->{
            JSONArray messages=null;
            try{
                JSONObject result=preview!=null?preview.send("chat",null,null):client.send("chat",null,null);
                if(result!=null)messages=result.optJSONArray("messages");
            }catch(Exception ignored){}
            JSONArray result=messages;
            runOnUiThread(()->{
                chatLoading=false;
                if(chatDialog!=dialog || !dialog.isShowing())return;
                if(result!=null){
                    String value=result.toString();
                    if(!value.equals(chatPrevious)){
                        boolean bottom=chatScroll.getScrollY()+chatScroll.getHeight()>=chatHistory.getHeight()-dp(32);
                        chatPrevious=value;
                        StringBuilder lines=new StringBuilder();
                        for(int i=0;i<result.length();i++){
                            JSONObject message=result.optJSONObject(i);
                            if(message!=null)lines.append(message.optString("name")).append(": ").append(message.optString("body")).append("\n");
                        }
                        chatHistory.setText(lines.length()==0?Language.t("Todavía no hay mensajes."):lines.toString());
                        if(bottom || result.length()==0)chatScroll.post(()->{if(chatDialog==dialog)chatScroll.fullScroll(View.FOCUS_DOWN);});
                    }
                }else if(chatPrevious.isEmpty())chatHistory.setText(Language.t("Esperando al chat de League…"));
                timer.removeCallbacks(chatPoll);
                if(visible)timer.postDelayed(chatPoll,1500);
            });
        });
    }
    private void showChat(){
        if(chatDialog!=null && chatDialog.isShowing())return;
        unread.opened("draft");
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(8),dp(16),0);
        chatScroll=new ScrollView(this);
        chatHistory=Rift.text(this,"Cargando…",14,Rift.IVORY);
        chatPrevious="";
        chatScroll.addView(chatHistory);
        box.addView(chatScroll,-1,dp(220));
        EditText input=new EditText(this);
        chatInput=input;
        input.setHint(Language.t("Escribe un mensaje"));
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(400)});
        box.addView(input);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Champ Select Chat").setView(box)
            .setNegativeButton(Language.t("Cerrar"),null)
            .setPositiveButton(Language.t("Enviar"),null).show();
        chatDialog=dialog;
        dialog.setOnDismissListener(d->{
            if(chatDialog==dialog){chatDialog=null;timer.removeCallbacks(chatPoll);unread.dismissed("draft");}
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String message=input.getText().toString().trim();
            if(message.isEmpty())return;
            input.setText(Language.t(""));request("chatSend",message,null);
        });
        Rift.skin(dialog);
        timer.post(chatPoll);
    }
    private int roleIndex(String role){
        role=role==null?"":role.toUpperCase(java.util.Locale.ROOT);
        for(int i=0;i<roles.length;i++)if(roles[i].equals(role))return i;
        return -1;
    }
    private void classicPositions(JSONObject state){
        section("Posiciones");
        String[] selected={state.optString("first"),state.optString("second"),state.optString("third")};
        for(int i=0;i<3;i++){
            final int index=i;
            String role=selected[i];int number=roleIndex(role);
            TextView item=control((i+1)+" · "+Language.t(number<0?"Sin elegir":positions[number]),Rift.GOLD,()->{
                String[] names=new String[5];
                for(int r=0;r<5;r++)names[r]=Language.t(positions[r]);
                Rift.skin(new AlertDialog.Builder(this).setTitle(Language.t("Posiciones"))
                    .setItems(names,(d,r)->{
                        String old=selected[index],chosen=roles[r];
                        for(int j=0;j<3;j++)if(j!=index && chosen.equals(selected[j]))selected[j]=old;
                        selected[index]=chosen;
                        java.util.HashSet<String> used=new java.util.HashSet<>();
                        for(int j=0;j<3;j++){
                            if(roleIndex(selected[j])<0 || !used.add(selected[j])){
                                for(int k=0;k<5;k++)if(used.add(roles[k])){selected[j]=roles[k];break;}
                            }
                        }
                        request("classicRoles",new JSONArray(java.util.Arrays.asList(selected)),null);
                    }).setNegativeButton(Language.t("Cancelar"),null).show());
            });
            add(item);
        }
    }
    private void quickChange(int slot,String field,Object value){
        if(latest==null || !latest.optString("phase").equals("Lobby") || !latest.has("quickSlots"))return;
        try{request("quickSlot",slot,new JSONObject().put("field",field).put("value",value));}
        catch(org.json.JSONException ignored){}
    }
    private void quickLobby(JSONObject state,JSONArray slots){
        if(slots==null)return;
        section("Selecciones de Swiftplay");
        TextView hint=Rift.text(this,Language.t("Elige campeón y posición antes de buscar partida."),13,Rift.IVORY);
        add(hint);
        for(int i=0;i<slots.length() && i<(state.optInt("quickPartySize")>=5?1:2);i++){
            JSONObject slot=slots.optJSONObject(i);
            if(slot==null)continue;
            final int index=i;
            int champion=slot.optInt("championId"),role=roleIndex(slot.optString("positionPreference"));
            String name=Picker.name(referenceCatalog.optJSONArray("champions"),champion);
            if(!slot.optString("championName").isEmpty())name=slot.optString("championName");
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Rift.lobbyCard(this));row.setPadding(dp(8),dp(4),dp(8),dp(4));
            ImageView icon=new ImageView(this);Picker.portrait(icon,champion);
            row.addView(icon,dp(44),dp(44));
            LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(dp(10),0,0,0);
            labels.addView(Rift.text(this,Language.t(i==0?"Principal":"Secundaria")+" · "+Language.t(role>=0?positions[role]:"Sin elegir"),14,Rift.GOLD));
            labels.addView(Rift.text(this,champion>0?name:Language.t("Sin elegir"),17,Rift.IVORY));
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(Rift.text(this,"›",24,Rift.GOLD));
            row.setOnClickListener(v->quickEditor(slots,index));add(row);
        }
    }
    private void quickEditor(JSONArray slots,int index){
        JSONObject slot=slots.optJSONObject(index);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12),dp(8),dp(12),dp(8));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t(index==0?"Principal":"Secundaria"))
            .setView(box).setNegativeButton(Language.t("Cerrar"),null).create();
        String[] labels={"Elegir campeón","Cambiar posición","Cambiar hechizo D","Cambiar hechizo F"};
        for(int i=0;i<labels.length;i++){
            final int action=i;
            TextView item=Rift.text(this,Language.t(labels[i]),16,Rift.GOLD);
            item.setGravity(Gravity.CENTER_VERTICAL);box.addView(item,-1,dp(46));
            item.setOnClickListener(v->{
                dialog.dismiss();
                if(action==0){request("quickChampions",index,null);return;}
                if(action==1){
                    java.util.ArrayList<Integer> allowed=new java.util.ArrayList<>();
                    java.util.ArrayList<String> names=new java.util.ArrayList<>();
                    JSONObject other=slots.optJSONObject(1-index);
                    for(int r=0;r<5;r++)if(other==null || !roles[r].equals(other.optString("positionPreference"))){
                        allowed.add(r);names.add(Language.t(positions[r]));
                    }
                    Rift.skin(new AlertDialog.Builder(this).setTitle(Language.t("Cambiar posición"))
                        .setItems(names.toArray(new String[0]),(d,n)->quickChange(index,"positionPreference",roles[allowed.get(n)]))
                        .setNegativeButton(Language.t("Cancelar"),null).show());
                }else{
                    String field=action==2?"spell1":"spell2";
                    Picker.show(this,"Cambiar hechizo",referenceCatalog.optJSONArray("spells"),false,
                        spell->quickChange(index,field,spell.optInt("id")));
                }
            });
        }
        dialog.show();Rift.skin(dialog);
    }
    private void lobbyPositions(JSONObject state){
        int first=roleIndex(state.optString("first")),second=roleIndex(state.optString("second"));
        String autofill=state.optString("autofill");
        LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);
        group.setPadding(0,dp(10),0,dp(4));
        LinearLayout title=new LinearLayout(this);title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(Rift.text(this,"Posiciones",20,Rift.GOLD),-2,-2);
        title.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
        if(!autofill.isEmpty()){
            TextView indicator=Rift.text(this,autofill.equals("protected")?"Autofill protegido":"Autofill posible",10,
                autofill.equals("protected")?Rift.BLUE:Rift.GOLD);
            title.addView(indicator,-2,-2);
        }
        group.addView(title);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        for(int slot=0;slot<2;slot++){
            final int selectedSlot=slot,role=slot==0?first:second;
            LinearLayout chip=new LinearLayout(this);chip.setGravity(Gravity.CENTER);
            chip.setBackground(Rift.lobbyPill(this));
            chip.addView(LeagueRolePicker.badge(this,role,true,priorityRole(state,role)),dp(34),dp(34));
            TextView label=Rift.text(this,role<0?"Sin elegir":positions[role],13,Rift.IVORY);
            chip.addView(label);
            chip.setContentDescription(Language.t(slot==0?"Posición principal":"Posición secundaria")+
                ": "+Language.t(role<0?"Sin elegir":positions[role]));
            chip.setOnClickListener(v->positions(state,selectedSlot,v));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(38),1);
            lp.rightMargin=dp(5);row.addView(chip,lp);
        }
        row.setPadding(0,dp(6),0,0);
        group.addView(row);add(group);
    }
    private void lobbyModeCard(){
        LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Rift.lobbyCard(this));card.setPadding(dp(10),dp(6),dp(10),dp(6));
        card.addView(new ModeIcon(this,group[mode]==4?0:group[mode],true),dp(52),dp(52));
        View divider=new View(this);divider.setBackgroundColor(Rift.GOLD);
        LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(dp(1),dp(36));
        line.leftMargin=dp(6);line.rightMargin=dp(12);card.addView(divider,line);
        LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);
        text.addView(Rift.text(this,Language.t(modes[mode]),19,0xffffe2a8));
        text.addView(Rift.text(this,Language.t(categories[group[mode]]),13,Rift.IVORY));
        card.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        card.setOnClickListener(v->modes(true));add(card);
    }
    private void confirmLeaveLobby(){
        Rift.skin(new AlertDialog.Builder(this).setTitle(Language.t("¿Salir de la sala?"))
            .setPositiveButton(Language.t("Salir"),(d,i)->request("leave",null,null))
            .setNegativeButton(Language.t("Volver"),null).show());
    }
    private void lobbyActions(){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
        TextView leave=Rift.text(this,"⇥  "+Language.t("Salir de la sala"),14,Rift.GOLD);
        leave.setGravity(Gravity.CENTER);leave.setOnClickListener(v->confirmLeaveLobby());
        TextView invite=Rift.text(this,"＋  "+Language.t("Invitar a la sala"),14,Rift.GOLD);
        invite.setGravity(Gravity.CENTER);
        invite.setOnClickListener(v->request("friends",null,null));
        row.addView(leave,new LinearLayout.LayoutParams(0,dp(44),1));
        row.addView(invite,new LinearLayout.LayoutParams(0,dp(44),1));
        dock.addView(row,-1,-2);
    }
    private boolean priorityRole(JSONObject state,int role){
        JSONArray priority=state.optJSONArray("priorityRoles");
        for(int i=0;role>=0 && role<5 && priority!=null && i<priority.length();i++)
            if(roles[role].equals(priority.optString(i)))return true;
        return false;
    }
    private void positions(JSONObject state,int slot,View anchor){
        LeagueRolePicker picker=new LeagueRolePicker(this,state.optString("first"),state.optString("second"),
            slot,state.optJSONArray("priorityRoles"));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Cambiar posiciones")).setView(picker)
            .setPositiveButton(Language.t("Guardar"),(d,w)->request("roles",picker.first(),picker.second()))
            .setNegativeButton(Language.t("Cancelar"),null).create();
        dialog.show();Rift.skin(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(picker.valid());
        picker.onChange(()->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(picker.valid()));
    }
    private long penaltyRemaining(){
        return Math.max(0,(penaltyDeadline-SystemClock.elapsedRealtime()+999)/1000);
    }
    private String formatPenalty(long seconds){
        return seconds>=3600?String.format(java.util.Locale.ROOT,"%d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60):
            String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
    }
    private String penaltyTitle(){
        return Language.t(penaltyDodge?"Dodge reciente":"Penalización de cola");
    }
    private void updatePenalty(JSONObject state){
        if(!state.has("penaltySeconds"))return;
        long seconds=state.optLong("penaltySeconds");
        long dodge=state.optLong("dodgePenaltySeconds");
        state.remove("penaltySeconds");state.remove("dodgePenaltySeconds");
        long old=penaltyDeadline;
        boolean wasDodge=penaltyDodge;
        if(seconds<=0 && dodge<=0){
            penaltyClock.clear();penaltyDeadline=0;penaltyDodge=false;penaltySeen=false;
            if(penaltyDialog!=null)penaltyDialog.dismiss();
            timer.removeCallbacks(tickPenalty);return;
        }
        penaltyDodge=dodge>0;
        penaltyDeadline=penaltyClock.update("queue",(dodge>0?dodge:seconds)*1000,SystemClock.elapsedRealtime());
        if(old==0 || penaltyDeadline>old+3000 || wasDodge!=penaltyDodge)penaltySeen=false;
        if(visible && penaltyRemaining()>0){
            if(!penaltySeen)showPenalty();
            timer.removeCallbacks(tickPenalty);timer.post(tickPenalty);
        }
    }
    private void showPenalty(){
        if(penaltyRemaining()==0 || (penaltyDialog!=null && penaltyDialog.isShowing()))return;
        penaltySeen=true;
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);
        box.setPadding(dp(20),dp(12),dp(20),dp(16));
        TextView message=Rift.text(this,Language.t(penaltyDodge?
            "Has dodgeado recientemente. Espera antes de buscar otra partida.":
            "Espera antes de buscar otra partida."),16,Rift.IVORY);
        message.setGravity(Gravity.CENTER);box.addView(message);
        penaltyDialogTime=Rift.text(this,formatPenalty(penaltyRemaining()),32,Rift.GOLD);
        penaltyDialogTime.setGravity(Gravity.CENTER);box.addView(penaltyDialogTime);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(penaltyTitle()).setView(box).create();
        LinearLayout actions=new LinearLayout(this);
        LinearLayout.LayoutParams actionRow=new LinearLayout.LayoutParams(-1,dp(48));
        actionRow.topMargin=dp(16);
        if(demo!=null && penaltyDodge){
            TextView skip=control(Language.t("Saltar espera"),Rift.IVORY,()->{
                if(demo!=null){dialog.dismiss();request("skipPenalty",null,null);}
            });
            skip.setBackground(ConnectionStyle.background(this,false));
            LinearLayout.LayoutParams skipParams=new LinearLayout.LayoutParams(0,-1,1);
            skipParams.rightMargin=dp(8);actions.addView(skip,skipParams);
        }
        TextView ok=control("OK",Rift.BLUE,dialog::dismiss);
        ok.setBackground(ConnectionStyle.background(this,true));
        actions.addView(ok,new LinearLayout.LayoutParams(0,-1,1));
        box.addView(actions,actionRow);
        penaltyDialog=dialog;
        dialog.setOnDismissListener(d->{
            if(penaltyDialog==dialog){penaltyDialog=null;penaltyDialogTime=null;}
        });
        dialog.show();Rift.skin(dialog);
    }
    private void render(JSONObject state) {
        lobbyChatButton=null;draftChatButton=null;
        String chatPhase=state.optString("phase");
        selectChat(chatPhase.equals("Lobby") || chatPhase.equals("Matchmaking")?"lobby":
            chatPhase.equals("ChampSelect")?"draft":"");
        if(demo==null)ConnectionWidget.publish(this,ConnectionWidget.LOL,state.optString("phase"),state.optInt("queue",0));
        autoAccept.setVisibility(View.VISIBLE);
        penaltyNotice=null;
        draftClock=null;
        draftProgressBar=null;
        pickClocks.clear();
        clear();
        String phase=state.optString("phase");
        lobbyDisconnect.setAvailable(phase.equals("Lobby"));
        if(!phase.equals("InProgress") && !phase.equals("GameStart"))inGameHistory=null;
        if(!phase.equals(currentPhase))((ScrollView)panel.getParent()).scrollTo(0,0);
        currentPhase=phase;
        if(!phase.equals("ChampSelect")){
            catalog=null;catalogRetryAt=0;pendingPickerTurn=null;
        }
        boolean selecting=phase.equals("ChampSelect");
        if(!phase.equals("Lobby") && !phase.equals("Matchmaking") && partyChat!=null){
            partyChat.close();partyChat=null;
        }
        headerRow.setVisibility(View.VISIBLE);
        headerRow.setCompact(selecting);
        if(selecting){
            autoAccept.setVisibility(View.GONE);
            panel.setPadding(dp(8),dp(4),dp(8),dp(4));
            info.setVisibility(View.GONE);
        }
        status.setTextSize(phase.equals("ChampSelect")?21:34);
        if(!phase.equals("ReadyCheck"))dismissReady();
        status.setText(phase);
        if(penaltyRemaining()>0){
            penaltyNotice=control(penaltyTitle()+" · "+formatPenalty(penaltyRemaining()),Rift.GOLD,this::showPenalty);
            add(penaltyNotice);
        }
        switch(phase){
            case "None":modes(false);button("Historial y rango",()->HistoryActivity.open(this,false,demo!=null));return;
            case "Lobby":
                status.setVisibility(View.GONE);
                queueStart=0;
                for(int i=0;i<queues.length;i++)if(queues[i]==state.optInt("queue"))mode=i;
                placeAutoAccept(true);
                backgroundAlertControl();
                lobbyModeCard();
                if(state.has("quickSlots"))quickLobby(state,state.optJSONArray("quickSlots"));
                else if(group[mode]==0 && queues[mode]!=480)lobbyPositions(state);
                else if(queues[mode]==480)section("Configura los campeones en el cliente de League.");
                else if(queues[mode]==4310)classicPositions(state);
                invitations(state);
                if(demo!=null && state.has("invitedFriend"))
                    section(Language.t("Invitación enviada a ")+state.optString("invitedFriend"));
                JSONArray members=state.optJSONArray("members");
                lobbyTeamHeader(state,members==null?0:members.length());
                for(int i=0;members!=null && i<members.length();i++)member(members.optJSONObject(i),group[mode]==0 && queues[mode]!=480);
                dock.setBackgroundColor(0xff06141d);
                lobbyActions();
                lobbyChatButton=button("Chat de la sala",this::showPartyChat);updateChatBadges();
                LinearLayout ornament=new LinearLayout(this);ornament.setGravity(Gravity.CENTER_VERTICAL);
                ornament.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
                ornament.addView(new MenuAccent(this,Rift.GOLD,true),dp(14),dp(14));
                ornament.addView(new MenuAccent(this,Rift.GOLD,false),new LinearLayout.LayoutParams(0,dp(8),1));
                dock.addView(ornament,-1,dp(14));
                Button search=queues[mode]==-1
                    ?button("Iniciar práctica",()->request("practice",null,null))
                    :button("Buscar partida",this::searchWithAlerts);
                search.setEnabled(queues[mode]==-1 || !penaltyDodge || penaltyRemaining()==0);
                if(queues[mode]==480){
                    JSONArray slots=state.optJSONArray("quickSlots");
                    int required=state.optInt("quickPartySize")>=5?1:2;
                    boolean ready=slots!=null && slots.length()>=required;
                    for(int i=0;ready && i<required;i++){
                        JSONObject slot=slots.optJSONObject(i);
                        ready=slot!=null && slot.optInt("championId")>0 && slot.optInt("spell1")>0 && slot.optInt("spell2")>0;
                    }
                    search.setEnabled(ready && (!penaltyDodge || penaltyRemaining()==0));
                }
                panel.removeView(search);
                LinearLayout footer=new LinearLayout(this);
                footer.setPadding(dp(16),dp(4),dp(16),dp(8));
                footer.addView(search,-1,dp(54));dock.addView(footer,-1,-2);
                button("Historial y rango",()->HistoryActivity.open(this,false,demo!=null));
                break;
            case "Matchmaking":case "ReadyCheck":
                status.setText(Language.t(phase.equals("ReadyCheck")?"Partida encontrada":"Buscando partida"));
                section(modes[mode]);
                if(phase.equals("Matchmaking")){
                    lobbyChatButton=button("Chat de la sala",this::showPartyChat);updateChatBadges();
                    if(queueStart>0){
                        queueClock=new Chronometer(this);
                        queueClock.setBase(queueStart);queueClock.setTextSize(40);queueClock.setGravity(Gravity.CENTER);
                        queueClock.setTextColor(Rift.GOLD);add(queueClock);queueClock.start();
                    }else section("Tiempo de cola no disponible");
                    add(new QueueRankCard(this,false,demo!=null,bridge,queues[mode]));
                }
                spacer();
                if(phase.equals("ReadyCheck")){
                    if(demo==null && QueueAlerts.autoAccept(this) && !QueueAlerts.autoFailed){
                        status.setText(Language.t("Autoaceptando partida…"));
                    }else showReady();
                }
                else {
                    button("Cancelar búsqueda",()->request("cancel",null,null));
                    backgroundAlertControl();
                    button("Historial y rango",()->HistoryActivity.openQueue(this,false,demo));
                }
                break;
            case "EndOfGame":
                status.setText(Language.t("Partida terminada"));
                button("Volver a la sala",()->request("playAgain",null,null));
                button("Salir",()->request("leaveAfterGame",null,null));
                break;
            case "GameStart":
                status.setText(Language.t("Cargando partida"));
                section("La partida está iniciándose");
                button("Historial y rango",()->HistoryActivity.open(this,false,demo!=null));
                break;
            case "Reconnect":
                status.setText(Language.t("Reconectando a la partida"));
                break;
            case "WaitingForStats":
                status.setText(Language.t("Esperando resultados"));
                break;
            case "InProgress":
                status.setText(Language.t("En partida"));
                section("Partida en curso");
                button("Historial y rango",()->HistoryActivity.open(this,false,demo!=null));
                if(inGameHistory==null)inGameHistory=new InGameHistory(this,false,demo!=null);
                add(inGameHistory);
                break;
            case "ChampSelect":
                status.setText(Language.t("Selección de campeón"));
                draftHeader(state);
                incomingSwaps(state);
                Runnable dodge=()->Rift.skin(
                    new AlertDialog.Builder(this).setTitle(Language.t("¿Dodgear la partida?"))
                    .setMessage(Language.t("Salir puede aplicar una penalización de cola y pérdida de PL."))
                    .setPositiveButton(Language.t("Salir"),(d,i)->request("dodge",null,null))
                    .setNegativeButton(Language.t("Volver"),null).show());
                LinearLayout tools=new LinearLayout(this);
                draftChatButton=draftControl("Champ Select Chat",Rift.GOLD,this::showChat);
                updateChatBadges();
                tools.addView(draftChatButton,new LinearLayout.LayoutParams(0,dp(36),1.4f));
                tools.addView(draftControl("Dodge",Rift.GOLD,dodge),new LinearLayout.LayoutParams(0,dp(36),0.6f));
                add(tools);
                draft(state);
                break;
            default:section("Esperando al cliente de League…");
        }
        if(!phase.equals("Lobby") && !selecting)
            button(demo==null?"Desconectar":"Salir de la demo",this::pairing).setTextSize(12);
    }

    private void draftHeader(JSONObject state){
        JSONObject bans=state.optJSONObject("banTeams");
        if(bans!=null && !state.optBoolean("aram")){
            LinearLayout strip=new LinearLayout(this);
            strip.addView(banStripView(bans.optJSONArray("ally"),state.optJSONArray("team"),true),new LinearLayout.LayoutParams(0,-2,1));
            strip.addView(banStripView(bans.optJSONArray("enemy"),state.optJSONArray("enemy"),false),new LinearLayout.LayoutParams(0,-2,1));
            add(strip);
        }
        String stage=state.optString("draftStage");
        String label;
        switch(stage){
            case "planning":label="Fase de preselección";break;
            case "ban":label="Fase de vetos";break;
            case "pick":label="Elección";break;
            case "finalization":label="Preparación final";break;
            default:label="Esperando turno";
        }
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Rift.frame(Rift.INK,0xff397680,dp(1)));
        row.setPadding(dp(12),dp(4),dp(12),dp(4));
        row.addView(Rift.text(this,label,16,Rift.GOLD),new LinearLayout.LayoutParams(0,-2,1));
        if(state.has("positionSwaps") || state.has("pickOrderSwaps")){
            TextView simulate=Rift.text(this,"⇄",24,Rift.BLUE);
            simulate.setGravity(Gravity.CENTER);
            simulate.setContentDescription(Language.t("Intercambios"));
            simulate.setOnClickListener(v->draftSwaps(state));
            row.addView(simulate,dp(44),dp(40));
        }
        if(draftDeadline>0){
            int color=enemyPicking(state)?ENEMY_TURN:Rift.BLUE;
            draftClock=Rift.text(this,"",28,color);
            row.addView(draftClock,-2,-2);
            if(draftDuration>0){
                LinearLayout header=new LinearLayout(this);
                header.setOrientation(LinearLayout.VERTICAL);
                header.addView(row,-1,-2);
                draftProgressBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
                draftProgressBar.setMax(1000);
                draftProgressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
                draftProgressBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff35232c));
                header.addView(draftProgressBar,-1,dp(5));
                add(header);
            }else add(row);
            timer.removeCallbacks(tickDraftClock);timer.post(tickDraftClock);
        }else add(row);
    }
    private boolean enemyPicking(JSONObject state){
        JSONArray enemies=state.optJSONArray("enemy");
        for(int i=0;enemies!=null && i<enemies.length();i++){
            JSONObject enemy=enemies.optJSONObject(i);
            JSONObject action=enemy==null?null:activeDraftAction(state,enemy.optInt("cellId",-1));
            if(action!=null && action.optString("type").equals("pick"))return true;
        }
        return false;
    }
    private JSONObject activeDraftAction(JSONObject state,int cell){
        JSONArray active=state.optJSONArray("activeActions");
        for(int i=0;active!=null && i<active.length();i++){
            JSONObject action=active.optJSONObject(i);
            if(action!=null && action.optInt("cellId",-1)==cell)return action;
        }
        return null;
    }
    private void draft(JSONObject state) {
        if(state.optBoolean("aram") || state.optBoolean("benchEnabled")){
            JSONArray champs=draftCatalog().optJSONArray("champions"),bench=state.optJSONArray("bench");
            JSONArray choices=state.optJSONArray("choices");
            if(choices!=null && choices.length()>0 && state.optInt("choiceActionId",-1)>=0){
                section("Elige tu campeón");
                LinearLayout options=new LinearLayout(this);
                for(int i=0;i<choices.length();i++){
                    int id=choices.optInt(i),action=state.optInt("choiceActionId");
                    ImageView icon=Rift.image(this,"champion",id);
                    icon.setContentDescription(Picker.name(champs,id));
                    icon.setOnClickListener(v->request("pick",id,action));
                    options.addView(icon,dp(64),dp(64));
                }
                add(options);
            }
            if(state.optBoolean("benchEnabled")){
                section("Reserva de campeones");
                LinearLayout row=new LinearLayout(this);
                for(int i=0;bench!=null && i<bench.length();i++){
                    int id=bench.optInt(i);
                    ImageView icon=Rift.image(this,"champion",id);
                    icon.setContentDescription(Picker.name(champs,id));
                    long wait=state.optLong("benchCooldownMs",0);
                    if(wait>0){icon.setAlpha(.4f);icon.setEnabled(false);
                        icon.postDelayed(()->{icon.setAlpha(1);icon.setEnabled(true);},wait);}
                    icon.setOnClickListener(v->request("bench",id,null));
                    row.addView(icon,dp(52),dp(52));
                }
                add(row);
            }
            draftRoster(state,champs);
            JSONArray trades=state.optJSONArray("championTrades");
            for(int i=0;trades!=null && i<trades.length();i++){
                JSONObject trade=trades.optJSONObject(i);
                int id=trade.optInt("id");
                String action="RECEIVED".equalsIgnoreCase(trade.optString("state"))?"accept":"request";
                if("AVAILABLE".equalsIgnoreCase(trade.optString("state")) || action.equals("accept"))
                    button("Intercambiar campeón · "+(trade.optInt("cellId")+1),()->request("trade",id,action));
            }
            return;
        }
        String turn=state.optString("turn");
        int id=state.optInt("actionId");
        JSONArray champs=draftCatalog().optJSONArray("champions");
        draftDock(state,champs,turn,id);
        int locked=state.optInt("locked");
        if(locked>0){
            int selected=state.optInt("skin"),base=state.optInt("skinBase",selected);
            if(selected<=0)selected=locked*1000;
            if(base<=0)base=locked*1000;
            JSONArray art=artwork.optJSONArray(String.valueOf(locked));
            String name=Picker.name(art,base);
            LinearLayout cosmetics=new LinearLayout(this);
            View skins=cosmeticControl("Aspectos",name,art,locked,base,selected,false,()->request("skins",locked,null));
            cosmetics.addView(skins,new LinearLayout.LayoutParams(0,dp(38),1));
            if(state.optBoolean("canChooseChroma")){
                View chroma=cosmeticControl("Croma",name,art,locked,base,selected,true,()->request("skins",locked,true));
                cosmetics.addView(chroma,new LinearLayout.LayoutParams(0,dp(38),1));
            }
            add(cosmetics);
        }
        draftRoster(state,champs);
    }
    private View cosmeticControl(String label,String name,JSONArray art,int champion,int base,int selected,
                                 boolean chroma,Runnable action){
        LinearLayout button=new LinearLayout(this);
        button.setGravity(Gravity.CENTER);button.setBackground(ConnectionStyle.background(this,false));
        ImageView icon=new ImageView(this);
        Picker.equippedIcon(icon,art,champion,base,selected,chroma,demo==null?bridge:null);
        button.addView(icon,dp(30),dp(30));
        TextView text=Rift.text(this,label,13,Rift.GOLD);
        text.setPadding(dp(6),0,dp(4),0);text.setSingleLine();button.addView(text);
        button.setContentDescription(Language.t(label)+(name.startsWith("#")?"":" · "+name));
        button.setOnClickListener(v->action.run());return button;
    }
    private JSONObject draftCatalog(){return catalog!=null?catalog:referenceCatalog;}
    private void openDraftPicker(String turn,int id){
        if(catalog!=null){request("championFavorites",turn,id);return;}
        pendingPickerTurn=turn;pendingPickerId=id;
        if(!busy)request("catalog",null,null);
    }
    private void draftSwaps(JSONObject state){
        JSONArray team=state.optJSONArray("team");
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        java.util.ArrayList<Runnable> actions=new java.util.ArrayList<>();
        for(int i=0;team!=null && i<team.length();i++){
            JSONObject player=team.optJSONObject(i);
            if(player==null)continue;
            int cell=player.optInt("cellId",-1);
            if(cell<0 || cell==state.optInt("localCell",-1))continue;
            String name=player.optString("name",Language.t("Aliado")+" "+(i+1));
            labels.add(name);actions.add(()->swapMenu(state,cell,name));
        }
        if(demo!=null){
            labels.add(Language.t("Simular solicitud de intercambio"));
            actions.add(()->new AlertDialog.Builder(this).setTitle(Language.t("Simular solicitud de intercambio"))
                .setItems(new String[]{Language.t("Cambiar pick order"),Language.t("Cambiar de rol")},
                    (d,i)->request("demoSwap",i==0?"order":"position",null)).show());
        }
        if(labels.isEmpty()){notice("No hay intercambios disponibles con este jugador.");return;}
        Rift.skin(new AlertDialog.Builder(this).setTitle(Language.t("Intercambios"))
            .setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run())
            .setNegativeButton(Language.t("Cancelar"),null).show());
    }

    private void draftRoster(JSONObject state,JSONArray champs){
        JSONArray allies=state.optJSONArray("team"), enemies=state.optJSONArray("enemy");
        boolean hideEnemies=state.optBoolean("aram") || state.optBoolean("benchEnabled");
        int count=Math.min(5,Math.max(allies==null?0:allies.length(),hideEnemies||enemies==null?0:enemies.length()));
        if(count==0)return;
        LinearLayout roster=new LinearLayout(this);
        roster.setOrientation(LinearLayout.VERTICAL);
        LinearLayout headings=new LinearLayout(this);
        for(String label:hideEnemies?new String[]{"TU EQUIPO"}:new String[]{"TU EQUIPO","EQUIPO RIVAL"}){
            TextView heading=Rift.text(this,Language.t(label),14,Rift.GOLD);
            headings.addView(heading,new LinearLayout.LayoutParams(0,dp(27),1));
        }
        roster.addView(headings);
        java.util.ArrayList<LinearLayout> rows=new java.util.ArrayList<>();
        for(int i=0;i<count;i++){
            LinearLayout line=new LinearLayout(this);
            for(boolean ally:hideEnemies?new boolean[]{true}:new boolean[]{true,false}){
                JSONArray team=ally?allies:enemies;
                JSONObject player=team==null?null:team.optJSONObject(i);
                View card=player==null?new View(this):draftCard(state,champs,player,ally,i);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
                lp.setMargins(dp(2),dp(2),dp(2),dp(2));
                line.addView(card,lp);
            }
            rows.add(line);
            roster.addView(line,-1,dp(76));
        }
        add(roster);
        // Fit the team rows into the scroll viewport whenever space permits.
        roster.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
            ScrollView scroll=(ScrollView)panel.getParent();
            int available=scroll.getHeight()-v.getTop()-dp(27)-panel.getPaddingBottom()-dp(10);
            if(available<=0)return;
            int minimum=Math.max(dp(54),Math.round(44*getResources().getDisplayMetrics().scaledDensity)+dp(10));
            int height=Math.max(minimum,Math.min(dp(100),available/count));
            int full=Math.max(dp(70),Math.round(48*getResources().getDisplayMetrics().scaledDensity)+dp(12));
            v.post(()->{
                for(LinearLayout row:rows){
                    for(int i=0;i<row.getChildCount();i++){
                        View role=row.getChildAt(i).findViewWithTag("draft-role-with-status");
                        if(role!=null)role.setVisibility(height<full?View.GONE:View.VISIBLE);
                    }
                    ViewGroup.LayoutParams lp=row.getLayoutParams();
                    if(lp.height!=height){lp.height=height;row.setLayoutParams(lp);}
                }
            });
        });
    }

    private View draftCard(JSONObject state,JSONArray champs,JSONObject player,boolean ally,int index){
        int cell=player.optInt("cellId",-1);
        boolean self=ally && cell==state.optInt("localCell",-1);
        JSONObject active=activeDraftAction(state,cell);
        boolean picking=active!=null && active.optString("type").equals("pick");
        JSONObject pick=DraftPickOrder.forCell(state,cell);
        boolean first=pick!=null && pick.optBoolean("first");
        int champion=player.optInt("championId");
        int hover=ally?player.optInt("pickHover"):0;
        if(self && state.optInt("hover")>0)hover=state.optInt("hover");
        boolean hovering=champion==0 && hover>0;
        if(hovering)champion=hover;
        FrameLayout card=new FrameLayout(this);
        card.setBackgroundColor(ally?0xff103343:0xff39212b);
        ImageView art=new ImageView(this);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(art,new FrameLayout.LayoutParams(-1,-1));
        JSONArray skins=artwork.optJSONArray(String.valueOf(champion>=60000?champion-60000:champion));
        if(skins!=null && skins.length()>0){
            JSONObject skin=skins.optJSONObject(0);
            if(self)for(int i=0;i<skins.length();i++){
                JSONObject candidate=skins.optJSONObject(i);
                if(candidate!=null && candidate.optInt("id")==state.optInt("skin"))skin=candidate;
            }
            if(skin!=null)Picker.banner(art,skin.optString("art"),champion);
        }
        View shade=new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            ally?new int[]{0xf5092330,0xd90b2533,0x9906111b}:new int[]{0xf52c1824,0xd92d1924,0x991b0d17}));
        card.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout content=new LinearLayout(this);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(3),dp(3),dp(4),dp(3));
        card.addView(content,new FrameLayout.LayoutParams(-1,-1));
        ImageView portrait=Rift.image(this,"champion",champion%60000);
        if(hovering)portrait.setAlpha(.8f);
        content.addView(portrait,dp(36),dp(36));
        if(ally && player.optInt("spell1Id")>0){
            LinearLayout spells=new LinearLayout(this);spells.setOrientation(LinearLayout.VERTICAL);
            for(String key:new String[]{"spell1Id","spell2Id"})
                spells.addView(Rift.image(this,"summoner",player.optInt(key)),dp(16),dp(16));
            content.addView(spells);
        }
        LinearLayout text=new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(dp(5),0,0,0);
        String name=ally?player.optString("name"):"";
        if(name.isEmpty())name=champion>0?Picker.name(champs,champion):Language.t("Rival")+" "+(index+1);
        TextView title=Rift.text(this,name,13,self?Rift.BLUE:Rift.IVORY);
        title.setIncludeFontPadding(false);
        title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(title);
        String assigned=player.optString("assignedPosition");
        String role=ally && group[mode]==0 && !assigned.isEmpty() && !assigned.equals("NONE")
            ?position(assigned):"";
        if(self)role=Language.t("Tú")+(role.isEmpty()?"":" · "+role);
        if(!role.isEmpty()){
            title.setContentDescription(name+" · "+role);
            TextView subtitle=Rift.text(this,role,11,self?Rift.BLUE:Rift.GOLD);
            subtitle.setIncludeFontPadding(false);
            if(!DraftPickOrder.label(pick).isEmpty())subtitle.setTag("draft-role-with-status");
            subtitle.setSingleLine();subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.addView(subtitle);
        }
        String pickLabel=DraftPickOrder.label(pick);
        if(!pickLabel.isEmpty() && (first || active==null || picking)){
            boolean next=pick.optString("status").equals("next");
            TextView status=Rift.text(this,pickLabel,next?13:11,first?Rift.GOLD:
                next || pick.optString("status").equals("current")?Rift.BLUE:ally?Rift.GOLD:ENEMY_TURN);
            status.setIncludeFontPadding(false);
            if(first || next)status.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            if(next){
                status.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD));
                status.setBackground(Rift.frame(0xff10333b,0xff35838a,dp(1)));
                status.setPadding(dp(3),dp(1),dp(3),dp(1));status.setMaxLines(2);
            }else{status.setSingleLine();status.setEllipsize(android.text.TextUtils.TruncateAt.END);}
            text.addView(status);
        }else if(active!=null){
            String action=Language.t(picking?"Eligiendo…":"Vetos")+" · #"+active.optInt("order");
            TextView status=Rift.text(this,action,10,ally?Rift.GOLD:ENEMY_TURN);
            status.setSingleLine();status.setEllipsize(android.text.TextUtils.TruncateAt.END);text.addView(status);
        }else if(hovering){
            TextView status=Rift.text(this,Language.t("Preselección")+" · "+Picker.name(champs,champion),10,Rift.BLUE);
            status.setSingleLine();status.setEllipsize(android.text.TextUtils.TruncateAt.END);text.addView(status);
        }
        content.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        if(picking && draftDeadline>0){
            TextView clock=Rift.text(this,"",14,ally?Rift.GOLD:ENEMY_TURN);
            pickClocks.add(clock);content.addView(clock);
        }
        if(ally && !self && queues[mode]!=-1){
            TextView swap=Rift.text(this,"↔",20,Rift.BLUE);
            content.addView(swap);
            String playerName=name;
            card.setOnClickListener(v->swapMenu(state,cell,playerName));
            card.setContentDescription(name+" · "+Language.t("Intercambios con ")+name);
        }
        card.setForeground(Rift.frame(0x00000000,first?Rift.GOLD:self?Rift.BLUE:active!=null?(ally?Rift.GOLD:ENEMY_TURN):
            ally?0xff94743c:0xff69404b,dp(first||self||active!=null?2:1)));
        return card;
    }
    private View banStripView(JSONArray bans,JSONArray players,boolean ally){
        LinearLayout strip=new LinearLayout(this);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setPadding(dp(2),dp(2),dp(2),dp(4));
        TextView heading=Rift.text(this,Language.t(ally?"Vetos de tu equipo":"Vetos del rival"),13,Rift.GOLD);
        heading.setGravity(Gravity.CENTER);strip.addView(heading);
        java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();
        for(int i=0;players!=null && i<players.length();i++){
            JSONObject player=players.optJSONObject(i);
            if(player!=null)cells.add(player.optInt("cellId",-1));
        }
        java.util.Collections.sort(cells);
        int[] champions=new int[5];
        for(int i=0;bans!=null && i<bans.length();i++){
            JSONObject ban=bans.optJSONObject(i);
            if(ban==null || ban.optInt("championId")<=0)continue;
            int slot=cells.indexOf(ban.optInt("cellId",-1));
            if(slot<0 || slot>=5 || champions[slot]!=0){
                slot=0;while(slot<5 && champions[slot]!=0)slot++;
            }
            if(slot<5)champions[slot]=ban.optInt("championId");
        }
        LinearLayout row=new LinearLayout(this);
        for(int id:champions){
            View icon;
            if(id>0){
                ImageView portrait=Rift.image(this,"champion",id);
                Picker.portrait(portrait,id);icon=portrait;
                icon.setContentDescription(Picker.name(draftCatalog().optJSONArray("champions"),id));
            }else{
                TextView empty=Rift.text(this,"–",14,0xff82939b);
                empty.setGravity(Gravity.CENTER);empty.setBackground(Rift.frame(Rift.INK,0xff43515b,dp(1)));
                icon=empty;
            }
            LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,dp(32),1);
            cell.setMargins(dp(1),0,dp(1),0);row.addView(icon,cell);
        }
        strip.addView(row);
        return strip;
    }
    private void incomingSwaps(JSONObject state){
        for(String key:new String[]{"positionSwaps","pickOrderSwaps"}){
            JSONArray list=state.optJSONArray(key);
            for(int i=0;list!=null && i<list.length();i++){
                JSONObject swap=list.optJSONObject(i);
                if(swap==null || !"RECEIVED".equalsIgnoreCase(swap.optString("state")))continue;
                int id=swap.optInt("id",-1), cell=swap.optInt("cellId",-1);
                if(id<0)continue;
                String action=key.equals("positionSwaps")?"position":"order";
                String name=Language.t("Invocador");
                JSONArray team=state.optJSONArray("team");
                for(int j=0;team!=null && j<team.length();j++){
                    JSONObject player=team.optJSONObject(j);
                    if(player!=null && player.optInt("cellId",-2)==cell){
                        String role=player.optString("assignedPosition");
                        String display=player.optString("name");
                        if(!display.isEmpty())name=display;
                        if(!role.isEmpty())name=display.isEmpty()?position(role):name+" · "+position(role);
                    }
                }
                section(Language.t(action.equals("position")?"Solicitud de intercambio de rol":"Solicitud de intercambio de pick order")+" · "+name);
                LinearLayout row=new LinearLayout(this);
                row.addView(control(Language.t("Aceptar"),Rift.GOLD,()->request(action,id,"accept")),new LinearLayout.LayoutParams(0,dp(44),1));
                row.addView(control(Language.t("Rechazar"),Rift.IVORY,()->request(action,id,"decline")),new LinearLayout.LayoutParams(0,dp(44),1));
                add(row);
            }
        }
    }
    private void swapMenu(JSONObject state,int cell,String name){
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        java.util.ArrayList<Runnable> actions=new java.util.ArrayList<>();
        for(String key:new String[]{"positionSwaps","pickOrderSwaps"}){
            JSONArray list=state.optJSONArray(key);
            for(int i=0;list!=null && i<list.length();i++){
                JSONObject swap=list.optJSONObject(i);
                if(swap.optInt("cellId",-1)!=cell)continue;
                String action=key.equals("positionSwaps")?"position":"order";
                String label=action.equals("position")?"Cambiar de rol":"Cambiar pick order";
                String status=swap.optString("state").toUpperCase(java.util.Locale.ROOT);
                int id=swap.optInt("id");
                if(status.contains("RECEIV") || status.contains("PENDING_RECEIVED")){
                    labels.add(Language.t(label)+" · "+Language.t("Aceptar"));actions.add(()->request(action,id,"accept"));
                    labels.add(Language.t(label)+" · "+Language.t("Rechazar"));actions.add(()->request(action,id,"decline"));
                }else if(!status.contains("SENT") && !status.contains("ACCEPT") && !status.contains("DECLIN")){
                    labels.add(Language.t(label));actions.add(()->request(action,id,"request"));
                }
            }
        }
        if(labels.isEmpty()){notice("No hay intercambios disponibles con este jugador.");return;}
        Rift.skin(new AlertDialog.Builder(this).setTitle(name)
            .setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run())
            .setNegativeButton(Language.t("Cancelar"),null).show());
    }
    private TextView control(String name,int color,Runnable onClick){
        TextView t=Rift.text(this,name,15,color);
        t.setGravity(Gravity.CENTER);t.setSingleLine();t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        Rift.buttonStyle(t,color==Rift.BLUE);
        t.setOnClickListener(v->onClick.run());return t;
    }
    private TextView draftControl(String name,int color,Runnable onClick){
        TextView t=control(name,color,onClick);
        t.setBackground(ConnectionStyle.background(this,color==Rift.BLUE));
        t.setTextSize(13);
        return t;
    }
    private void draftDock(JSONObject state,JSONArray champs,String turn,int id){
        boolean ban=turn.equals("ban");
        if(ban||turn.equals("pick")||turn.equals("intent")){
            int hover=state.optInt("hover");
            LinearLayout buttons=new LinearLayout(this);
            TextView open=draftControl(hover>0?"⌄  Cambiar":ban?"⌄   Elegir campeón para banear":"⌄   Elegir campeón",Rift.GOLD,()->
                openDraftPicker(turn,id));
            if(hover>0){
                ImageView portrait=Rift.image(this,"champion",hover%60000);
                portrait.setContentDescription(Picker.name(champs,hover));
                buttons.addView(portrait,dp(38),dp(38));
            }
            buttons.addView(open,new LinearLayout.LayoutParams(0,dp(38),1));
            if(hover>0 && !turn.equals("intent")){
                TextView lock=draftControl((ban?"Banear ":"Fijar ")+Picker.name(champs,hover),Rift.BLUE,()->request(turn,hover,id));
                buttons.addView(lock,new LinearLayout.LayoutParams(0,dp(38),1.6f));
            }
            dock.addView(buttons);
        }
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6),dp(3),dp(6),dp(4));
        if(state.optBoolean("classic")){
            TextView note=Rift.text(this,Language.t("Runas y maestrías en el cliente Classic"),12,Rift.GOLD);
            bar.addView(note,new LinearLayout.LayoutParams(0,dp(38),1));
        }else{
            JSONObject page=state.optJSONObject("page");
            String pageName=page==null?"":page.optString("name","").trim();
            TextView pages=draftControl((pageName.isEmpty()?Language.t("Página equipada sin nombre"):pageName)+"  ▾",Rift.IVORY,()->request("pages",false,null));
            bar.addView(pages,new LinearLayout.LayoutParams(0,dp(38),1));
            TextView pencil=draftControl("✎",Rift.GOLD,()->request("pages",true,null));
            pencil.setTextSize(25);pencil.setContentDescription(Language.t("Editar página de runas"));
            bar.addView(pencil,dp(38),dp(38));
        }
        JSONArray choices=draftCatalog().optJSONArray("spells"), active=state.optJSONArray("spells");
        for(int i=0;i<2;i++){
            int slot=i,spell=active==null?0:active.optInt(i);
            ImageView image=Rift.image(this,"summoner",spell);
            if(spell==0)image.setImageResource(android.R.drawable.ic_input_add);
            image.setContentDescription((i==0?"D · ":"F · ")+Picker.name(choices,spell));
            image.setOnClickListener(v->Picker.show(this,"Cambiar hechizo",choices,false,
                item->request("spell",slot,item.optInt("id"))));
            bar.addView(image,dp(38),dp(38));
        }
        dock.addView(bar);
    }

    private void showChampionPicker(String turn,int id){
        if(catalog==null || latest==null || latest.optInt("actionId")!=id || !turn.equals(latest.optString("turn"))){
            notice("Tu turno ha terminado");return;
        }
        boolean ban=turn.equals("ban");
        Picker.showChampions(this,ban?"Banear":"Elegir campeón",catalog.optJSONArray("champions"),
            catalog.optJSONObject("favorites"),ban,c->{
                if(latest!=null && latest.optInt("actionId")==id && turn.equals(latest.optString("turn")))
                    request("hover",c.optInt("id"),id);
                else notice("Tu turno ha terminado");
            });
    }
    private void editPage(JSONObject p,JSONArray pages,boolean canCreate){
        if(catalog!=null)new Runes(this,catalog,p,pages,canCreate?this::newRunePage:null,
            (selected,build)->request("savePage",selected.optInt("id"),build));
    }
    private void pages(JSONArray list,boolean edit,boolean canCreate){
        if(latest==null){notice("Sin páginas disponibles.");return;}
        if(list==null)list=new JSONArray();
        if(!edit){
            Picker.show(this,"Páginas de runas",list,false,false,p->request("runes",p.optInt("id"),null),
                canCreate?this::newRunePage:null);
            return;
        }
        JSONObject active=latest.optJSONObject("page");
        JSONArray writable=new JSONArray();
        for(int i=0;i<list.length();i++){
            JSONObject p=list.optJSONObject(i);
            if(!p.optBoolean("editable"))continue;
            if(active!=null && active.optInt("id")==p.optInt("id")){editPage(p,list,canCreate);return;}
            writable.put(p);
        }
        if(writable.length()==0){
            if(canCreate)newRunePage();else notice("No hay páginas editables");
        }else Picker.show(this,"Editar página",writable,false,false,p->editPage(p,writable,canCreate),
            canCreate?this::newRunePage:null);
    }
    private void newRunePage(){
        if(catalog==null){notice("Sin páginas disponibles.");return;}
        EditText name=new EditText(this);
        name.setSingleLine();
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        name.setHint(Language.t("Nombre de la página"));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Language.t("Crear página de runas"))
            .setView(name).setNegativeButton(Language.t("Cerrar"),null)
            .setPositiveButton(Language.t("Confirmar"),null).create();
        dialog.show();Rift.skin(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()){name.setError(Language.t("Nombre de la página"));return;}
            JSONObject seed=new JSONObject();
            try{
                JSONObject current=latest.optJSONObject("page");
                if(current!=null)seed=new JSONObject(current.toString());
                seed.put("name",title);
            }catch(JSONException ignored){}
            dialog.dismiss();
            new Runes(this,catalog,seed,build->request("createPage",title,build));
        });
    }
    private void swaps(JSONObject state,String key,String action,String title) {
        JSONArray list=state.optJSONArray(key);
        if(list==null || list.length()==0)return;
        section(title);
        for(int i=0;i<list.length();i++){
            JSONObject swap=list.optJSONObject(i);
            int id=swap.optInt("id");
            String[] options={Language.t("Solicitar"),Language.t("Aceptar"),Language.t("Rechazar")};
            button(Language.t("Invocador")+" · "+swap.optString("state"),()->
                new AlertDialog.Builder(this).setTitle(title).setItems(options,(d,index)->
                    request(action,id,new String[]{"request","accept","decline"}[index])).show());
        }
    }
}
