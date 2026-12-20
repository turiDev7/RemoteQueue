package dev.draftlink;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.*;

final class Updates {
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final String UPDATE="dev.draftlink.UPDATE", CANCEL="dev.draftlink.CANCEL";
    private static final String API="https://api.github.com/repos/turiDev7/RemoteQueue/releases/latest";
    private static final String PREFIX="https://github.com/turiDev7/RemoteQueue/releases/download/";
    private static final String CHANNEL="draftlink-updates";
    private static final int NOTICE=52;
    static final class Release {
        String tag,url,hash;
        long size;
        Bridge bridge;
    }
    static int compare(String a,String b){
        if(!a.matches("v?\\d+\\.\\d+(\\.\\d+)?") || !b.matches("v?\\d+\\.\\d+(\\.\\d+)?"))
            throw new IllegalArgumentException("Versión no válida");
        String[] x=a.replaceFirst("^v","").split("\\."),y=b.replaceFirst("^v","").split("\\.");
        for(int i=0;i<3;i++){
            int p=i<x.length?Integer.parseInt(x[i]):0,q=i<y.length?Integer.parseInt(y[i]):0;
            if(p!=q)return Integer.compare(p,q);
        }
        return 0;
    }
    private static String installed(Context c)throws Exception{
        return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
    }
    private static HttpURLConnection connect(String address)throws Exception{
        for(int i=0;i<6;i++){
            URL url=new URL(address);
            String host=url.getHost();
            if(!url.getProtocol().equals("https") || !(host.equals("api.github.com") || host.equals("github.com") ||
                host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com") ||
                host.equals("github-releases.githubusercontent.com")))throw new IOException("Destino no permitido");
            HttpURLConnection c=(HttpURLConnection)url.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(12000);c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent","DraftLink");
            int status=c.getResponseCode();
            if(status==404 && address.equals(API)){c.disconnect();return null;}
            if(status>=300 && status<400){
                String next=c.getHeaderField("Location");c.disconnect();
                if(next==null)throw new IOException("Redirección inválida");
                address=new URL(url,next).toString();continue;
            }
            if(status!=200){c.disconnect();throw new IOException("GitHub: HTTP "+status);}
            return c;
        }
        throw new IOException("Demasiadas redirecciones");
    }
    static Release latest(Context c)throws Exception{
        HttpURLConnection conn=connect(API);
        if(conn==null)return null;
        JSONObject data;
        try(InputStream in=conn.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){if(out.size()+n>1024*1024)throw new IOException("Respuesta demasiado grande");out.write(buf,0,n);}
            data=new JSONObject(out.toString("UTF-8"));
        }finally{conn.disconnect();}
        String tag=data.getString("tag_name");
        if(data.optBoolean("draft") || data.optBoolean("prerelease") || compare(tag,installed(c))<=0)return null;
        JSONArray assets=data.getJSONArray("assets");
        for(int i=0;i<assets.length();i++){
            JSONObject a=assets.getJSONObject(i);
            if(!"DraftLink.apk".equals(a.optString("name")))continue;
            Release r=new Release();r.tag=tag;r.url=a.getString("browser_download_url");
            String digest=a.optString("digest");
            r.size=a.getLong("size");
            if(!r.url.startsWith(PREFIX) || !digest.matches("sha256:[0-9a-fA-F]{64}") || r.size<=0 || r.size>150000000)
                throw new IOException("El APK no tiene una verificación válida");
            r.hash=digest.substring(7);return r;
        }
        throw new IOException("La release no contiene DraftLink.apk");
    }
    static Release local(Context c,Bridge bridge)throws Exception{
        if(bridge==null)return null;
        JSONObject data=bridge.send("updateInfo",null,null);
        if(!data.has("tag"))return null;
        Release r=new Release();
        r.tag=data.getString("tag");r.hash=data.getString("hash");r.size=data.getLong("size");r.bridge=bridge;
        if(!r.hash.matches("[a-f0-9]{64}") || r.size<=0 || r.size>150000000)
            throw new IOException("Actualización local no válida");
        return compare(r.tag,installed(c))>0?r:null;
    }
    static boolean dismissed(Context c,String tag){
        return tag.equals(c.getSharedPreferences("updates",0).getString("dismissed",""));
    }
    static void dismiss(Context c,String tag){
        c.getSharedPreferences("updates",0).edit().putString("dismissed",tag).apply();
        c.getSystemService(NotificationManager.class).cancel(NOTICE);
    }
    static void notifyUpdate(Context c,Release r){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Actualizaciones",NotificationManager.IMPORTANCE_DEFAULT));
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)return;
        Intent open=new Intent(c,MainActivity.class).setAction(UPDATE).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent update=PendingIntent.getActivity(c,52,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent cancel=PendingIntent.getBroadcast(c,53,new Intent(c,UpdateReceiver.class).setAction(CANCEL).putExtra("tag",r.tag),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(NOTICE,new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(Language.t("Hay una nueva versión disponible")).setContentText("RemoteQueue "+r.tag)
            .setContentIntent(update).setAutoCancel(true)
            .addAction(new Notification.Action.Builder(null,Language.t("Actualizar"),update).build())
            .addAction(new Notification.Action.Builder(null,Language.t("Cancelar"),cancel).build()).build());
    }
    static void schedule(Context c){
        JobScheduler jobs=c.getSystemService(JobScheduler.class);
        try {
            if(jobs.getPendingJob(705)==null)jobs.schedule(new JobInfo.Builder(705,new ComponentName(c,UpdateJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(24*60*60*1000L).build());
        } catch(SecurityException | IllegalArgumentException | IllegalStateException e){
            android.util.Log.w("DraftLink","No se pudo programar la búsqueda de actualizaciones",e);
        }
    }
    static File download(Context c,Release r)throws Exception{
        File file=new File(c.getCacheDir(),"update.apk");
        MessageDigest sha=MessageDigest.getInstance("SHA-256");long total=0;
        InputStream source;
        if(r.bridge!=null)source=r.bridge.openUpdate();
        else{
            HttpURLConnection conn=connect(r.url);
            source=new FilterInputStream(conn.getInputStream()){
                @Override public void close()throws IOException{try{super.close();}finally{conn.disconnect();}}
            };
        }
        try(InputStream in=source;FileOutputStream out=new FileOutputStream(file)){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))!=-1){
                total+=n;if(total>r.size)throw new IOException("Tamaño incorrecto");
                sha.update(buf,0,n);out.write(buf,0,n);
            }
        }
        StringBuilder hex=new StringBuilder();for(byte b:sha.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        if(total!=r.size || !hex.toString().equalsIgnoreCase(r.hash)){file.delete();throw new IOException("Verificación SHA-256 fallida");}
        return verifyArchive(c,file,r);
    }
    private static File verifyArchive(Context c,File file,Release r)throws Exception{
        PackageManager pm=c.getPackageManager();
        PackageInfo archive=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNATURES);
        PackageInfo current=pm.getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNATURES);
        if(archive==null || !c.getPackageName().equals(archive.packageName) ||
            archive.versionCode<=current.versionCode || compare(archive.versionName,r.tag)!=0 ||
            archive.signatures==null || current.signatures==null || !Arrays.equals(archive.signatures,current.signatures)){
            file.delete();throw new IOException("El APK no coincide con la firma o versión de RemoteQueue");
        }
        return file;
    }
    static void stage(Context c,Release r)throws Exception{
        android.content.SharedPreferences prefs=c.getSharedPreferences("staged-update",0);
        prefs.edit().clear().commit();
        File source=download(c,r),target=new File(c.getCacheDir(),"staged-update.apk");
        if(target.exists() && !target.delete())throw new IOException("No se pudo reemplazar la actualización");
        if(!source.renameTo(target))throw new IOException("No se pudo guardar la actualización");
        prefs.edit().putString("tag",r.tag).putString("hash",r.hash).putLong("size",r.size).commit();
    }
    static Release staged(Context c){
        android.content.SharedPreferences prefs=c.getSharedPreferences("staged-update",0);
        String tag=prefs.getString("tag",null),hash=prefs.getString("hash",null);
        long size=prefs.getLong("size",0);
        File file=new File(c.getCacheDir(),"staged-update.apk");
        try{
            if(tag==null || hash==null || !hash.matches("[a-f0-9]{64}") || size<=0 || file.length()!=size ||
                compare(tag,installed(c))<=0)return null;
            Release r=new Release();r.tag=tag;r.hash=hash;r.size=size;return r;
        }catch(Exception ignored){return null;}
    }
    static File verifiedStage(Context c,Release r)throws Exception{
        Release saved=staged(c);
        if(saved==null || compare(saved.tag,r.tag)!=0 || !saved.hash.equals(r.hash))return null;
        File file=new File(c.getCacheDir(),"staged-update.apk");
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){
            byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)sha.update(buf,0,n);
        }
        StringBuilder hex=new StringBuilder();for(byte b:sha.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        if(!hex.toString().equals(r.hash)){file.delete();throw new IOException("Verificación SHA-256 fallida");}
        return verifyArchive(c,file,r);
    }
    static void install(Context c,File file)throws Exception{
        PackageInstaller installer=c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        int id=installer.createSession(params);
        try(PackageInstaller.Session session=installer.openSession(id)){
            try(InputStream in=new FileInputStream(file);OutputStream out=session.openWrite("base.apk",0,file.length())){
                byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
                session.fsync(out);
            }
            Intent callback=new Intent(c,UpdateReceiver.class).setAction("dev.draftlink.INSTALL");
            PendingIntent result=PendingIntent.getBroadcast(c,id,callback,PendingIntent.FLAG_UPDATE_CURRENT|
                (Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
            session.commit(result.getIntentSender());
        }catch(Exception e){
            try{installer.abandonSession(id);}catch(RuntimeException cleanup){e.addSuppressed(cleanup);}
            throw e;
        }
    }
}
