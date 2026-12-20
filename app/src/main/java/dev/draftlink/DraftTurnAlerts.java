package dev.draftlink;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;

/** Tracks the local player's actionable turns and removes their notices when finished. */
final class DraftTurnAlerts {
    private static final String CHANNEL="remotequeue-draft-turns";
    private static final int NOTICE=50;
    private static String liveKey="",demoKey="";
    private static final class AudioTimer {
        static final Handler main=new Handler(Looper.getMainLooper());
    }

    static String key(JSONObject state,boolean demo){
        if(state==null)return "";
        String phase=state.optString("phase");
        if(phase.equals("ReadyCheck") && state.optBoolean(demo?"readyPending":"pending"))return "accept";
        if(!phase.equals("ChampSelect"))return "";
        String turn=state.optString("turn");
        int id=state.optInt("actionId",-1);
        return id>=0 && (turn.equals("ban") || turn.equals("pick"))?turn+":"+id:"";
    }

    static void update(Context c,JSONObject state,boolean demo){
        if(state==null || state.has("error"))return;
        String next=key(state,demo),previous=demo?demoKey:liveKey;
        if(next.equals(previous))return;
        if(demo)demoKey=next;else liveKey=next;
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        manager.cancel(NOTICE);
        if(next.isEmpty())return;
        if(next.equals("accept")){MatchSound.play(c);return;}
        String turn=next.startsWith("ban:")?"ban":"pick";
        playTurn(c,turn.equals("ban"));
        if(!manager.areNotificationsEnabled())return;
        NotificationChannel channel=new NotificationChannel(CHANNEL,Language.t("Tu turno de selección"),NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null,null);manager.createNotificationChannel(channel);
        PendingIntent open=PendingIntent.getActivity(c,50,new Intent(c,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        manager.notify(NOTICE,new Notification.Builder(c,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t(turn.equals("ban")?"Te toca banear":"Te toca elegir campeón"))
            .setContentText(Language.t("Abre la selección de campeón para continuar."))
            .setContentIntent(open).setCategory(Notification.CATEGORY_EVENT)
            .setOnlyAlertOnce(true).setOngoing(true).setTimeoutAfter(120000).build());
    }
    static void clear(Context c,boolean demo){
        if(demo)demoKey="";else liveKey="";
        c.getSystemService(NotificationManager.class).cancel(NOTICE);
    }
    private static void playTurn(Context c,boolean ban){
        if(!MatchSound.enabled(c))return;
        AudioManager audio=c.getSystemService(AudioManager.class);
        if(audio==null || audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL)return;
        try{
            ToneGenerator tone=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,70);
            tone.startTone(ban?ToneGenerator.TONE_PROP_NACK:ToneGenerator.TONE_PROP_ACK,350);
            AudioTimer.main.postDelayed(tone::release,450);
        }catch(RuntimeException ignored){}
    }
    private DraftTurnAlerts(){}
}
