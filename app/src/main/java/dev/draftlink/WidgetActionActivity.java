package dev.draftlink;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Opens the selected game only when the widget requests the game screen. */
public final class WidgetActionActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        String game=getIntent().getStringExtra("game");
        if(ConnectionWidget.LOL.equals(game) || ConnectionWidget.VAL.equals(game)){
            if(WidgetDemo.active(game)){
                Intent launch=getPackageManager().getLaunchIntentForPackage(getPackageName());
                if(launch!=null)startActivity(launch);
            }else{
                startActivity(new Intent(this,MainActivity.class).setAction(ConnectionWidget.OPEN_GAME).putExtra("game",game)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
            }
        }
        finish();
    }
}