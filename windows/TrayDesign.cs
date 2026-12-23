using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Linq;
using System.Runtime.InteropServices;
using System.Windows.Forms;

sealed class DesignButton : Button {
    public string Symbol="";
    public bool Selected;
    public bool Primary;
    bool hover;
    public DesignButton(){
        FlatStyle=FlatStyle.Flat;
        SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|
            ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw,true);
        Cursor=Cursors.Hand;
    }
    protected override void OnMouseEnter(EventArgs e){hover=true;Invalidate();base.OnMouseEnter(e);}
    protected override void OnMouseLeave(EventArgs e){hover=false;Invalidate();base.OnMouseLeave(e);}
    protected override void OnEnabledChanged(EventArgs e){base.OnEnabledChanged(e);Invalidate();}
    protected override void OnPaint(PaintEventArgs e){
        var g=e.Graphics;
        g.SmoothingMode=SmoothingMode.AntiAlias;
        g.Clear(BackColor);
        var rect=new Rectangle(1,1,Width-3,Height-3);
        Color fill=Selected||Primary?Color.FromArgb(0,68,71):Color.FromArgb(22,39,51);
        if(hover && Enabled)fill=Color.FromArgb(13,79,83);
        Color border=Selected||Primary?Tray.Accent:Color.FromArgb(65,91,105);
        if(!Enabled){fill=Color.FromArgb(22,32,41);border=Color.FromArgb(48,63,73);}
        using(var path=Tray.Rounded(rect,9))
        using(var brush=new SolidBrush(fill))
        using(var pen=new Pen(border,1.3f)){
            g.FillPath(brush,path);g.DrawPath(pen,path);
        }
        int inset=Symbol.Length>0?40:10;
        if(Symbol.Length>0)Tray.DrawSymbol(g,Symbol,new Rectangle(13,(Height-22)/2,22,22),
            Enabled?(Selected||Primary?Tray.Accent:Tray.Gold):Color.Gray);
        TextRenderer.DrawText(g,Text,Font,new Rectangle(inset,0,Width-inset-8,Height),
            Enabled?ForeColor:Color.Gray,TextFormatFlags.VerticalCenter|TextFormatFlags.Left|
            TextFormatFlags.EndEllipsis|TextFormatFlags.NoPrefix);
        if(Focused && ShowFocusCues)ControlPaint.DrawFocusRectangle(g,new Rectangle(4,4,Width-8,Height-8));
    }
}

sealed class SettingsSwitch : CheckBox {
    public SettingsSwitch(){
        Appearance=Appearance.Button;
        FlatStyle=FlatStyle.Flat;
        BackColor=Tray.SettingsShell;
        ForeColor=Color.White;
        Cursor=Cursors.Hand;
        SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|
            ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw,true);
    }
    protected override void OnPaint(PaintEventArgs e){
        var g=e.Graphics;g.Clear(BackColor);g.SmoothingMode=SmoothingMode.AntiAlias;
        var track=new Rectangle(2,(Height-24)/2,44,24);
        using(var path=Tray.Rounded(track,12))
        using(var fill=new SolidBrush(Checked && Enabled?Color.FromArgb(0,104,101):Color.FromArgb(41,58,70)))
        using(var border=new Pen(Checked && Enabled?Tray.Accent:Color.FromArgb(92,113,126),1.4f)){
            g.FillPath(fill,path);g.DrawPath(border,path);
        }
        using(var knob=new SolidBrush(!Enabled?Color.Gray:Checked?Tray.Accent:Color.FromArgb(174,190,201)))
            g.FillEllipse(knob,Checked?27:6,track.Y+4,16,16);
        TextRenderer.DrawText(g,Text,Font,new Rectangle(58,0,Width-58,Height),
            Enabled?ForeColor:Color.Gray,TextFormatFlags.VerticalCenter|TextFormatFlags.Left|TextFormatFlags.NoPrefix);
        if(Focused && ShowFocusCues)ControlPaint.DrawFocusRectangle(g,new Rectangle(1,1,Width-3,Height-3));
    }
}

