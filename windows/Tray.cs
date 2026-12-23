using System;
using System.IO;
using System.Net;
using System.Net.NetworkInformation;
using System.Linq;
using System.Collections.Generic;
using System.Drawing;
using System.Windows.Forms;
using System.Diagnostics;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using System.Web.Script.Serialization;
using QRCoder;
using Microsoft.Win32;

partial class Tray : Form {
    static bool english=ReadEnglish();
    static readonly Dictionary<string,string> translations=@"Desconectar y generar códigos|Disconnect and generate codes
Buscar actualizaciones|Check for updates
Versión |Version~
Doble clic para conectar|Double-click to connect
Abrir RemoteQueue|Open RemoteQueue
Iniciar con Windows|Start with Windows
Actualización automática|Automatic updates
Actualizaciones automáticas|Automatic updates
Minimizar a la bandeja|Minimize to tray
Minimizar a la bandeja al cerrar|Minimize to tray on close
Puente desconectado.|Bridge disconnected.
Desarrollador|Developer
Desarrollado por|Developed by
Abrir perfil de GitHub|Open GitHub profile
No se pudo abrir el perfil de GitHub.|Could not open the GitHub profile.
Las actualizaciones Dev se gestionan con el script local.|Dev updates are managed by the local script.
Inicio de Windows|Windows startup
Actualizaciones|Updates
Desconectar|Disconnect
Móvil desconectado. Puedes reconectar desde el PC guardado.|Phone disconnected. You can reconnect using the saved PC.
Móvil conectado. Escanea el QR para vincular otro dispositivo.|Phone connected. Scan the QR code to link another device.
Vincular otro dispositivo|Link another device
Los códigos han caducado. Pulsa Vincular otro dispositivo para crear otros códigos.|The codes expired. Select Link another device to create new ones.
Salir|Exit
Haz doble clic en el icono para mostrar el QR y el PIN.|Double-click the icon to show the QR and PIN.
Modo desarrollo · actualización local|Development mode · local update
Actualiza desde el script local de desarrollo.|Update using the local development script.
Buscando actualizaciones…|Checking for updates…
No se pudo consultar GitHub|Could not reach GitHub
Nueva versión disponible: |New version available:~
Tienes la última versión|You have the latest version
No hay una versión publicada más reciente.|No newer published version is available.
Hay una nueva versión disponible · |A new version is available ·~
Actualizar|Update
Cancelar|Cancel
Descargando y verificando…|Downloading and verifying…
No se pudo actualizar|Update failed
Conecta el PC a una red privada y vuelve a intentarlo.|Connect the PC to a private network and try again.
Preparando la conexión local…|Preparing the local connection…
Sesión cerrada o puerto ocupado. Genera nuevos códigos.|Session closed or port busy. Generate new codes.
No se pudo iniciar: |Could not start:~
Móvil conectado. Puedes cerrar esta ventana.|Phone connected. You can close this window.
Conectado|Connected
Escanea el QR o introduce el PIN en la misma red. Válidos durante 3 minutos.|Scan the QR code or enter the PIN on the same network. Codes expire in 3 minutes.
Versión no válida|Invalid version
Destino no permitido|Destination not allowed
Redirección inválida|Invalid redirect
Demasiadas redirecciones|Too many redirects
Respuesta demasiado grande|Response too large
El ZIP no tiene una verificación válida|The ZIP has no valid verification
La release no contiene DraftLink-Windows.zip|The release does not contain DraftLink-Windows.zip
La firma del editor no coincide o no es válida|The publisher signature is invalid or does not match
Tamaño incorrecto|Incorrect size
Descarga incompleta|Incomplete download
Verificación SHA-256 fallida|SHA-256 verification failed
Ruta inválida|Invalid path
Archivo inesperado|Unexpected file
ZIP demasiado grande|ZIP too large
Archivo incompleto|Incomplete file
ZIP incompleto|Incomplete ZIP
La versión del ejecutable no coincide|The executable version does not match
Solicitud inválida|Invalid request
DraftLink sigue abierto|DraftLink is still open
No se pudo completar la actualización: |Could not complete the update:~
Idioma|Language
Conexión|Connection
Ajustes|Settings
Conectar un dispositivo|Connect a device
Escanea el código con la app móvil RemoteQueue.|Scan the code with the RemoteQueue mobile app.
Puente activo|Bridge running
Puente detenido|Bridge stopped
Móvil conectado|Phone connected
Copiar PIN|Copy PIN
PIN copiado|PIN copied
No se pudo copiar el PIN.|Could not copy the PIN.
Generar nuevos códigos|Generate new codes
Red local · Cifrado|Local network · Encrypted
Idioma de la aplicación|Application language
Se desconectará el móvil y se generarán nuevos códigos. ¿Continuar?|This will disconnect the phone and generate new codes. Continue?
Esperando código QR…|Waiting for QR code…".Split(new[]{'\n'},StringSplitOptions.RemoveEmptyEntries)
        .Select(line=>line.TrimEnd('\r').Split('|')).ToDictionary(pair=>pair[0],pair=>pair[1].Replace("~"," "));
    static bool ReadEnglish(){
        using(var key=Registry.CurrentUser.OpenSubKey(@"Software\DraftLink"))
            return key==null || !String.Equals(Convert.ToString(key.GetValue("Language","en")),"es",StringComparison.OrdinalIgnoreCase);
    }
    internal static string T(string text){
        if(!english || String.IsNullOrEmpty(text))return text;
        if(translations.ContainsKey(text))return translations[text];
        foreach(var pair in translations.OrderByDescending(p=>p.Key.Length))
            if(text.StartsWith(pair.Key,StringComparison.Ordinal))return pair.Value+text.Substring(pair.Key.Length);
        return text.Replace(" · Doble clic para conectar"," · Double-click to connect");
    }
    readonly List<Action> refreshLanguage=new List<Action>();
    void Bind(Control control,string text){
        Action refresh=()=>control.Text=T(text);
        refreshLanguage.Add(refresh);refresh();
    }
    void Bind(ToolStripItem item,string text){
        Action refresh=()=>item.Text=T(text);
        refreshLanguage.Add(refresh);refresh();
    }
    string captionSource="",statusSource="";
    void Caption(string text){captionSource=text;caption.Text=T(text);}
    void Status(string text){statusSource=text;updateStatus.Text=T(text);}
    void RefreshTrayTooltip(){
        icon.Text=(devMode?"RemoteQueue Dev":"RemoteQueue")+" · "+
            T(paired?"Móvil conectado":"Doble clic para conectar");
    }
    void SetPaired(bool value){paired=value;RefreshTrayTooltip();}
    void ChangeLanguage(bool useEnglish){
        english=useEnglish;
        using(var key=Registry.CurrentUser.CreateSubKey(@"Software\DraftLink"))
            key.SetValue("Language",english?"en":"es");
        foreach(var refresh in refreshLanguage)refresh();
        caption.Text=T(captionSource);updateStatus.Text=T(statusSource);
        if(pin.Text=="Conectado" || pin.Text=="Connected")pin.Text=T("Conectado");
        RefreshConnectorView();
        RefreshLanguageButton();
        RefreshTrayTooltip();
    }
    static readonly bool devMode=Environment.GetEnvironmentVariable("DRAFTLINK_DEV")=="1" ||
        Environment.GetCommandLineArgs().Contains("--dev");
    static string TrayMutex {get{return devMode?@"Local\DraftLinkDevTray":@"Local\DraftLinkTray";}}
    static string ShowEvent {get{return devMode?@"Local\RemoteQueueDevShow":@"Local\RemoteQueueShow";}}
    readonly NotifyIcon icon = new NotifyIcon();
    readonly PictureBox image = new PictureBox();
    readonly Label caption = new Label(), pin = new Label();
    string localIp;
    Process child;
    bool exiting;
    bool paired;
    DateTime codesStarted;
    readonly System.Windows.Forms.Timer startupRetry=new System.Windows.Forms.Timer();
    readonly System.Windows.Forms.Timer connectionLease=new System.Windows.Forms.Timer();
    DateTime lastHeartbeat=DateTime.MinValue;
    bool minimizeOnTray=ReadMinimizeOnTray();
    static readonly string root = AppDomain.CurrentDomain.BaseDirectory;

