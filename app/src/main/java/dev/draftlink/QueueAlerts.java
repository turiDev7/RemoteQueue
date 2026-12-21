package dev.draftlink;

import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONObject;

public final class QueueAlerts extends Service {
    static volatile Bridge connection;
    static volatile boolean inApp;
    private static final String CHAMP="riftbeacon-champ";
    private static final int BACKGROUND_ID=47;
    private static QueueAlerts active;
    private static volatile boolean backgroundBound;
    private static final ServiceConnection backgroundConnection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder binder){resumeMonitoring();}
        @Override public void onServiceDisconnected(ComponentName name){}
    };
    private static final java.util.concurrent.ExecutorService offerWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private Bridge lastClient;
    private boolean found;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private NotificationManager notifications;
    private boolean running;
    private int offer;
    private boolean offerActions;
    private boolean offerAccepted;
    private boolean matchAccepted;
    private boolean champShown;
    private boolean responding;
    private boolean handled;
    private boolean polling;
    private final Runnable tick=this::poll;

    @Override public IBinder onBind(Intent intent){return new Binder();}

    static boolean autoAccept(Context context){
        return context.getSharedPreferences("league",0).getBoolean("autoAccept",false);
    }

    static void setAutoAccept(Context context,boolean enabled){
        context.getSharedPreferences("league",0).edit().putBoolean("autoAccept",enabled).apply();
    }

    static boolean backgroundEnabled(Context context){
        return context.getSharedPreferences("league",0).getBoolean("backgroundAlerts",false);
    }
    static boolean backgroundChoiceMade(Context context){
        return context.getSharedPreferences("league",0).contains("backgroundAlerts");
    }

    static void notificationSettings(Context context,String channel){
        Intent settings=new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,context.getPackageName())
            .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,channel);
        context.startActivity(settings);
    }

    static void setBackgroundEnabled(Context context,boolean enabled){
        context.getSharedPreferences("league",0).edit().putBoolean("backgroundAlerts",enabled).apply();
    }

    static boolean startBackground(Context context){
        if(!backgroundEnabled(context) || !context.getSystemService(NotificationManager.class).areNotificationsEnabled())return false;
        try{
            if(backgroundBound)return true;
            backgroundBound=context.getApplicationContext().bindService(
                new Intent(context,QueueAlerts.class),backgroundConnection,Context.BIND_AUTO_CREATE);
            return backgroundBound;
        }catch(RuntimeException e){android.util.Log.w("DraftLink","No se pudieron iniciar los avisos",e);return false;}
    }

    static void stopBackground(Context context){
        if(backgroundBound){
            context.getApplicationContext().unbindService(backgroundConnection);
            backgroundBound=false;
        }
        context.getSystemService(NotificationManager.class).cancel(BACKGROUND_ID);
    }

    static synchronized Bridge restoreConnection(Context context){
        if(connection!=null)return connection;
        if(MainActivity.connectionPreferences(context).getBoolean("appDisconnected",false))return null;
        String code=new PairStore(context).load();
        if(code==null)return null;
        try{
            Bridge restored=Bridge.reconnect(code);
            if(connection==null){connection=restored;ConnectionMonitor.start(restored);}
        }catch(Exception e){android.util.Log.w("DraftLink","No se pudo recuperar la conexión de avisos",e);}
        return connection;
    }

    private static boolean monitoring(){return inApp || backgroundBound;}

    static void hideBackgroundNotices(Context context){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        for(int id:new int[]{41,43,45,46,141,143,49,51,52})manager.cancel(id);
        if(active!=null){active.offer=0;active.champShown=false;}
    }

    static void demoNotice(Context context,LeagueAlertPhase.Kind kind){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        manager.cancel(141);manager.cancel(143);
        if(kind!=LeagueAlertPhase.Kind.MATCH || !manager.areNotificationsEnabled())return;
        ensureChannels(context);
        boolean match=kind==LeagueAlertPhase.Kind.MATCH;
        PendingIntent open=PendingIntent.getActivity(context,140,new Intent(context,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
        manager.notify(match?141:143,new Notification.Builder(context,match?"riftbeacon-match":CHAMP)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t(match?"¡Partida encontrada!":"Selección de campeón"))
            .setContentText(Language.t("Demo · Acción simulada"))
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build());
    }

    static void demoAccepted(Context context){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        if(RemoteQueueApp.visible() || !manager.areNotificationsEnabled())return;
        ensureChannels(context);
        manager.notify(141,new Notification.Builder(context,"riftbeacon-match")
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t("Partida aceptada"))
            .setContentText(Language.t("Esperando a los jugadores…"))
            .setOnlyAlertOnce(true).setTimeoutAfter(3000).build());
    }

    static void resumeMonitoring(){
        QueueAlerts service=active;
        if(service!=null && service.running){
            service.timer.removeCallbacks(service.tick);
            service.timer.post(service.tick);
        }
    }

    private static final Handler autoTimer=new Handler(Looper.getMainLooper());
    private static final java.util.concurrent.ExecutorService autoWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private static volatile Bridge modeClient;
    private static volatile boolean modeEnabled;
    private static final java.util.concurrent.atomic.AtomicInteger modeGeneration=new java.util.concurrent.atomic.AtomicInteger();
    private static boolean autoRunning;
    private static int autoAttempts;
    static volatile boolean autoFailed;

    static void syncAutoAccept(boolean enabled){
        int generation=modeGeneration.incrementAndGet();
        Bridge client=connection;
        if(client==null)return;
        syncMode(client,enabled,generation);
    }

    private static void syncMode(Bridge client,boolean enabled,int generation){
        autoWorker.execute(()->{
            if(connection!=client || modeGeneration.get()!=generation || (modeClient==client && modeEnabled==enabled))return;
            try{
                if(client.send("autoAcceptMode",enabled,null).optBoolean("ok")){
                    modeClient=client;modeEnabled=enabled;
                    return;
                }
            }catch(Exception ignored){}
            autoTimer.postDelayed(()->{
                if(connection==client && modeGeneration.get()==generation)syncMode(client,enabled,generation);
            },500);
        });
    }

    static void kickAutoAccept(Context context){
        Context app=context.getApplicationContext();
        autoTimer.post(()->{
            Bridge client=connection;
            if(client==null || !autoAccept(app) || autoRunning)return;
            autoRunning=true;
            autoAttempt(app,client);
        });
    }

    private static void autoAttempt(Context app,Bridge client){
        if(connection!=client || !autoAccept(app)){
            autoRunning=false;autoAttempts=0;autoFailed=false;return;
        }
        autoWorker.execute(()->{
            JSONObject reply=null;
            try{reply=client.send("autoAccept",null,null);}catch(Exception ignored){}
            JSONObject result=reply;
            autoTimer.post(()->{
                if(connection!=client || !autoAccept(app)){
                    autoRunning=false;autoAttempts=0;autoFailed=false;return;
                }
                if(result!=null && !result.has("error")){
                    if(result.optBoolean("accepted")){
                        autoRunning=false;autoAttempts=0;autoFailed=false;notifyAccepted(app);return;
                    }
                    if(!"ReadyCheck".equals(result.optString("phase")) ||
                        (!result.optBoolean("pending") && !result.optBoolean("sent"))){
                        autoRunning=false;autoAttempts=0;autoFailed=false;return;
                    }
                }
                autoAttempts++;
                if(autoAttempts>=6)autoFailed=true;
                autoTimer.postDelayed(()->autoAttempt(app,client),autoFailed?2000:400);
            });
        });
    }

    @Override public void onCreate(){
        super.onCreate();
        active=this;
        notifications=getSystemService(NotificationManager.class);
        Language.init(this);
        notifications.cancel(40);
        notifications.cancel(41);
        notifications.cancel(43);
        notifications.cancel(45);
        notifications.cancel(BACKGROUND_ID);
        ensureChannels(this);
        if(!running){running=true;timer.post(tick);}
    }

    private static void ensureChannels(Context context){
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        NotificationChannel matchChannel=new NotificationChannel("riftbeacon-match",Language.t("Partida encontrada"),NotificationManager.IMPORTANCE_HIGH);
        matchChannel.setSound(null,null);
        manager.createNotificationChannel(matchChannel);
        manager.createNotificationChannel(new NotificationChannel(CHAMP,Language.t("Selección de campeón"),NotificationManager.IMPORTANCE_HIGH));
    }

    static void languageChanged(Context context){
        ensureChannels(context);
        QueueAlerts service=active;
        if(service!=null && service.offer!=0)service.postOffer();
    }

    public static final class OfferReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context,Intent intent){
            QueueAlerts service=active;
            if(service==null){
                context.getSystemService(NotificationManager.class).cancel(41);
                return;
            }
            service.respond(intent,goAsync());
        }
    }

    private void respond(Intent intent,BroadcastReceiver.PendingResult pending){
        String action=intent==null?null:intent.getAction();
        if(("accept".equals(action)||"decline".equals(action)) && offer!=0 && offerActions && intent.getIntExtra("offer",0)==offer){
            responding=true;
            offerActions=false;
            postOffer();
            Bridge client=connection;
            offerWorker.execute(()->{
                boolean success=false;
                try{
                    if(client!=null && connection==client)
                        success=client.send(action,null,"notification").optBoolean("ok");
                }catch(Exception ignored){}finally{
                    boolean result=success;
                    new Handler(Looper.getMainLooper()).post(()->{
                        responding=false;
                        handled=result;
                        if(!running)return;
                        if(result && action.equals("accept"))notifyAccepted(this);
                        else if(!result){clearOffer();notice(46,"No se pudo responder a la partida","");}
                    });
                    pending.finish();
                }
            });
        }else pending.finish();
    }

    private void poll(){
        Bridge client=connection;
        if(!running || polling || !monitoring())return;
        if(client==null){
            lastClient=null;found=false;matchAccepted=false;clearOffer();notifications.cancel(43);champShown=false;
            if(backgroundBound){
                polling=true;
                worker.execute(()->{restoreConnection(this);timer.post(()->{polling=false;if(running)timer.postDelayed(tick,3000);});});
            }else timer.postDelayed(tick,1200);
            return;
        }
        if(lastClient!=client){lastClient=client;found=false;matchAccepted=false;clearOffer();notifications.cancel(43);champShown=false;}
        polling=true;
        worker.execute(()->{
            JSONObject state=null;
            boolean didAccept=false;
            try{
                state=client.send("readyStatus",null,null);
                if("ChampSelect".equals(state.optString("phase")))state=client.send("widgetDraft",null,null);
                didAccept=state.optBoolean("accepted");
            }catch(Exception ignored){}
            JSONObject result=state;
            boolean sent=didAccept;
            timer.post(()->{
                polling=false;
                if(!running || !monitoring())return;
                if(connection!=client){timer.post(tick);return;}
                if(client.isRevoked()){
                    revokeConnection(this,client);
                    return;
                }
                if(result!=null && result.has("phase")){
                    String phase=result.optString("phase");
                    if(!WidgetDemo.active(ConnectionWidget.LOL)){
                        DraftTurnAlerts.update(this,result,false);
                        GamePhaseAlerts.update(this,false,false,phase);
                    }
                    ConnectionWidget.publish(this,ConnectionWidget.LOL,phase,0);
                    if(result.optBoolean("pending") && autoAccept(this))kickAutoAccept(this);
                    if(!phase.equals("ReadyCheck")){found=false;matchAccepted=false;}
                    if(result.optBoolean("pending") && !found){found=true;}
                    if(sent || result.optBoolean("accepted"))notifyAccepted(this);
                    LeagueAlertPhase.Kind kind=LeagueAlertPhase.forPhase(phase,result.optBoolean("pending") || result.optBoolean("accepted") || found);
                    if(kind!=LeagueAlertPhase.Kind.CHAMP_SELECT){notifications.cancel(43);champShown=false;}
                    if(!result.optBoolean("pending") && !result.optBoolean("accepted") && !sent)handled=false;
                    if(kind==LeagueAlertPhase.Kind.MATCH && !RemoteQueueApp.visible()){
                        boolean actions=result.optBoolean("pending") && !autoAccept(this) && !responding && !handled;
                        if(offer==0)showOffer(actions);
                        else if(offerActions!=actions){offerActions=actions;postOffer();}
                    }else clearOffer();
                }
                timer.postDelayed(tick,1200);
            });
        });
    }

    static void revokeConnection(Context context,Bridge client){
        if(connection!=client)return;
        connection=null;
        new PairStore(context).markRevoked();
        stopBackground(context);
        ValorantAlerts.stop(context);
        hideBackgroundNotices(context);
    }

    static void notifyAccepted(Context context){
        QueueAlerts service=active;
        if(service==null){
            NotificationManager manager=context.getSystemService(NotificationManager.class);
            manager.cancel(41);
            manager.cancel(45);
            return;
        }
        service.handled=true;
        service.matchAccepted=true;
        if(service.offer!=0 && (!service.offerAccepted || service.offerActions)){
            service.offerActions=false;service.postOffer();
        }
        service.notifications.cancel(45);
    }

    private void notice(int id,String title,String message){
        if(RemoteQueueApp.visible() || !notifications.areNotificationsEnabled())return;
        notifications.notify(id,new Notification.Builder(this,"riftbeacon-match")
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t(title)).setContentText(Language.t(message))
            .setAutoCancel(true).setOnlyAlertOnce(true).build());
    }

    private void showOffer(boolean actions){
        if(!notifications.areNotificationsEnabled())return;
        offer=(int)(SystemClock.elapsedRealtime() & 0x7fffffff)+1;
        offerActions=actions;
        postOffer();
    }

    private void postOffer(){
        if(!notifications.areNotificationsEnabled())return;
        offerAccepted=matchAccepted;
        Notification.Builder alert=new Notification.Builder(this,"riftbeacon-match")
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t(matchAccepted?"Partida aceptada":"¡Partida encontrada!"))
            .setContentText(Language.t(matchAccepted?"Esperando a los jugadores…":
                offerActions?"Acepta o rechaza desde aquí":"Esperando al resto de jugadores…"))
            .setContentIntent(PendingIntent.getActivity(this,42,new Intent(this,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE))
            .setCategory(Notification.CATEGORY_EVENT).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true).setOngoing(true);
        if(offerActions)for(String action:new String[]{"accept","decline"}){
            Intent command=new Intent(this,OfferReceiver.class).setAction(action).putExtra("offer",offer);
            PendingIntent tap=PendingIntent.getBroadcast(this,offer,command,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            alert.addAction(new Notification.Action.Builder(null,Language.t(action.equals("accept")?"Aceptar":"Rechazar"),tap).build());
        }
        notifications.notify(41,alert.build());
    }

    private void clearOffer(){offer=0;offerAccepted=false;notifications.cancel(41);}

    @Override public void onDestroy(){
        running=false;
        if(active==this)active=null;
        timer.removeCallbacksAndMessages(null);
        if(notifications!=null)clearOffer();
        if(notifications!=null)notifications.cancel(43);
        if(notifications!=null)DraftTurnAlerts.clear(this,false);
        if(notifications!=null)GamePhaseAlerts.clear(this,false,false);
        worker.shutdownNow();
        super.onDestroy();
    }
}
