package dev.draftlink;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.concurrent.*;

/** Shared lobby chat for the connected and offline clients. */
final class PartyChatDialog {
    interface Client { JSONObject send(String action,Object value,Object other)throws Exception; }
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Client client;
    private final String read,write;
    private final Activity activity;
    private final AlertDialog dialog;
    private final TextView history;
    private final EditText input;
    private final ScrollView scroll;
    private String previous="";
    private boolean closed,loading;
    private final Runnable poll=()->refresh();

    PartyChatDialog(Activity activity,Client client,boolean valorant,Runnable onDismiss){
        this(activity,client,"Chat de la sala",valorant?"valPartyChat":"lobbyChat",
            valorant?"valPartyChatSend":"lobbyChatSend",onDismiss);
    }
    PartyChatDialog(Activity activity,Client client,String title,String read,String write,Runnable onDismiss){
        this.activity=activity;this.client=client;
        this.read=read;this.write=write;
        LinearLayout box=new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(16);box.setPadding(pad,dp(8),pad,0);
        scroll=new ScrollView(activity);
        history=Rift.text(activity,Language.t("Cargando…"),14,Rift.IVORY);
        scroll.addView(history);box.addView(scroll,-1,dp(220));
        input=new EditText(activity);
        input.setHint(Language.t("Escribe un mensaje"));
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(400)});
        box.addView(input);
        dialog=new AlertDialog.Builder(activity).setTitle(Language.t(title)).setView(box)
            .setNegativeButton(Language.t("Cerrar"),null).setPositiveButton(Language.t("Enviar"),null).create();
        dialog.setOnDismissListener(d->{closed=true;timer.removeCallbacks(poll);worker.shutdownNow();onDismiss.run();});
        dialog.show();Rift.skin(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->send());
        timer.post(poll);
    }
    private int dp(int n){return Math.round(activity.getResources().getDisplayMetrics().density*n);}
    void close(){if(!closed)dialog.dismiss();}
    private JSONObject call(String action,Object value){
        try{return client.send(action,value,null);}catch(Exception e){return null;}
    }
    private void refresh(){
        if(closed || loading)return;
        loading=true;
        worker.execute(()->{
            JSONObject result=call(read,null);
            activity.runOnUiThread(()->{
                if(closed)return;
                loading=false;
                JSONArray messages=result==null?null:result.optJSONArray("messages");
                if(messages!=null){
                    String signature=messages.toString();
                    if(!signature.equals(previous)){
                        boolean bottom=scroll.getScrollY()+scroll.getHeight()>=history.getHeight()-dp(32);
                        previous=signature;
                        StringBuilder text=new StringBuilder();
                        for(int i=0;i<messages.length();i++){
                            JSONObject m=messages.optJSONObject(i);
                            if(m!=null)text.append(m.optString("name")).append(": ").append(m.optString("body")).append("\n");
                        }
                        history.setText(text.length()==0?Language.t("Todavía no hay mensajes."):text.toString());
                        if(bottom || text.length()==0)scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
                    }
                }else if(previous.isEmpty())history.setText(Language.t("Chat aún no disponible."));
                timer.removeCallbacks(poll);timer.postDelayed(poll,2000);
            });
        });
    }
    private void send(){
        String message=input.getText().toString().trim();
        if(closed || message.isEmpty())return;
        Button button=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        button.setEnabled(false);
        worker.execute(()->{
            JSONObject result=call(write,message);
            activity.runOnUiThread(()->{
                if(closed)return;
                button.setEnabled(true);
                if(result!=null && !result.has("error")){
                    if(input.getText().toString().trim().equals(message))input.setText("");
                }else Toast.makeText(activity,Language.t("No se pudo enviar el mensaje. Inténtalo de nuevo."),Toast.LENGTH_LONG).show();
                timer.removeCallbacks(poll);timer.post(poll);
            });
        });
    }
}
