package dev.draftlink;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.*;
import static dev.draftlink.ConnectionPolicy.State;

final class ConnectionMonitor {
    private static Context app;
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private static ScheduledFuture<?> pending;
    private static Bridge owner;
    private static Network network;
    private static long generation,verifiedAt;
    private static int failures;
    private static volatile State state=State.UNPAIRED;
    private static Runnable networkListener;

    static synchronized void init(Context context){
        if(app!=null)return;
        app=context.getApplicationContext();
        verifiedAt=app.getSharedPreferences("connection-status",0).getLong("verifiedAt",0);
        state=new PairStore(app).load()==null?State.UNPAIRED:State.IDLE;
        ConnectivityManager manager=app.getSystemService(ConnectivityManager.class);
        network=manager.getActiveNetwork();
        manager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback(){
            @Override public void onAvailable(Network n){networkChanged(n,true);}
            @Override public void onLost(Network n){networkChanged(n,false);}
        });
    }
    private static synchronized void networkChanged(Network n,boolean available){
        if(available)network=n;
        else if(n.equals(network))network=null;
        else return;
        if(owner!=null){
            failures=0;
            publish(network==null?State.NO_NETWORK:State.CHECKING);
            schedule(0);
        }
        Runnable listener=networkListener;
        if(listener!=null)main.post(listener);
    }
    static synchronized void listen(Runnable listener){networkListener=listener;}
    static synchronized void unlisten(Runnable listener){if(networkListener==listener)networkListener=null;}
    static synchronized void restoreSaved(){
        if(app==null || owner!=null || MainActivity.connectionPreferences(app).getBoolean("appDisconnected",false))return;
        String code=new PairStore(app).load();
        if(code==null)return;
        try{start(new Bridge(code));}catch(Exception ignored){}
    }
    static synchronized void start(Bridge client){
        if(client==null || owner==client)return;
        if(client.isRevoked()){publish(State.REVOKED);return;}
        owner=client;failures=0;
        publish(network==null?State.NO_NETWORK:State.CHECKING);
        schedule(0);
        if(networkListener!=null)main.post(networkListener);
    }
    static synchronized void stop(){
        if(owner==null)return;
        owner=null;generation++;
        if(pending!=null)pending.cancel(false);
        publish(app!=null && new PairStore(app).load()!=null?State.IDLE:State.UNPAIRED);
    }
    static synchronized void pause(){
        // Continue checking while Android allows the process to run.
    }
    static synchronized void demo(boolean active){
        if(owner==null)publish(active?State.DEMO:app!=null && new PairStore(app).load()!=null?State.IDLE:State.UNPAIRED);
    }
    static synchronized void checkNow(){
        if(owner!=null){failures=0;publish(State.CHECKING);schedule(0);}
    }
    static synchronized void transportFailure(Bridge client){
        // A single failed request is enough to start recovery. Avoid restarting an
        // in-flight recovery when other screens also report the same outage.
        if(owner==client && state==State.CONNECTED){
            failures=0;publish(State.CHECKING);schedule(0);
        }
    }
    static State state(){return state;}
    static synchronized long verifiedAt(){return verifiedAt;}
    private static void publish(State next){
        boolean changed=state!=next;
        state=next;
        long now=System.currentTimeMillis();
        boolean refresh=next==State.CONNECTED && (changed || now-verifiedAt>=60000);
        if(refresh)verifiedAt=now;
        if(app!=null && (changed || refresh)){
            app.getSharedPreferences("connection-status",0).edit().putString("state",next.name())
                .putLong("verifiedAt",verifiedAt).apply();
            ConnectionWidget.updateAll(app);
        }
    }
    private static void schedule(long delay){
        long version=++generation;
        if(pending!=null)pending.cancel(false);
        pending=worker.schedule(()->probe(version),delay,TimeUnit.MILLISECONDS);
    }
    private static void probe(long version){
        Bridge client;
        synchronized(ConnectionMonitor.class){
            if(version!=generation || owner==null)return;
            client=owner;
            if(network==null){publish(State.NO_NETWORK);schedule(ConnectionPolicy.retryDelay(++failures));return;}
        }
        boolean ok=false,revoked=false;
        try{
            org.json.JSONObject ping=client.send("ping",null,null);
            ok=ping.optBoolean("ok");
            if(ok && ping.optBoolean("explicitAttach") && !ping.optBoolean("attached")){
                synchronized(ConnectionMonitor.class){if(version!=generation || owner!=client)return;}
                ok=client.send("attach",null,null).optBoolean("ok");
            }
            revoked=client.isRevoked();
        }catch(Exception ignored){}
        if(ok && app!=null && (ConnectionWidget.phase(app,ConnectionWidget.LOL).isEmpty() ||
            ConnectionWidget.phase(app,ConnectionWidget.LOL).equals("None"))){
            try{ConnectionWidget.publishInvitations(app,client.send("state",null,null).optJSONArray("invites"));}
            catch(Exception ignored){}
        }
        if(!ok && !revoked){
            synchronized(ConnectionMonitor.class){
                if(version!=generation)return;
                publish(State.CHECKING);
            }
            try{
                Bridge found=Bridge.reconnect(client.savedCode());
                synchronized(ConnectionMonitor.class){
                    if(version!=generation)return;
                    client.adoptAddress(found);
                    if(app!=null)new PairStore(app).save(client.savedCode());
                }
                ok=true;
            }catch(Bridge.RevokedException e){revoked=true;}catch(Exception ignored){}
        }
        synchronized(ConnectionMonitor.class){
            if(version!=generation || owner!=client)return;
            if(revoked){
                client.markRevoked();
                if(app!=null){new PairStore(app).markRevoked();ConnectionService.stop(app);}
                if(QueueAlerts.connection==client)QueueAlerts.connection=null;
                publish(State.REVOKED);owner=null;return;
            }
            if(ok){
                failures=0;
                if(QueueAlerts.connection==null && app!=null &&
                    !MainActivity.connectionPreferences(app).getBoolean("appDisconnected",false)){
                    QueueAlerts.connection=client;
                    if(networkListener!=null)main.post(networkListener);
                }
                publish(State.CONNECTED);schedule(ConnectionPolicy.retryDelay(0));
            }
            else {publish(State.UNREACHABLE);schedule(ConnectionPolicy.retryDelay(++failures));}
        }
    }
    private ConnectionMonitor(){}
}
