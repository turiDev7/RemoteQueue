package dev.draftlink;

import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
import org.json.JSONObject;
import java.util.concurrent.*;

final class Bridge {
    static final int RESULT_PC_REVOKED=16;
    private static final int BRIDGE_PORT=BuildConfig.REMOTEQUEUE_DEV?18787:8787;
    private static final int DISCOVERY_PORT=BuildConfig.REMOTEQUEUE_DEV?18788:8788;
    private volatile URL endpoint;
    private String token;
    private final String fingerprint;
    private final SSLSocketFactory sockets;
    private volatile boolean revoked;
    static void startHeartbeat(Bridge client){ConnectionMonitor.start(client);}
    static void stopHeartbeat(){ConnectionMonitor.stop();}
    static void pauseHeartbeat(){ConnectionMonitor.pause();}
    void adoptAddress(Bridge verified){
        if(!fingerprint.equals(verified.fingerprint) || !token.equals(verified.token))
            throw new IllegalArgumentException("Identidad de PC distinta");
        endpoint=verified.endpoint;
    }
    static final class RevokedException extends IOException {}
    boolean isRevoked(){return revoked;}
    void markRevoked(){revoked=true;}

    Bridge(String code) throws Exception {this(code,BRIDGE_PORT);}
    private Bridge(String code,int port) throws Exception {
        String[] parts = code.trim().split("\\s+");
        if (parts.length != 3 || !parts[0].matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")
                || !InetAddress.getByName(parts[0]).isSiteLocalAddress()
                || !parts[1].matches("[A-F0-9]{64}") || !parts[2].matches("[a-f0-9]{48}|[a-f0-9]{64}"))
            throw new IllegalArgumentException();
        endpoint = new URL("https://" + parts[0] + ":"+port+"/");
        token = parts[2];
        fingerprint=parts[1];
        final String pin = parts[1];
        SSLContext tls = SSLContext.getInstance("TLS");
        tls.init(null, new TrustManager[]{new X509TrustManager() {
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            public void checkClientTrusted(X509Certificate[] c, String t) throws CertificateException {
                throw new CertificateException();
            }
            public void checkServerTrusted(X509Certificate[] c, String t) throws CertificateException {
                c[0].checkValidity();
                try {
                    byte[] hash = MessageDigest.getInstance("SHA-256").digest(c[0].getEncoded());
                    StringBuilder actual = new StringBuilder();
                    for (byte b : hash) actual.append(String.format("%02X", b));
                    if (!pin.contentEquals(actual)) throw new CertificateException();
                } catch (NoSuchAlgorithmException e) { throw new CertificateException(e); }
            }
        }}, null);
        sockets = tls.getSocketFactory();
    }

    String savedCode(){return endpoint.getHost()+" "+fingerprint+" "+token;}

    // The update endpoint never attaches a game session or changes the saved PC.
    static Bridge findUpdate(String code)throws Exception{
        try{return findUpdate(code,18789,18790);}
        catch(IOException unavailable){return findUpdate(code,BRIDGE_PORT,DISCOVERY_PORT);}
    }
    private static Bridge findUpdate(String code,int port,int discoveryPort)throws Exception{
        String[] parts=code.trim().split("\\s+");
        Bridge direct=new Bridge(code,port);
        try{if(direct.send("ping",null,null).optBoolean("ok"))return direct;}catch(Exception ignored){}
        java.util.Set<InetAddress> destinations=new java.util.LinkedHashSet<>();
        destinations.add(InetAddress.getByName("255.255.255.255"));
        java.util.Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
        while(interfaces!=null && interfaces.hasMoreElements()){
            NetworkInterface network=interfaces.nextElement();
            if(!network.isUp() || network.isLoopback())continue;
            for(InterfaceAddress address:network.getInterfaceAddresses())
                if(address.getBroadcast()!=null)destinations.add(address.getBroadcast());
        }
        try(DatagramSocket socket=new DatagramSocket()){
            socket.setBroadcast(true);
            byte[] hello="DRAFTLINK/3".getBytes("UTF-8");
            for(int i=0;i<2;i++){
                for(InetAddress address:destinations)
                    try{socket.send(new DatagramPacket(hello,hello.length,address,discoveryPort));}catch(IOException ignored){}
                long deadline=android.os.SystemClock.elapsedRealtime()+700;
                while(android.os.SystemClock.elapsedRealtime()<deadline){
                    try{
                        socket.setSoTimeout((int)Math.max(1,deadline-android.os.SystemClock.elapsedRealtime()));
                        DatagramPacket packet=new DatagramPacket(new byte[180],180);socket.receive(packet);
                        String[] reply=new String(packet.getData(),0,packet.getLength(),"UTF-8").split(" ");
                        if(reply.length!=3 || !reply[0].equals("DL3") || !reply[2].equals(parts[1]))continue;
                        Bridge candidate=new Bridge(packet.getAddress().getHostAddress()+" "+parts[1]+" "+parts[2],port);
                        if(candidate.send("ping",null,null).optBoolean("ok"))return candidate;
                    }catch(SocketTimeoutException e){break;}catch(Exception ignored){}
                }
            }
        }
        throw new IOException("PC Dev no disponible");
    }

