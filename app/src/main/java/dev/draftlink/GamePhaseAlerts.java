package dev.draftlink;

import android.app.*;
import android.content.Context;
import android.content.Intent;

/** Announces entry into selection and the confirmed start of a game. */
final class GamePhaseAlerts {
    private static final String CHANNEL="remotequeue-game-phases";
    private static final int LEAGUE_ID=51,VAL_ID=52;
    private static final String[] last={"","","",""};

    static String phase(boolean valorant,String value){
        if((valorant?"select":"ChampSelect").equals(value))return "select";
        if((valorant?"game":"InProgress").equals(value))return "game";
        return "";
    }

    static synchronized void update(Context c,boolean valorant,boolean demo,String raw){
        int slot=(valorant?2:0)+(demo?1:0),id=valorant?VAL_ID:LEAGUE_ID;
        String next=phase(valorant,raw);
        if(next.equals(last[slot]))return;
        last[slot]=next;
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        manager.cancel(id);
        if(next.isEmpty() || RemoteQueueApp.visible() || !manager.areNotificationsEnabled())return;
        String channelId=valorant && next.equals("select")?"remotequeue-val-match-media":CHANNEL;
        NotificationChannel channel=new NotificationChannel(channelId,Language.t(channelId.equals(CHANNEL)?"Estado de partida":"Partida encontrada"),NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null,null);manager.createNotificationChannel(channel);
        String title=next.equals("game")?"¡La partida ha empezado!":valorant?"Elección de agente":"Selección de campeón";
        String message=next.equals("game")?"Has entrado en partida.":valorant?"Has entrado en la elección de agente.":"Has entrado en la selección de campeón.";
        Intent launch=new Intent(c,valorant?ValorantActivity.class:MainActivity.class).putExtra("demo",demo)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(c,id,launch,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        manager.notify(id,new Notification.Builder(c,channelId).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(Language.t(title)).setContentText(Language.t(message)).setContentIntent(open)
            .setCategory(Notification.CATEGORY_EVENT).setAutoCancel(true).setTimeoutAfter(30000).build());
    }

    static synchronized void clear(Context c,boolean valorant,boolean demo){
        last[(valorant?2:0)+(demo?1:0)]="";
        c.getSystemService(NotificationManager.class).cancel(valorant?VAL_ID:LEAGUE_ID);
    }
    private GamePhaseAlerts(){}
}