sealed class LanguageMenuRenderer : ToolStripProfessionalRenderer {
    protected override void OnRenderToolStripBackground(ToolStripRenderEventArgs e){
        using(var brush=new SolidBrush(Tray.SettingsShell))e.Graphics.FillRectangle(brush,e.AffectedBounds);
    }
    protected override void OnRenderImageMargin(ToolStripRenderEventArgs e){}
    protected override void OnRenderMenuItemBackground(ToolStripItemRenderEventArgs e){
        using(var brush=new SolidBrush(e.Item.Selected?Color.FromArgb(0,68,71):Tray.SettingsShell))
            e.Graphics.FillRectangle(brush,new Rectangle(Point.Empty,e.Item.Size));
    }
    protected override void OnRenderItemCheck(ToolStripItemImageRenderEventArgs e){
        Tray.DrawDiamond(e.Graphics,new Rectangle(5,(e.Item.Height-16)/2,16,16));
    }
    protected override void OnRenderItemText(ToolStripItemTextRenderEventArgs e){
        e.TextColor=Color.White;
        base.OnRenderItemText(e);
    }
}

partial class Tray {
    internal static readonly Color Accent=Color.FromArgb(34,224,210);
    internal static readonly Color Gold=Color.FromArgb(232,193,113);
    internal static readonly Color SettingsShell=Color.FromArgb(11,21,30);
    static readonly Color Shell=SettingsShell;
    static readonly Color Sidebar=Color.FromArgb(15,28,37);
    static readonly Color Muted=Color.FromArgb(163,181,195);
    Panel content,connectionPage,settingsPage,developerPage;
    DesignButton connectionNav,settingsNav,developerNav,copyPin;
    DesignButton languageButton;
    ContextMenuStrip languageMenu;
    Label badge,qrPlaceholder;
    SettingsSwitch startupCheck,automaticCheck,minimizeCheck;
    ToolStripMenuItem startupSetting,automaticSetting,minimizeSetting;

    [DllImport("dwmapi.dll")]
    static extern int DwmSetWindowAttribute(IntPtr hwnd,int attribute,ref int value,int size);
    protected override void OnHandleCreated(EventArgs e){
        base.OnHandleCreated(e);
        try{
            int enabled=1;
            if(DwmSetWindowAttribute(Handle,20,ref enabled,4)!=0)
                DwmSetWindowAttribute(Handle,19,ref enabled,4);
        }catch(DllNotFoundException){}catch(EntryPointNotFoundException){}
    }