    [STAThread] static void Main(string[] args){
        if(args.Length>0 && args[0]=="--apply-update"){Updates.Apply(args);return;}
        bool first;
        using(var mutex = new System.Threading.Mutex(true,TrayMutex,out first)){
            if(!first){
                if(Array.IndexOf(args,"--background")>=0 || (devMode && Array.IndexOf(args,"--show")<0))return;
                for(int attempt=0;attempt<20;attempt++){
                    try{
                        using(var open=System.Threading.EventWaitHandle.OpenExisting(ShowEvent))open.Set();
                        break;
                    }catch(System.Threading.WaitHandleCannotBeOpenedException){System.Threading.Thread.Sleep(100);}
                }
                return;
            }
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            using(var t=new Tray()){
                t.WatchOpen();
                if(devMode)t.WatchDevShutdown();
                if(Array.IndexOf(args,"--background")<0 && (!devMode || Array.IndexOf(args,"--show")>=0))
                    t.BeginInvoke((Action)(()=>t.OpenPanel(false)));
                Application.Run();
            }
        }
    }

    void WatchOpen(){
        var signal=new System.Threading.EventWaitHandle(false,System.Threading.EventResetMode.AutoReset,ShowEvent);
        var thread=new System.Threading.Thread(()=>{
            using(signal){
                while(signal.WaitOne()){
                    if(exiting || IsDisposed)return;
                    try{BeginInvoke((Action)(()=>OpenPanel(false)));}catch(InvalidOperationException){return;}
                }
            }
        });
        thread.IsBackground=true;
        thread.Start();
    }

