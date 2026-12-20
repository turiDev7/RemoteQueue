$ErrorActionPreference='Stop'
if($PSVersionTable.PSVersion.Major -ge 7){
    & "$env:WINDIR/System32/WindowsPowerShell/v1.0/powershell.exe" -NoProfile -ExecutionPolicy Bypass -File $PSCommandPath
    exit $LASTEXITCODE
}
$directory=Join-Path (Split-Path $PSScriptRoot) 'app/src/main/assets/rank-emblems'
New-Item -ItemType Directory -Force $directory | Out-Null
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
public static class RankImageCrop {
    public static void Save(string input,string output) {
        using(var source=new Bitmap(input))
        using(var rgba=new Bitmap(source.Width,source.Height,PixelFormat.Format32bppArgb)) {
            using(var g=Graphics.FromImage(rgba)) g.DrawImageUnscaled(source,0,0);
            var bits=rgba.LockBits(new Rectangle(0,0,rgba.Width,rgba.Height),ImageLockMode.ReadOnly,PixelFormat.Format32bppArgb);
            var bytes=new byte[bits.Stride*bits.Height];
            Marshal.Copy(bits.Scan0,bytes,0,bytes.Length);
            rgba.UnlockBits(bits);
            int l=rgba.Width,t=rgba.Height,r=0,b=0;
            for(int y=0;y<rgba.Height;y++) for(int x=0;x<rgba.Width;x++)
                if(bytes[y*bits.Stride+x*4+3]>16){l=Math.Min(l,x);r=Math.Max(r,x);t=Math.Min(t,y);b=Math.Max(b,y);}
            if(l>r)throw new Exception("Empty emblem");
            var rect=new Rectangle(l,t,r-l+1,b-t+1);
            double scale=Math.Min(1,384.0/Math.Max(rect.Width,rect.Height));
            using(var result=new Bitmap(Math.Max(1,(int)(rect.Width*scale)),Math.Max(1,(int)(rect.Height*scale)),PixelFormat.Format32bppArgb)){
                using(var g=Graphics.FromImage(result)){
                    g.InterpolationMode=System.Drawing.Drawing2D.InterpolationMode.HighQualityBicubic;
                    g.DrawImage(rgba,new Rectangle(0,0,result.Width,result.Height),rect,GraphicsUnit.Pixel);
                }
                result.Save(output,ImageFormat.Png);
            }
        }
    }
}
'@
$base='https://raw.communitydragon.org/latest/plugins/rcp-fe-lol-static-assets/global/default/ranked-emblem'
foreach($tier in @('iron','bronze','silver','gold','platinum','emerald','diamond','master','grandmaster','challenger')){
    $temporary=[IO.Path]::GetTempFileName()
    try {
        Invoke-WebRequest -Uri "$base/emblem-$tier.png" -OutFile $temporary
        $cropped="$temporary.png"
        [RankImageCrop]::Save($temporary,$cropped)
        Copy-Item -LiteralPath $cropped -Destination (Join-Path $directory "$tier.png") -Force
    } finally {
        Remove-Item -LiteralPath $temporary -ErrorAction SilentlyContinue
        Remove-Item -LiteralPath "$temporary.png" -ErrorAction SilentlyContinue
    }
}
