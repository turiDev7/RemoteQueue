package dev.draftlink;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class PairStore {
    private static final String ALIAS="draftlink-pairing";
    private final Context context;
    PairStore(Context context){this.context=context.getApplicationContext();}
    private SecretKey key()throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    void save(String code){
        try{
            if(code.equals(load())){
                if(revoked())context.getSharedPreferences("pairing",0).edit().remove("revoked").commit();
                return;
            }
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key());
            byte[] encrypted=cipher.doFinal(code.getBytes("UTF-8"));
            context.getSharedPreferences("pairing",0).edit()
                .putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP))
                .putString("data",Base64.encodeToString(encrypted,Base64.NO_WRAP)).remove("revoked").commit();
        }catch(Exception ignored){}
    }
    String load(){
        try{
            android.content.SharedPreferences prefs=context.getSharedPreferences("pairing",0);
            if(!prefs.contains("data"))return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(prefs.getString("data",""),Base64.NO_WRAP)),"UTF-8");
        }catch(Exception ignored){return null;}
    }
    boolean revoked(){return context.getSharedPreferences("pairing",0).getBoolean("revoked",false);}
    void markRevoked(){context.getSharedPreferences("pairing",0).edit().putBoolean("revoked",true).commit();}
    void clear(){context.getSharedPreferences("pairing",0).edit().clear().apply();}
}