    internal static GraphicsPath Rounded(Rectangle r,int radius){
        int d=Math.Min(radius*2,Math.Min(r.Width,r.Height));
        var p=new GraphicsPath();
        p.AddArc(r.Left,r.Top,d,d,180,90);
        p.AddArc(r.Right-d,r.Top,d,d,270,90);
        p.AddArc(r.Right-d,r.Bottom-d,d,d,0,90);
        p.AddArc(r.Left,r.Bottom-d,d,d,90,90);
        p.CloseFigure();return p;
    }
    internal static void DrawDiamond(Graphics g,Rectangle r){
        g.SmoothingMode=SmoothingMode.AntiAlias;
        int x=r.X+r.Width/2,y=r.Y+r.Height/2;
        var outer=new[]{new Point(x,r.Top),new Point(r.Right,y),new Point(x,r.Bottom),new Point(r.Left,y)};
        var inner=new[]{new Point(x,r.Top+r.Height/5),new Point(r.Right-r.Width/5,y),
            new Point(x,r.Bottom-r.Height/5),new Point(r.Left+r.Width/5,y)};
        var core=new[]{new Point(x,r.Top+r.Height/3),new Point(r.Right-r.Width/3,y),
            new Point(x,r.Bottom-r.Height/3),new Point(r.Left+r.Width/3,y)};
        using(var pen=new Pen(Gold,Math.Max(1.5f,r.Width/18f)))
        using(var brush=new SolidBrush(Accent)){
            g.DrawPolygon(pen,outer);g.FillPolygon(brush,core);
            pen.Color=Accent;g.DrawLines(pen,new[]{inner[1],inner[2],inner[3]});
        }
    }
    internal static void DrawSymbol(Graphics g,string symbol,Rectangle r,Color color){
        g.SmoothingMode=SmoothingMode.AntiAlias;
        var state=g.Save();
        g.TranslateTransform(r.X,r.Y);g.ScaleTransform(r.Width/24f,r.Height/24f);
        using(var p=new Pen(color,1.8f)){
            p.StartCap=LineCap.Round;p.EndCap=LineCap.Round;p.LineJoin=LineJoin.Round;
            if(symbol=="link"){
                g.DrawArc(p,2,9,13,10,35,250);g.DrawArc(p,9,4,13,10,215,250);
                g.DrawLine(p,8,15,16,9);
            }else if(symbol=="settings"){
                var teeth=new PointF[32];
                for(int i=0;i<teeth.Length;i++){
                    double angle=(i*360.0/teeth.Length-90)*Math.PI/180;
                    double radius=(i%4==0 || i%4==3)?8.5:11;
                    teeth[i]=new PointF(12+(float)(radius*Math.Cos(angle)),12+(float)(radius*Math.Sin(angle)));
                }
                g.DrawPolygon(p,teeth);g.DrawEllipse(p,8.5f,8.5f,7,7);
            }else if(symbol=="download"){
                g.DrawLine(p,12,3,12,15);g.DrawLines(p,new[]{new Point(7,11),new Point(12,16),new Point(17,11)});
                g.DrawLines(p,new[]{new Point(3,17),new Point(3,21),new Point(21,21),new Point(21,17)});
            }else if(symbol=="copy"){
                g.DrawRectangle(p,7,7,13,15);g.DrawLines(p,new[]{new Point(15,3),new Point(3,3),new Point(3,17)});
            }else if(symbol=="refresh"){
                g.DrawArc(p,3,3,18,18,195,145);g.DrawArc(p,3,3,18,18,15,145);
                g.DrawLines(p,new[]{new Point(16,8),new Point(21,9),new Point(21,4)});
                g.DrawLines(p,new[]{new Point(8,16),new Point(3,15),new Point(3,20)});
            }else if(symbol=="disconnect"){
                g.DrawLine(p,8,7,5,10);g.DrawLine(p,5,10,5,15);g.DrawLine(p,5,15,9,19);
                g.DrawLine(p,16,5,20,9);g.DrawLine(p,20,9,20,14);g.DrawLine(p,20,14,17,17);
                g.DrawLine(p,3,3,21,21);
            }else if(symbol=="lock"){
                g.DrawRectangle(p,5,10,14,12);g.DrawArc(p,8,2,8,15,180,180);
            }else if(symbol=="phone"){
                g.DrawRectangle(p,6,2,12,20);g.DrawLine(p,10,19,14,19);
            }else if(symbol=="globe"){
                g.DrawEllipse(p,2,2,20,20);g.DrawEllipse(p,8,2,8,20);
                g.DrawLine(p,3,9,21,9);g.DrawLine(p,3,15,21,15);
            }else if(symbol=="code"){
                g.DrawLines(p,new[]{new Point(8,6),new Point(2,12),new Point(8,18)});
                g.DrawLines(p,new[]{new Point(16,6),new Point(22,12),new Point(16,18)});
                g.DrawLine(p,14,4,10,20);
            }
        }
        g.Restore(state);
    }