    void WatchDevShutdown(){
        var thread=new System.Threading.Thread(()=>{
            using(var signal=new System.Threading.EventWaitHandle(false,System.Threading.EventResetMode.AutoReset,@"Local\DraftLinkDevStop")){
                signal.WaitOne();
                if(!IsDisposed)BeginInvoke((Action)(()=>{
                    exiting=true;Stop();icon.Dispose();Application.Exit();
                }));
            }
        });
        thread.IsBackground=true;
        thread.Start();
    }

    Tray(){
        Text=devMode?"RemoteQueue Dev":"RemoteQueue";
        ClientSize=new Size(900,565);
        BackColor=Color.FromArgb(11,21,35);
        ForeColor=Color.White;
        Font=new Font("Segoe UI",10);
        StartPosition=FormStartPosition.CenterScreen;
        FormBorderStyle=FormBorderStyle.Sizable;
        MinimumSize=Size;
        MaximizeBox=true;
        BuildConnectorView();
        Status(devMode?"Las actualizaciones Dev se gestionan con el script local.":"Versión "+Updates.Version);
        using(var bmp=new Bitmap(32,32)){
            using(var g=Graphics.FromImage(bmp)){
                g.Clear(BackColor);
                DrawDiamond(g,new Rectangle(2,2,28,28));
            }
            icon.Icon=Icon=Icon.FromHandle(bmp.GetHicon());
        }
        RefreshTrayTooltip();
        icon.MouseDoubleClick+=(s,e)=>{if(e.Button==MouseButtons.Left)OpenPanel(false);};
        var menu=new ContextMenuStrip();
        Bind(menu.Items.Add("Abrir RemoteQueue",null,(s,e)=>OpenPanel(false)),"Abrir RemoteQueue");
        var startup=new ToolStripMenuItem("Iniciar con Windows");
        var automatic=new ToolStripMenuItem("Actualizaciones automáticas");
        var minimize=new ToolStripMenuItem("Minimizar a la bandeja al cerrar");
        Bind(minimize,"Minimizar a la bandeja al cerrar");
        minimize.Checked=minimizeOnTray;
        minimize.Click+=(s,e)=>{
            try{
                using(var key=Registry.CurrentUser.CreateSubKey(SettingsKey))
                    key.SetValue("MinimizeToTray",minimize.Checked?0:1,RegistryValueKind.DWord);
                minimizeOnTray=!minimize.Checked;
                minimize.Checked=minimizeOnTray;
            }catch(Exception error){MessageBox.Show(T(error.Message),T("Ajustes"));}
        };
        Bind(startup,"Iniciar con Windows");Bind(automatic,"Actualizaciones automáticas");
        startup.Checked=StartupEnabled();
        automatic.Checked=AutoUpdateEnabled();
        startup.Click+=(s,e)=>{
            try{
                using(var key=Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\Run")){
                    if(startup.Checked)key.DeleteValue(StartupName,false);
                    else key.SetValue(StartupName,"\""+Application.ExecutablePath+"\" --background"+(devMode?" --dev":""));
                }
                startup.Checked=!startup.Checked;
            }catch(Exception error){MessageBox.Show(T(error.Message),T("Inicio de Windows"));}
        };
        automatic.Click+=(s,e)=>{
            try{
                using(var key=Registry.CurrentUser.CreateSubKey(SettingsKey))
                    key.SetValue("AutoUpdate",automatic.Checked?0:1,RegistryValueKind.DWord);
                automatic.Checked=!automatic.Checked;
                if(automatic.Checked)CheckUpdates(false,true);
            }catch(Exception error){MessageBox.Show(T(error.Message),T("Actualizaciones"));}
        };
        menu.Items.Add(startup);
        menu.Items.Add(automatic);
        menu.Items.Add(minimize);
        ConnectSettings(startup,automatic,minimize,true);
        Bind(menu.Items.Add("Buscar actualizaciones",null,(s,e)=>{
            Show();Activate();CheckUpdates(true);
        }),"Buscar actualizaciones");
        menu.Items.Add(new ToolStripSeparator());
        Bind(menu.Items.Add("Desconectar y generar códigos",null,(s,e)=>DisconnectBridge()),"Desconectar y generar códigos");
        Bind(menu.Items.Add("Salir",null,(s,e)=>{exiting=true;Stop();icon.Dispose();Application.Exit();}),"Salir");
        icon.ContextMenuStrip=menu;
        icon.Visible=true;
        var handle=Handle;
        autoTimer.Interval=6*60*60*1000;
        autoTimer.Tick+=(s,e)=>{if(!devMode && AutoUpdateEnabled())CheckUpdates(false,true);};
        autoTimer.Start();
        if(automatic.Checked)BeginInvoke((Action)(()=>CheckUpdates(false,true)));
        BeginInvoke((Action)(()=>OpenBridgeInBackground()));
        startupRetry.Interval=15000;
        startupRetry.Tick+=(s,e)=>{if(child==null)OpenBridgeInBackground();else startupRetry.Stop();};
        startupRetry.Start();
        connectionLease.Interval=2000;
        connectionLease.Tick+=(s,e)=>{
            if(image.Image!=null && DateTime.UtcNow-codesStarted>=TimeSpan.FromMinutes(3)){
                ClearCodes();
                Caption("Los códigos han caducado. Pulsa Vincular otro dispositivo para crear otros códigos.");
            }
            if(paired && DateTime.UtcNow-lastHeartbeat>TimeSpan.FromSeconds(18)){
                SetPaired(false);
                Caption("Móvil desconectado. Puedes reconectar desde el PC guardado.");
            }
        };
        connectionLease.Start();
        FormClosing+=(s,e)=>{
            if(exiting || e.CloseReason!=CloseReason.UserClosing)return;
            if(minimizeOnTray){e.Cancel=true;Hide();return;}
            exiting=true;Stop();icon.Dispose();Application.ExitThread();
        };
        icon.ShowBalloonTip(3500,"RemoteQueue",T("Haz doble clic en el icono para mostrar el QR y el PIN."),ToolTipIcon.Info);
    }