    private static boolean attachSaved(Bridge client)throws Exception{
        JSONObject ping=client.send("ping",null,null);
        return ping.optBoolean("ok") && (!ping.optBoolean("explicitAttach") || client.send("attach",null,null).optBoolean("ok"));
    }

    static Bridge reconnect(String code)throws Exception{
        String[] parts=code.trim().split("\\s+");
        Bridge saved=new Bridge(code);
        try{if(attachSaved(saved))return saved;}catch(Exception ignored){}
        if(saved.isRevoked())throw new RevokedException();
        java.util.Set<InetAddress> destinations=new java.util.LinkedHashSet<>();
        destinations.add(InetAddress.getByName("255.255.255.255"));
        try{
            java.util.Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
            while(interfaces!=null && interfaces.hasMoreElements()){
                NetworkInterface network=interfaces.nextElement();
                if(!network.isUp() || network.isLoopback())continue;
                for(InterfaceAddress address:network.getInterfaceAddresses())
                    if(address.getBroadcast()!=null)destinations.add(address.getBroadcast());
            }
        }catch(SocketException ignored){}
        try(DatagramSocket socket=new DatagramSocket()){
            socket.setBroadcast(true);
            byte[] hello="DRAFTLINK/3".getBytes("UTF-8");
            for(int i=0;i<3;i++){
                for(InetAddress destination:destinations){
                    try{socket.send(new DatagramPacket(hello,hello.length,destination,DISCOVERY_PORT));}catch(IOException ignored){}
                }
                Bridge found=discoveryReply(socket,parts,700);
                if(found!=null)return found;
            }
            // Some Wi-Fi networks drop broadcasts. Ask only devices on the local subnet;
            // the reply must still match the saved certificate and pass the TLS ping.
            java.util.Set<InetAddress> neighbors=new java.util.LinkedHashSet<>();
            try{
                java.util.Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
                while(interfaces!=null && interfaces.hasMoreElements()){
                    NetworkInterface network=interfaces.nextElement();
                    if(!network.isUp() || network.isLoopback() || network.isVirtual())continue;
                    for(InterfaceAddress address:network.getInterfaceAddresses())
                        neighbors.addAll(LocalDiscovery.neighbors(address));
                }
            }catch(SocketException ignored){}
            for(InetAddress address:neighbors){
                try{socket.send(new DatagramPacket(hello,hello.length,address,DISCOVERY_PORT));}catch(IOException ignored){}
            }
            if(!neighbors.isEmpty()){
                Bridge found=discoveryReply(socket,parts,1200);
                if(found!=null)return found;
            }
        }catch(RevokedException e){throw e;}catch(IOException ignored){}
        // Some routers block UDP discovery while allowing the bridge's TCP port.
        // Only the saved certificate can authenticate a candidate before its token is sent.
        java.util.Set<InetAddress> candidates=new java.util.LinkedHashSet<>();
        try{
            java.util.Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
            while(interfaces!=null && interfaces.hasMoreElements()){
                NetworkInterface network=interfaces.nextElement();
                if(!network.isUp() || network.isLoopback() || network.isVirtual())continue;
                for(InterfaceAddress address:network.getInterfaceAddresses())
                    candidates.addAll(LocalDiscovery.neighbors(address));
            }
        }catch(SocketException ignored){}
        Bridge found=discoverTcp(parts,candidates);
        if(found!=null){
            if(found.isRevoked())throw new RevokedException();
            if(attachSaved(found))return found;
        }
        throw new IOException("No se pudo encontrar el PC guardado");
    }