    Label MakeLabel(Panel parent,string text,int x,int y,int w,int h,float size,Color color,bool bold,bool translate){
        var label=new Label {ForeColor=color,BackColor=parent.BackColor,
            Font=new Font("Segoe UI",size,bold?FontStyle.Bold:FontStyle.Regular),
            TextAlign=ContentAlignment.MiddleLeft};
        label.SetBounds(x,y,w,h);
        if(translate)Bind(label,text);else label.Text=text;
        parent.Controls.Add(label);return label;
    }
    DesignButton MakeButton(Panel parent,string text,string symbol,int x,int y,int w,int h,bool primary){
        var button=new DesignButton {Symbol=symbol,Primary=primary,BackColor=parent.BackColor,
            ForeColor=Color.White,Font=new Font("Segoe UI",10,FontStyle.Bold)};
        button.SetBounds(x,y,w,h);Bind(button,text);parent.Controls.Add(button);return button;
    }
    void Rule(Panel parent,int x,int y,int width){
        var line=new Panel {BackColor=Color.FromArgb(88,80,54)};
        if(width==621)line.Anchor=AnchorStyles.Top|AnchorStyles.Left|AnchorStyles.Right;
        if(width==188 && y==487)line.Anchor=AnchorStyles.Bottom|AnchorStyles.Left;
        if(parent==connectionPage && y==490)line.Anchor=AnchorStyles.Bottom|AnchorStyles.Left|AnchorStyles.Right;
        line.SetBounds(x,y,width,1);parent.Controls.Add(line);
    }
    Panel MakePage(){
        var page=new Panel {BackColor=Shell};
        page.Dock=DockStyle.Fill;content.Controls.Add(page);page.Visible=false;return page;
    }
    void BuildConnectorView(){
        BackColor=Shell;
        var side=new Panel {BackColor=Sidebar};
        side.Anchor=AnchorStyles.Top|AnchorStyles.Bottom|AnchorStyles.Left;
        side.SetBounds(0,0,220,565);Controls.Add(side);
        var logo=new Panel {BackColor=Sidebar};
        logo.SetBounds(78,25,64,64);
        logo.Paint+=(s,e)=>DrawDiamond(e.Graphics,new Rectangle(4,4,56,56));
        side.Controls.Add(logo);
        var brand=new Panel {BackColor=Sidebar};
        brand.SetBounds(0,91,220,40);
        brand.Paint+=(s,e)=>{
            using(var font=new Font("Segoe UI",19,FontStyle.Bold)){
                var a=TextRenderer.MeasureText(e.Graphics,"Remote",font,Size.Empty,TextFormatFlags.NoPadding);
                var b=TextRenderer.MeasureText(e.Graphics,"Queue",font,Size.Empty,TextFormatFlags.NoPadding);
                int x=(brand.Width-a.Width-b.Width)/2;
                TextRenderer.DrawText(e.Graphics,"Remote",font,new Point(x,2),Color.White,TextFormatFlags.NoPadding);
                TextRenderer.DrawText(e.Graphics,"Queue",font,new Point(x+a.Width,2),Accent,TextFormatFlags.NoPadding);
            }
        };
        side.Controls.Add(brand);
        Rule(side,16,145,188);
        connectionNav=MakeButton(side,"Conexión","link",12,160,196,44,true);
        settingsNav=MakeButton(side,"Ajustes","settings",12,211,196,44,false);
        developerNav=MakeButton(side,"Desarrollador","code",12,262,196,44,false);
        connectionNav.Click+=(s,e)=>SelectPage(0);
        settingsNav.Click+=(s,e)=>SelectPage(1);
        developerNav.Click+=(s,e)=>SelectPage(2);
        Rule(side,16,487,188);
        languageButton=new DesignButton {Symbol="globe",BackColor=Sidebar,ForeColor=Color.White};
        languageButton.Anchor=AnchorStyles.Bottom|AnchorStyles.Left;
        languageButton.SetBounds(12,497,196,44);side.Controls.Add(languageButton);
        languageMenu=new ContextMenuStrip {BackColor=Sidebar,ForeColor=Color.White,
            Renderer=new LanguageMenuRenderer(),ShowImageMargin=false,ShowCheckMargin=true,
            Font=new Font("Segoe UI",10),Padding=new Padding(5)};
        foreach(string name in new[]{"English","Español"}){
            var item=new ToolStripMenuItem(name);
            item.Click+=(s,e)=>ChangeLanguage(name=="English");
            languageMenu.Items.Add(item);
        }
        languageButton.Click+=(s,e)=>languageMenu.Show(languageButton,new Point(0,-languageMenu.PreferredSize.Height));
        RefreshLanguageButton();
        content=new Panel {BackColor=Shell};
        content.Anchor=AnchorStyles.Top|AnchorStyles.Bottom|AnchorStyles.Left|AnchorStyles.Right;
        content.SetBounds(220,0,680,565);Controls.Add(content);
        connectionPage=MakePage();settingsPage=MakePage();developerPage=MakePage();
        MakeLabel(connectionPage,"Conectar un dispositivo",28,23,430,45,21,Color.White,true,true);
        badge=MakeLabel(connectionPage,"",485,28,164,34,10,Accent,true,false);
        badge.Anchor=AnchorStyles.Top|AnchorStyles.Right;
        badge.TextAlign=ContentAlignment.MiddleCenter;
        badge.Paint+=(s,e)=>{
            using(var path=Rounded(new Rectangle(1,1,badge.Width-3,badge.Height-3),15))
            using(var pen=new Pen(badge.ForeColor))e.Graphics.DrawPath(pen,path);
        };
        Rule(connectionPage,28,79,621);
        MakeLabel(connectionPage,"Escanea el código con la app móvil RemoteQueue.",28,91,620,38,12,Muted,false,true);
        var qrFrame=new Panel {BackColor=Color.White};
        qrFrame.SetBounds(28,145,250,250);connectionPage.Controls.Add(qrFrame);
        image.SetBounds(8,8,234,234);image.SizeMode=PictureBoxSizeMode.CenterImage;
        image.BackColor=Color.White;qrFrame.Controls.Add(image);
        qrPlaceholder=MakeLabel(qrFrame,"Esperando código QR…",8,8,234,234,11,Color.FromArgb(55,75,85),false,true);
        qrPlaceholder.TextAlign=ContentAlignment.MiddleCenter;
        MakeLabel(connectionPage,"PIN",312,149,300,30,11,Muted,true,false);
        pin.SetBounds(312,181,335,59);
        pin.Font=new Font("Segoe UI",29,FontStyle.Bold);pin.ForeColor=Color.White;pin.BackColor=Shell;
        pin.TextAlign=ContentAlignment.MiddleLeft;connectionPage.Controls.Add(pin);
        copyPin=MakeButton(connectionPage,"Copiar PIN","copy",312,248,208,42,true);
        copyPin.Click+=(s,e)=>CopyCurrentPin();
        var renew=MakeButton(connectionPage,"Vincular otro dispositivo","phone",312,306,330,44,false);
        renew.Click+=(s,e)=>{
            OpenPanel(false,false,true);
        };
        var disconnect=MakeButton(connectionPage,"Desconectar y generar códigos","disconnect",312,354,330,44,false);
        disconnect.Name="disconnectBridge";
        disconnect.Click+=(s,e)=>DisconnectBridge();
        caption.SetBounds(28,405,621,70);caption.ForeColor=Muted;caption.BackColor=Shell;
        caption.Anchor=AnchorStyles.Bottom|AnchorStyles.Left|AnchorStyles.Right;
        caption.TextAlign=ContentAlignment.MiddleLeft;connectionPage.Controls.Add(caption);
        Rule(connectionPage,28,490,621);
        var footer=MakeLabel(connectionPage,"Red local · Cifrado",56,504,350,34,10,Muted,false,true);
        footer.Anchor=AnchorStyles.Bottom|AnchorStyles.Left;
        var lockIcon=new Panel {BackColor=Shell};
        lockIcon.Anchor=AnchorStyles.Bottom|AnchorStyles.Left;
        lockIcon.SetBounds(28,509,22,22);
        lockIcon.Paint+=(s,e)=>DrawSymbol(e.Graphics,"lock",new Rectangle(0,0,22,22),Accent);
        connectionPage.Controls.Add(lockIcon);
        MakeLabel(settingsPage,"Ajustes",28,23,600,45,21,Color.White,true,true);
        Rule(settingsPage,28,79,621);
        startupCheck=MakeCheck(settingsPage,"Iniciar con Windows",105);
        minimizeCheck=MakeCheck(settingsPage,"Minimizar a la bandeja al cerrar",153);
        automaticCheck=MakeCheck(settingsPage,"Actualizaciones automáticas",201);
        Rule(settingsPage,28,257,621);
        updateStatus.SetBounds(28,270,610,44);updateStatus.ForeColor=Muted;updateStatus.BackColor=Shell;
        updateStatus.TextAlign=ContentAlignment.MiddleLeft;settingsPage.Controls.Add(updateStatus);
        search.Symbol="download";search.Primary=true;search.BackColor=Shell;search.ForeColor=Color.White;
        search.Font=new Font("Segoe UI",10,FontStyle.Bold);search.SetBounds(28,326,260,44);
        Bind(search,"Buscar actualizaciones");settingsPage.Controls.Add(search);
        search.Click+=(s,e)=>CheckUpdates(true);
        MakeLabel(developerPage,"Desarrollador",28,23,600,45,21,Color.White,true,true);
        Rule(developerPage,28,79,621);
        MakeLabel(developerPage,"Desarrollado por",28,105,600,35,12,Muted,false,true);
        MakeLabel(developerPage,"turigar",28,143,600,48,20,Gold,true,false);
        var profile=MakeButton(developerPage,"Abrir perfil de GitHub","globe",28,210,270,44,true);
        profile.Click+=(s,e)=>OpenDeveloperProfile();
        SelectPage(0);RefreshConnectorView();
    }
    void OpenDeveloperProfile(){
        try{
            System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(
                "https://github.com/turidev7"){UseShellExecute=true});
        }catch(Exception){
            MessageBox.Show(this,T("No se pudo abrir el perfil de GitHub."),"RemoteQueue",
                MessageBoxButtons.OK,MessageBoxIcon.Warning);
        }
    }
    void RefreshLanguageButton(){
        languageButton.Text=(english?"English":"Español")+"   ▾";
        languageButton.AccessibleName=T("Idioma");
        languageMenu.Items[0].Text="English";languageMenu.Items[1].Text="Español";
        ((ToolStripMenuItem)languageMenu.Items[0]).Checked=english;
        ((ToolStripMenuItem)languageMenu.Items[1]).Checked=!english;
    }
    SettingsSwitch MakeCheck(Panel page,string text,int y){
        var check=new SettingsSwitch {BackColor=Shell,ForeColor=Color.White,Font=new Font("Segoe UI",11)};
        check.SetBounds(28,y,500,38);Bind(check,text);page.Controls.Add(check);return check;
    }
    void ConnectSettings(ToolStripMenuItem startup,ToolStripMenuItem automatic,ToolStripMenuItem minimize,bool automaticAvailable){
        startupSetting=startup;automaticSetting=automatic;minimizeSetting=minimize;
        automaticCheck.Enabled=automaticAvailable;
        startupCheck.Checked=startup.Checked;automaticCheck.Checked=automatic.Checked;
        minimizeCheck.Checked=minimize.Checked;
        startupCheck.Click+=(s,e)=>{startup.PerformClick();startupCheck.Checked=startup.Checked;};
        automaticCheck.Click+=(s,e)=>{automatic.PerformClick();automaticCheck.Checked=automatic.Checked;};
        minimizeCheck.Click+=(s,e)=>{minimize.PerformClick();minimizeCheck.Checked=minimize.Checked;};
    }
    void SelectPage(int page){
        connectionPage.Visible=page==0;settingsPage.Visible=page==1;developerPage.Visible=page==2;
        connectionNav.Selected=page==0;settingsNav.Selected=page==1;developerNav.Selected=page==2;
        connectionNav.Primary=page==0;settingsNav.Primary=page==1;developerNav.Primary=page==2;
        connectionNav.Invalidate();settingsNav.Invalidate();developerNav.Invalidate();
        if(startupSetting!=null){
            startupCheck.Checked=startupSetting.Checked;automaticCheck.Checked=automaticSetting.Checked;
            minimizeCheck.Checked=minimizeSetting.Checked;
        }
    }
    void RefreshConnectorView(){
        if(badge==null || copyPin==null || qrPlaceholder==null)return;
        bool hasCode=image.Image!=null;
        bool running=child!=null;
        var disconnect=connectionPage.Controls["disconnectBridge"];
        if(disconnect!=null)disconnect.Enabled=running;
        badge.Text=T(paired?"Móvil conectado":running?"Puente activo":"Puente detenido");
        badge.ForeColor=running?Accent:Muted;badge.Invalidate();
        qrPlaceholder.Visible=!hasCode;image.Visible=hasCode;
        copyPin.Enabled=hasCode && pin.Text.Length>0;
        if(!hasCode)pin.Text="— — — —";
    }
    void CopyCurrentPin(){
        if(image.Image==null)return;
        string value=pin.Text.Replace(" ","");
        if(value.Length!=8 || !value.All(Char.IsDigit))return;
        try{Clipboard.SetText(value);Caption("PIN copiado");}
        catch(System.Runtime.InteropServices.ExternalException){Caption("No se pudo copiar el PIN.");}
    }
}
