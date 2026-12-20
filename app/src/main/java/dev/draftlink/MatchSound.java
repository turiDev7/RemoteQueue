package dev.draftlink;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;

final class MatchSound {
    static boolean enabled(Context context){
        return context.getSharedPreferences("alerts",0).getBoolean("sound",true);
    }
    static void setEnabled(Context context,boolean enabled){
        context.getSharedPreferences("alerts",0).edit().putBoolean("sound",enabled).apply();
    }
    static void play(Context context){
        playResource(context,R.raw.match_found);
    }
    static void turn(Context context,boolean ban){
        playResource(context,ban?R.raw.turn_ban:R.raw.turn_pick);
    }
    private static void playResource(Context context,int resource){
        if(!enabled(context))return;
        try{
            MediaPlayer player=MediaPlayer.create(context.getApplicationContext(),resource,
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),0);
            if(player==null)return;
            player.setOnCompletionListener(MediaPlayer::release);
            player.setOnErrorListener((p,w,e)->{p.release();return true;});
            player.start();
        }catch(RuntimeException ignored){}
    }
}