    readonly DesignButton search=new DesignButton();
    readonly System.Windows.Forms.Timer autoTimer=new System.Windows.Forms.Timer();
    readonly Label updateStatus=new Label();
    Updates.Release available;
    bool checking,preparing,checkedOnce;

    static string SettingsKey {get{return devMode?@"Software\DraftLink-Dev":@"Software\DraftLink";}}
    static bool ReadMinimizeOnTray(){
        using(var key=Registry.CurrentUser.OpenSubKey(SettingsKey))
            return key==null || Convert.ToInt32(key.GetValue("MinimizeToTray",1))==1;
    }
    static string StartupName {get{return devMode?"DraftLinkDev":"DraftLink";}}
    static bool StartupEnabled(){
        using(var key=Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Run"))
            return key!=null && key.GetValue(StartupName)!=null;
    }
    static bool AutoUpdateEnabled(){
        using(var key=Registry.CurrentUser.OpenSubKey(SettingsKey))
            return key==null || Convert.ToInt32(key.GetValue("AutoUpdate",1))==1;
    }
    void CheckUpdates(bool manual,bool automatic=false){
        if(devMode){
            Status("Modo desarrollo · actualización local");
            if(manual)MessageBox.Show(this,T("Actualiza desde el script local de desarrollo."),"RemoteQueue");
            return;
        }
        if(checking || preparing)return;
        checking=true;search.Enabled=false;Status("Buscando actualizaciones…");
        System.Threading.ThreadPool.QueueUserWorkItem(_=>{
            Updates.Release release=null;Exception error=null;
            try{release=Updates.Latest();}catch(Exception e){error=e;}
            try {BeginInvoke((Action)(()=>{
                checking=false;search.Enabled=true;available=release;
                Status(error!=null?"No se pudo consultar GitHub":
                    release!=null?"Nueva versión disponible: "+release.Tag:"Tienes la última versión");
                if(automatic){
                    if(error==null && release!=null && AutoUpdateEnabled())InstallUpdate();
                    return;
                }
                if(error!=null)MessageBox.Show(this,T(error.Message),T("Actualizaciones"),MessageBoxButtons.OK,MessageBoxIcon.Warning);
                else if(release==null)MessageBox.Show(this,T("No hay una versión publicada más reciente."),T("Actualizaciones"));
                else if(ConfirmUpdate(release.Tag))InstallUpdate();
            }));}catch(InvalidOperationException){}
        });
    }

    bool ConfirmUpdate(string version){
        using(var dialog=new Form()){
            dialog.Text=T("Actualizaciones");
            dialog.ClientSize=new Size(340,150);
            dialog.BackColor=BackColor;
            dialog.ForeColor=Color.White;
            dialog.StartPosition=FormStartPosition.CenterParent;
            dialog.FormBorderStyle=FormBorderStyle.FixedDialog;
            dialog.MaximizeBox=false;dialog.MinimizeBox=false;
            var message=new Label {Text=T("Hay una nueva versión disponible · "+version),
                ForeColor=Color.White,TextAlign=ContentAlignment.MiddleCenter};
            message.SetBounds(12,12,316,68);
            var accept=new Button {Text=T("Actualizar"),DialogResult=DialogResult.OK};
            var cancel=new Button {Text=T("Cancelar"),DialogResult=DialogResult.Cancel};
            foreach(var button in new[]{accept,cancel}){
                button.FlatStyle=FlatStyle.Flat;
                button.BackColor=Color.FromArgb(22,52,68);
                button.ForeColor=Color.White;
                button.FlatAppearance.BorderColor=Color.Turquoise;
            }
            accept.SetBounds(20,94,144,40);cancel.SetBounds(176,94,144,40);
            dialog.Controls.AddRange(new Control[]{message,accept,cancel});
            dialog.AcceptButton=accept;dialog.CancelButton=cancel;
            return dialog.ShowDialog(this)==DialogResult.OK;
        }
    }

    void InstallUpdate(){
        if(available==null || preparing)return;
        var release=available;
        preparing=true;search.Enabled=false;
        Status("Descargando y verificando…");
        System.Threading.ThreadPool.QueueUserWorkItem(_=>{
            Exception error=null;
            try{Updates.Prepare(release);}catch(Exception e){error=e;}
            try {BeginInvoke((Action)(()=>{
                if(error!=null){
                    preparing=false;search.Enabled=true;
                    Status("No se pudo actualizar");
                    MessageBox.Show(this,T(error.Message),T("Actualizaciones"),MessageBoxButtons.OK,MessageBoxIcon.Warning);
                    return;
                }
                exiting=true;Stop();icon.Dispose();Application.Exit();
            }));}catch(InvalidOperationException){}
        });
    }

    void OpenPanel(bool renew,bool background=false,bool addDevice=false){
        if(!background){WindowState=FormWindowState.Normal; Show(); Activate();}
        if(!background && !checkedOnce){checkedOnce=true;if(!AutoUpdateEnabled())CheckUpdates(false);}
        if(child!=null && !renew && !addDevice && (background || paired || DateTime.UtcNow-codesStarted<TimeSpan.FromMinutes(3))) return;
        localIp=null;
        int bestScore=Int32.MinValue;
        foreach(var n in NetworkInterface.GetAllNetworkInterfaces()
            .Where(x=>x.OperationalStatus==OperationalStatus.Up &&
                x.NetworkInterfaceType!=NetworkInterfaceType.Loopback &&
                x.NetworkInterfaceType!=NetworkInterfaceType.Tunnel)){
            var type=n.NetworkInterfaceType;
            bool lan=type==NetworkInterfaceType.Ethernet || type==NetworkInterfaceType.GigabitEthernet ||
                type==NetworkInterfaceType.Wireless80211;
            string description=(n.Name+" "+n.Description).ToLowerInvariant();
            bool virtualAdapter=new[]{"virtual","vEthernet","vmware","vpn","tailscale","zerotier","hyper-v"}
                .Any(word=>description.Contains(word.ToLowerInvariant()));
            int score=(lan?20:0)+(n.GetIPProperties().GatewayAddresses.Count>0?10:0)-(virtualAdapter?40:0);
            foreach(var u in n.GetIPProperties().UnicastAddresses){
                var b=u.Address.GetAddressBytes();
                if(b.Length==4 && (b[0]==10 || b[0]==192&&b[1]==168 || b[0]==172&&b[1]>=16&&b[1]<=31) && score>bestScore){
                    localIp=u.Address.ToString();bestScore=score;
                }
            }
        }
        if(localIp==null){
            Stop();
            if(renew && !RevokeStoredToken())return;
            Caption("Conecta el PC a una red privada y vuelve a intentarlo.");return;
        }
        StartBridge(renew);
    }

    bool RevokeStoredToken(){
        string store=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            devMode?"DraftLink-Dev":"DraftLink","pairing.dat");
        if(!File.Exists(store))return true;
        try{
            var serializer=new JavaScriptSerializer();
            var bytes=ProtectedData.Unprotect(File.ReadAllBytes(store),null,DataProtectionScope.CurrentUser);
            var saved=serializer.Deserialize<System.Collections.Generic.Dictionary<string,string>>(System.Text.Encoding.UTF8.GetString(bytes));
            saved["token"]=Guid.NewGuid().ToString("N")+Guid.NewGuid().ToString("N");
            var data=System.Text.Encoding.UTF8.GetBytes(serializer.Serialize(saved));
            File.WriteAllBytes(store,ProtectedData.Protect(data,null,DataProtectionScope.CurrentUser));
            return true;
        }catch(Exception e){Caption("No se pudo renovar la vinculación: "+e.Message);return false;}
    }

