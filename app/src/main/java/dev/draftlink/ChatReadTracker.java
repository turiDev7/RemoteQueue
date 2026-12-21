package dev.draftlink;

import org.json.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Tracks read message identities across overlapping, rolling chat histories. */
final class ChatReadTracker {
    private final LinkedHashSet<String> read=new LinkedHashSet<>();
    private final List<String> current=new ArrayList<>();
    ChatReadTracker(String saved){
        try{
            JSONArray keys=new JSONArray(saved==null?"[]":saved);
            for(int i=0;i<keys.length();i++)read.add(keys.optString(i));
        }catch(JSONException ignored){}
    }
    static String digest(String value){
        try{
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result=new StringBuilder();
            for(byte b:bytes)result.append(String.format(Locale.ROOT,"%02x",b & 255));
            return result.toString();
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    void update(JSONArray messages){
        current.clear();
        Map<String,Integer> occurrences=new HashMap<>();
        for(int i=0;i<messages.length();i++){
            JSONObject message=messages.optJSONObject(i);
            if(message==null || message.optBoolean("self") || message.optString("body").trim().isEmpty())continue;
            String id=message.optString("id","");
            String identity;
            if(!id.isEmpty())identity="id:"+id;
            else{
                String content=message.optString("name")+"\u0000"+message.optString("body")+"\u0000"+message.optString("time");
                int n=occurrences.containsKey(content)?occurrences.get(content)+1:1;
                occurrences.put(content,n);
                identity="content:"+content+"\u0000"+n;
            }
            String key=digest(identity);
            if(!current.contains(key))current.add(key);
        }
    }
    int unread(){
        int count=0;
        for(String key:current)if(!read.contains(key))count++;
        return count;
    }
    String markRead(){
        read.addAll(current);
        while(read.size()>500)read.remove(read.iterator().next());
        return new JSONArray(read).toString();
    }
}
