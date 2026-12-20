package dev.draftlink;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

public final class RemoteQueueApp extends Application implements Application.ActivityLifecycleCallbacks {
    private static volatile boolean visible;
    private int started;
    static boolean visible(){return visible;}

    @Override public void onCreate(){super.onCreate();Language.init(this);DevUpdateJob.schedule(this);ConnectionMonitor.init(this);ValorantAlerts.initialize(this);WidgetDemo.initialize(this);ConnectionWidget.updateAll(this);registerActivityLifecycleCallbacks(this);}
    @Override public void onActivityStarted(Activity activity){
        started++;
        if(visible)return;
        visible=true;
        ConnectionMonitor.restoreSaved();
        ConnectionMonitor.checkNow();
        QueueAlerts.hideBackgroundNotices(this);
    }
    @Override public void onActivityStopped(Activity activity){
        started=Math.max(0,started-1);
        if(started!=0)return;
        visible=false;
        if(QueueAlerts.connection!=null && (QueueAlerts.backgroundEnabled(this) || QueueAlerts.autoAccept(this) || ValorantAlerts.watching()))
            ConnectionMonitor.start(QueueAlerts.connection);
        if(QueueAlerts.connection!=null && QueueAlerts.backgroundEnabled(this))QueueAlerts.startBackground(this);
        if(ValorantAlerts.watching())ValorantAlerts.start(this);
    }
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityResumed(Activity a){}
    @Override public void onActivityPaused(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){}
}