    void OpenBridgeInBackground(){
        if(child!=null)return;
        OpenPanel(false,true);
    }

    void ClearCodes(){
        var old=image.Image;
        image.Image=null;
        if(old!=null) old.Dispose();
        pin.Text="";
        RefreshConnectorView();
    }

    void Stop(){
        ClearCodes();
        var p=child;
        child=null;
        SetPaired(false);
        RefreshConnectorView();
        if(p!=null){
            try {p.StandardInput.Close();if(!p.WaitForExit(600)) p.Kill();} catch {}
            p.Dispose();
        }
    }

    void DisconnectBridge(){
        startupRetry.Stop();
        OpenPanel(true);
    }

    void StartBridge(bool renew){
        Stop();
        SetPaired(false);
        codesStarted=DateTime.UtcNow;
        Caption("Preparando la conexión local…");
        caption.Refresh();
        try {
            string ip=localIp;
            string passphrase,fingerprint,pfx,token;
            var serializer=new JavaScriptSerializer();
            string store=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                devMode?"DraftLink-Dev":"DraftLink","pairing.dat");
            System.Collections.Generic.Dictionary<string,string> saved=null;
            if(File.Exists(store)){
                try{
                    var bytes=ProtectedData.Unprotect(File.ReadAllBytes(store),null,DataProtectionScope.CurrentUser);
                    saved=serializer.Deserialize<System.Collections.Generic.Dictionary<string,string>>(System.Text.Encoding.UTF8.GetString(bytes));
                }catch{}
            }
            if(saved!=null && saved.ContainsKey("token") && saved.ContainsKey("pfx")){
                passphrase=saved["passphrase"];fingerprint=saved["fingerprint"];pfx=saved["pfx"];
                token=renew ? Guid.NewGuid().ToString("N")+Guid.NewGuid().ToString("N") : saved["token"];
            }else{
            passphrase=Guid.NewGuid().ToString("N");
            token=Guid.NewGuid().ToString("N")+Guid.NewGuid().ToString("N");
            using(var rsa=new RSACryptoServiceProvider(2048)){
                rsa.PersistKeyInCsp=false;
                var req=new CertificateRequest("CN=DraftLink",rsa,HashAlgorithmName.SHA256,RSASignaturePadding.Pkcs1);
                var san=new SubjectAlternativeNameBuilder();
                san.AddIpAddress(IPAddress.Parse(ip));
                req.CertificateExtensions.Add(san.Build());
                using(var cert=req.CreateSelfSigned(DateTimeOffset.UtcNow.AddMinutes(-5),DateTimeOffset.UtcNow.AddDays(730)))
                using(var sha=SHA256.Create()){
                    fingerprint=BitConverter.ToString(sha.ComputeHash(cert.RawData)).Replace("-","");
                    pfx=Convert.ToBase64String(cert.Export(X509ContentType.Pfx,passphrase));
                }
            }
            }
            if(renew || saved==null || !saved.ContainsKey("token") || !saved.ContainsKey("pfx")){
            Directory.CreateDirectory(Path.GetDirectoryName(store));
            var data=System.Text.Encoding.UTF8.GetBytes(serializer.Serialize(new {passphrase,fingerprint,pfx,token}));
            File.WriteAllBytes(store,ProtectedData.Protect(data,null,DataProtectionScope.CurrentUser));
            }
            var start=new ProcessStartInfo(Path.Combine(root,"node.exe"),"bridge.mjs"){
                WorkingDirectory=root,UseShellExecute=false,CreateNoWindow=true,
                RedirectStandardInput=true,RedirectStandardOutput=true
            };
            start.EnvironmentVariables.Remove("NODE_OPTIONS");
            start.EnvironmentVariables.Remove("NODE_TLS_REJECT_UNAUTHORIZED");
            start.EnvironmentVariables.Remove("NODE_EXTRA_CA_CERTS");
            if(!File.Exists(@"C:\Riot Games\League of Legends\lockfile") && !start.EnvironmentVariables.ContainsKey("LEAGUE_LOCKFILE")){
                foreach(var proc in Process.GetProcessesByName("LeagueClientUx")){
                    try {start.EnvironmentVariables["LEAGUE_LOCKFILE"]=Path.Combine(Path.GetDirectoryName(proc.MainModule.FileName),"lockfile");} catch {}
                    proc.Dispose();
                }
            }
            var p=child=new Process{StartInfo=start,EnableRaisingEvents=true};
            p.OutputDataReceived+=(s,e)=>{
                if(e.Data!=null && !exiting) BeginInvoke((Action)(()=>{if(child==p) Receive(e.Data);}));
            };
            p.Exited+=(s,e)=>{if(!exiting) BeginInvoke((Action)(()=>{
                if(child!=p)return;
                Stop();Caption("Sesión cerrada o puerto ocupado. Genera nuevos códigos.");
            }));};
            p.Start();
            RefreshConnectorView();
            p.BeginOutputReadLine();
            p.StandardInput.WriteLine(serializer.Serialize(new {ip,pfx,passphrase,fingerprint,token,dev=devMode}));
        } catch(Exception e){Stop();Caption("No se pudo iniciar: "+e.Message);}
    }

    void Receive(string line){
        if(line=="heartbeat"){
            lastHeartbeat=DateTime.UtcNow;
            if(!paired){
                SetPaired(true);
                Caption(image.Image!=null?"Móvil conectado. Escanea el QR para vincular otro dispositivo.":"Móvil conectado. Puedes cerrar esta ventana.");
            }
            return;
        }
        if(line=="suspended" || line=="disconnected") ClearCodes();
        if(line=="suspended"){
            SetPaired(false);
            Caption("Móvil desconectado. Puedes reconectar desde el PC guardado.");
            return;
        }
        if(line=="disconnected"){
            SetPaired(false);
            OpenPanel(true,true);
            return;
        }
        if(line=="paired"){
            lastHeartbeat=DateTime.UtcNow;
            SetPaired(true);
            Caption(image.Image!=null?"Móvil conectado. Escanea el QR para vincular otro dispositivo.":"Móvil conectado. Puedes cerrar esta ventana.");
            RefreshConnectorView();
            return;
        }
        string[] fields=line.Split(' ');
        if(fields.Length!=4) return;
        using(var gen=new QRCodeGenerator())
        using(var data=gen.CreateQrCode(String.Join(" ",fields,0,3),QRCodeGenerator.ECCLevel.M))
        using(var qr=new QRCode(data)){
            image.SizeMode=PictureBoxSizeMode.CenterImage;
            image.Image=qr.GetGraphic(Math.Max(1,234/data.ModuleMatrix.Count));
        }
        pin.Text=fields[3].Insert(4," ");
        Caption("Escanea el QR o introduce el PIN en la misma red. Válidos durante 3 minutos.");
        RefreshConnectorView();
    }
}