    static Bridge discoverTcp(String[] parts,Iterable<InetAddress> addresses)throws InterruptedException{
        ExecutorService pool=Executors.newFixedThreadPool(16);
        CompletionService<Bridge> results=new ExecutorCompletionService<>(pool);
        int count=0;
        try{
            for(InetAddress address:addresses){
                if(!(address instanceof Inet4Address) || !address.isSiteLocalAddress())continue;
                results.submit(()->{
                    try(Socket socket=new Socket()){
                        socket.connect(new InetSocketAddress(address,BRIDGE_PORT),350);
                    }catch(IOException e){return null;}
                    try{
                        Bridge candidate=new Bridge(address.getHostAddress()+" "+parts[1]+" "+parts[2]);
                        JSONObject ping=candidate.send("ping",null,null);
                        return ping.optBoolean("ok") || candidate.isRevoked()?candidate:null;
                    }catch(Exception e){return null;}
                });
                count++;
            }
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
            while(count-->0){
                long remaining=deadline-System.nanoTime();
                if(remaining<=0)break;
                Future<Bridge> future=results.poll(remaining,TimeUnit.NANOSECONDS);
                if(future==null)break;
                try{Bridge candidate=future.get();if(candidate!=null)return candidate;}
                catch(ExecutionException ignored){}
            }
            return null;
        }finally{pool.shutdownNow();}
    }

    private static Bridge discoveryReply(DatagramSocket socket,String[] parts,int timeout)throws Exception{
        long deadline=android.os.SystemClock.elapsedRealtime()+timeout;
        while(android.os.SystemClock.elapsedRealtime()<deadline){
            try {
                socket.setSoTimeout((int)Math.max(1,deadline-android.os.SystemClock.elapsedRealtime()));
                DatagramPacket packet=new DatagramPacket(new byte[180],180);socket.receive(packet);
                String[] reply=new String(packet.getData(),0,packet.getLength(),"UTF-8").split(" ");
                if(reply.length==3 && reply[0].equals("DL3") && reply[2].equals(parts[1])){
                    // The source address follows the interface used for discovery.
                    for(String address:new String[]{packet.getAddress().getHostAddress(),reply[1]}){
                        try{
                            Bridge candidate=new Bridge(address+" "+parts[1]+" "+parts[2]);
                            if(attachSaved(candidate))return candidate;
                            if(candidate.isRevoked())throw new RevokedException();
                        }catch(RevokedException e){throw e;}catch(Exception ignored){}
                    }
                }
            }catch(SocketTimeoutException ignored){break;}
        }
        return null;
    }

    Bridge claim() throws Exception {
        token = send("claim",null,null).getString("token");
        return this;
    }

    Bridge pair(String fingerprint, String pin) throws Exception {
        PinExchange exchange = new PinExchange(pin, fingerprint);
        JSONObject challenge = send("pair",new JSONObject().put("A",exchange.start()),null);
        String proof = exchange.prove(challenge.getString("salt"),challenge.getString("B"));
        JSONObject reply = send("pair",new JSONObject().put("id",challenge.getString("id")).put("proof",proof),null);
        token = reply.getString("token");
        return this;
    }

