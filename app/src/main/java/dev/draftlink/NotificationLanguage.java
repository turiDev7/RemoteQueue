package dev.draftlink;

import android.app.*;
import android.content.Context;
import android.os.Build;
import android.service.notification.StatusBarNotification;

/** Updates only notifications that are still present, retaining their actions and intents. */
final class NotificationLanguage {
    static void refresh(Context c){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(!manager.areNotificationsEnabled())return;
        for(StatusBarNotification active:manager.getActiveNotifications()){
            int id=active.getId();
            if(id!=41 && id!=43 && id!=46 && id!=49 && id!=52 && id!=54 && id!=141 && id!=143)continue;
            Notification n=active.getNotification();
            Notification.Builder builder=Notification.Builder.recoverBuilder(c,n).setOnlyAlertOnce(true);
            CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence body=n.extras.getCharSequence(Notification.EXTRA_TEXT);
            if(title!=null)builder.setContentTitle(Language.notificationText(title));
            if(body!=null)builder.setContentText(Language.notificationText(body));
            if(n.actions!=null){
                Notification.Action[] actions=new Notification.Action[n.actions.length];
                for(int i=0;i<actions.length;i++){
                    Notification.Action a=n.actions[i];
                    Notification.Action.Builder copy=new Notification.Action.Builder(a.getIcon(),Language.notificationText(a.title),a.actionIntent);
                    copy.addExtras(a.getExtras());
                    if(Build.VERSION.SDK_INT>=28)copy.setSemanticAction(a.getSemanticAction());
                    actions[i]=copy.build();
                }
                builder.setActions(actions);
            }
            manager.notify(active.getTag(),id,builder.build());
        }
    }
    private NotificationLanguage(){}
}
