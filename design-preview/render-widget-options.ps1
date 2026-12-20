Add-Type -AssemblyName System.Drawing
$bitmap=[Drawing.Bitmap]::new(1000,800)
$graphics=[Drawing.Graphics]::FromImage($bitmap)
$graphics.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::AntiAlias
$graphics.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit
function Draw-Panel($x,$y,$w,$h,$radius,$fill,$border){
    $path=[Drawing.Drawing2D.GraphicsPath]::new()
    $d=$radius*2
    $path.AddArc($x,$y,$d,$d,180,90)
    $path.AddArc(($x+$w-$d),$y,$d,$d,270,90)
    $path.AddArc(($x+$w-$d),($y+$h-$d),$d,$d,0,90)
    $path.AddArc($x,($y+$h-$d),$d,$d,90,90)
    $path.CloseFigure()
    $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml($fill))
    $pen=[Drawing.Pen]::new([Drawing.ColorTranslator]::FromHtml($border),1.5)
    $graphics.FillPath($brush,$path);$graphics.DrawPath($pen,$path)
    $pen.Dispose();$brush.Dispose();$path.Dispose()
}
function Draw-Label($text,$x,$y,$size,$color,$bold=$false){
    $style=if($bold){[Drawing.FontStyle]::Bold}else{[Drawing.FontStyle]::Regular}
    $font=[Drawing.Font]::new('Segoe UI',$size,$style,[Drawing.GraphicsUnit]::Pixel)
    $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml($color))
    $graphics.DrawString($text,$font,$brush,[single]$x,[single]$y)
    $brush.Dispose();$font.Dispose()
}
function Draw-Tool($text,$x,$y,$w){
    Draw-Panel $x $y $w 28 7 '#122B37' '#526A71'
    Draw-Label $text ($x+8) ($y+5) 13 '#E4C381'
}
$graphics.Clear([Drawing.ColorTranslator]::FromHtml('#08121C'))
Draw-Label 'RemoteQueue · Diseños del widget' 36 22 32 '#E4C381' $true
Draw-Label 'Propuestas para un tamaño de dos filas' 38 66 17 '#ADC0CB'
foreach($y in @(112,330,548)){
    Draw-Panel 30 $y 476 192 18 '#142530' '#253946'
    Draw-Panel 46 ($y+20) 444 150 16 '#0B2430' '#A18755'
}
# A
$y=112
Draw-Label 'League of Legends' 62 ($y+30) 18 '#E4C381' $true
Draw-Label '● Conectado' 375 ($y+33) 13 '#76D7B5'
Draw-Panel 62 ($y+64) 411 37 8 '#12434A' '#60BBC0'
Draw-Label '▶  Buscar partida' 215 ($y+72) 16 '#C9F7F1' $true
Draw-Tool 'Historial y rango' 62 ($y+109) 199
Draw-Tool 'Avisos ●' 268 ($y+109) 205
Draw-Label 'A · Equilibrado' 537 ($y+39) 24 '#E4C381' $true
Draw-Label 'Búsqueda destacada y dos' 538 ($y+78) 17 '#B8C8D1'
Draw-Label 'accesos debajo.' 538 ($y+102) 17 '#B8C8D1'
# B
$y=330
Draw-Label 'League of Legends' 62 ($y+35) 17 '#E4C381' $true
Draw-Label '● Conectado' 62 ($y+61) 13 '#76D7B5'
Draw-Panel 62 ($y+88) 263 34 8 '#12434A' '#60BBC0'
Draw-Label '▶  Buscar partida' 127 ($y+94) 15 '#C9F7F1' $true
Draw-Tool 'Historial' 340 ($y+31) 133
Draw-Tool 'Rango' 340 ($y+64) 133
Draw-Tool 'Avisos ●' 340 ($y+97) 133
Draw-Label 'B · Panel lateral' 537 ($y+39) 24 '#E4C381' $true
Draw-Label 'Accesos a la derecha y' 538 ($y+78) 17 '#B8C8D1'
Draw-Label 'estado a la izquierda.' 538 ($y+102) 17 '#B8C8D1'
# C
$y=548
Draw-Label 'League of Legends' 62 ($y+30) 18 '#E4C381' $true
Draw-Label '● Conectado' 375 ($y+33) 13 '#76D7B5'
Draw-Panel 62 ($y+65) 128 35 7 '#12434A' '#60BBC0'
Draw-Label '▶ Buscar' 83 ($y+72) 15 '#C9F7F1' $true
Draw-Tool 'Historial' 197 ($y+69) 129
Draw-Tool 'Avisos ●' 333 ($y+69) 140
Draw-Label 'Solo/Dúo · 258 PL' 62 ($y+111) 14 '#ADC0CB'
Draw-Label 'C · Barra rápida' 537 ($y+39) 24 '#E4C381' $true
Draw-Label 'Tres acciones en una fila' 538 ($y+78) 17 '#B8C8D1'
Draw-Label 'y rango visible.' 538 ($y+102) 17 '#B8C8D1'
$graphics.Dispose()
$bitmap.Save((Join-Path $PSScriptRoot 'widget-options.png'),[Drawing.Imaging.ImageFormat]::Png)
$bitmap.Dispose()
