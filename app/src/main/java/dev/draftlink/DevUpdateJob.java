package dev.draftlink;

import android.app.job.*;
import android.content.ComponentName;
import android.content.Context;

/** Downloads a published Dev APK over the update-only connection. */
public final class DevUpdateJob extends JobService {
    private volatile boolean stopped;
    static void schedule(Context c){
        if(!BuildConfig.REMOTEQUEUE_DEV || new PairStore(c).revoked() || new PairStore(c).load()==null)return;
        JobScheduler jobs=c.getSystemService(JobScheduler.class);
        ComponentName service=new ComponentName(c,DevUpdateJob.class);
        try{
            if(jobs.getPendingJob(706)==null)jobs.schedule(new JobInfo.Builder(706,service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).build());
            if(jobs.getPendingJob(707)==null)jobs.schedule(new JobInfo.Builder(707,service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setOverrideDeadline(1000).build());
        }catch(RuntimeException ignored){}
    }
    @Override public boolean onStartJob(JobParameters params){
        stopped=false;
        Updates.worker.execute(()->{
            try{
                PairStore store=new PairStore(this);
                String code=store.revoked()?null:store.load();
                if(code!=null){
                    Bridge bridge=Bridge.findUpdate(code);
                    Updates.Release release=Updates.local(this,bridge);
                    Updates.Release staged=Updates.staged(this);
                    if(release!=null && !Updates.dismissed(this,release.tag) &&
                        (staged==null || !staged.tag.equals(release.tag))){
                        Updates.stage(this,release);
                        if(!stopped)Updates.notifyUpdate(this,release);
                    }
                }
            }catch(Exception ignored){}
            if(!stopped)jobFinished(params,false);
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){stopped=true;return false;}
}