    static Bridge discover(String pin) throws Exception {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            socket.setSoTimeout(900);
            byte[] hello = "DRAFTLINK/2".getBytes("UTF-8");
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (int i=0;i<4;i++) {
                socket.send(new DatagramPacket(hello,hello.length,InetAddress.getByName("255.255.255.255"),DISCOVERY_PORT));
                DatagramPacket packet = new DatagramPacket(new byte[150],150);
                try { socket.receive(packet); } catch (SocketTimeoutException ex) { continue; }
                String[] parts = new String(packet.getData(),0,packet.getLength(),"UTF-8").split(" ");
                if (parts.length!=3 || !parts[0].equals("DL2") || !seen.add(parts[2])) continue;
                try {
                    return new Bridge(parts[1]+" "+parts[2]+" 000000000000000000000000000000000000000000000000")
                            .pair(parts[2],pin);
                } catch (Exception ignored) {}
            }
            throw new IOException("PIN");
        }
    }

    JSONObject send(String action, Object a, Object b) throws Exception {
        if(action.equals("ping") && b==null)b="probe";
        // The PC bridge handles one request at a time. A busy response means the
        // command was not executed, so it is safe to retry it.
        for(int attempt=0;;attempt++){
            JSONObject result=sendOnce(action,a,b);
            if(!action.equals("claim") && !action.equals("pair") && result.optBoolean("pairingRevoked"))revoked=true;
            if(!"Ocupado".equals(result.optString("error")) || attempt>=3)return result;
            Thread.sleep(150L << attempt);
        }
    }

    InputStream openUpdate() throws Exception {
        HttpsURLConnection http=(HttpsURLConnection)new URL(endpoint,"/update.apk").openConnection(Proxy.NO_PROXY);
        http.setSSLSocketFactory(sockets);
        http.setHostnameVerifier((host,session)->true);
        http.setInstanceFollowRedirects(false);
        http.setConnectTimeout(5000);http.setReadTimeout(30000);
        http.setRequestMethod("POST");http.setDoOutput(true);
        http.setRequestProperty("Authorization","Bearer "+token);
        try {
            try(OutputStream out=http.getOutputStream()){out.write(0);}
            if(http.getResponseCode()!=200)throw new IOException("No se pudo descargar desde el PC");
            return new FilterInputStream(http.getInputStream()){
                @Override public void close()throws IOException{try{super.close();}finally{http.disconnect();}}
            };
        }catch(Exception e){http.disconnect();throw e;}
    }

    private JSONObject sendOnce(String action, Object a, Object b) throws Exception {
        HttpsURLConnection http = (HttpsURLConnection) endpoint.openConnection(Proxy.NO_PROXY);
        try {
            http.setSSLSocketFactory(sockets);
            http.setHostnameVerifier((host,session)->true); // Certificate identity is verified by its pinned SHA-256.
            http.setInstanceFollowRedirects(false);
            boolean notification="notification".equals(b);
            http.setConnectTimeout(action.equals("suspend")?1500:notification?2000:action.equals("ping")?1500:3500);
            http.setReadTimeout(action.equals("suspend")?2000:notification?3500:action.equals("ping")?2500:action.startsWith("val")?22000:6500);
            http.setRequestMethod("POST");
            http.setDoOutput(true);
            http.setRequestProperty("Authorization", "Bearer " + token);
            http.setRequestProperty("Content-Type", "application/json");
            JSONObject body = new JSONObject().put("action", action).put("a", a).put("b", b);
            try (OutputStream out = http.getOutputStream()) {
                out.write(body.toString().getBytes("UTF-8"));
            }
            InputStream stream = http.getResponseCode() == 200 ? http.getInputStream() : http.getErrorStream();
            if(stream==null)throw new IOException("Respuesta vacía");
            try (Reader in = new InputStreamReader(stream, "UTF-8")) {
                StringBuilder data=new StringBuilder();
                char[] buffer=new char[8192];int count;
                while((count=in.read(buffer))!=-1){
                    if(data.length()+count>8000000)throw new IOException("Respuesta demasiado larga");
                    data.append(buffer,0,count);
                }
                return new JSONObject(data.toString());
            }
        } finally { http.disconnect(); }
    }
}
