# Draws the plugin icon: the ForgeBingo blood drop in front of the Soulreaper axe,
# as 15x15 pixel art (an odd size, so the 7-wide drop sits exactly on the centre line), then saves it at whole-number scales (no blurring).
#   powershell -File scripts/draw-icon.ps1
Add-Type -AssemblyName System.Drawing

$N = 15
$grid = New-Object 'char[,]' $N, $N
for ($y = 0; $y -lt $N; $y++) { for ($x = 0; $x -lt $N; $x++) { $grid[$x, $y] = '.' } }

function Set-Px($x, $y, $c) { if ($x -ge 0 -and $y -ge 0 -and $x -lt $N -and $y -lt $N) { $grid[$x, $y] = $c } }

# Behind the drop: the Soulreaper axe, drawn from scratch in the game's spirit (not
# copied from its sprite). Its big pale crescent blade, with the eye in it, sits in
# the top-right corner where the drop does not cover it; the hooked back spike
# points up-left; the purple haft runs behind the drop to a green grip and pommel.
#   B blade  A blade by the haft  E eye  S back spike  M metal cap
#   V purple haft  N green grip  O dark green pommel
# (Colour letters must differ by more than case: PowerShell tables ignore case.)
$axe = @(
  '...............',
  '.........SS.M..',
  '........S..VAB.',
  '..........VABB.',
  '.........VABEB.',
  '........VABBBB.',
  '.......V..BBBB.',
  '......V....BBB.',
  '.....V......BB.',
  '....V........B.',
  '...V...........',
  '..N............',
  '.N.............',
  'O..............',
  '...............'
)
for ($y = 0; $y -lt $axe.Count; $y++) {
  for ($x = 0; $x -lt $axe[$y].Length; $x++) {
    $ch = $axe[$y][$x]
    if ($ch -ne '.') { Set-Px $x $y $ch }
  }
}

# The ForgeBingo blood drop, exactly as in apps/web/public/brand/logo/blood-drop.svg.
$drop = @(
  '...K...',
  '..KLK..',
  '..KRK..',
  '..KRK..',
  '.KLRRK.',
  '.KRRRK.',
  'KLHRRRK',
  'KRRRRRK',
  'KRRRRDK',
  '.KDDDK.',
  '..KKK..'
)
$ox = 4; $oy = 2
for ($r = 0; $r -lt $drop.Count; $r++) {
  for ($c = 0; $c -lt 7; $c++) {
    $ch = $drop[$r][$c]
    if ($ch -ne '.') { Set-Px ($ox + $c) ($oy + $r) $ch }
  }
}

# A black outline around the axe, so it reads on the dark sidebar.
$outline = @()
for ($y = 0; $y -lt $N; $y++) {
  for ($x = 0; $x -lt $N; $x++) {
    if ($grid[$x, $y] -ne '.') { continue }
    foreach ($d in @(@(1, 0), @(-1, 0), @(0, 1), @(0, -1))) {
      $nx = $x + $d[0]; $ny = $y + $d[1]
      if ($nx -ge 0 -and $ny -ge 0 -and $nx -lt $N -and $ny -lt $N -and $grid[$nx, $ny] -ne '.' -and $grid[$nx, $ny] -ne 'K') { $outline += , @($x, $y); break }
    }
  }
}
foreach ($p in $outline) { $grid[$p[0], $p[1]] = 'K' }

$colors = @{
  'K' = '#000000'; 'R' = '#be2633'; 'L' = '#e15644'; 'H' = '#efa686'; 'D' = '#752847'
  'B' = '#e2deef'; 'A' = '#9a93b6'; 'E' = '#3a2552'; 'S' = '#b8b2cc'; 'M' = '#d8d4e6'
  'V' = '#7452a8'; 'N' = '#4caf72'; 'O' = '#2e7a4a'
}

# $canvas: the image size in pixels; the art sits in its top-left corner.
function Save-Icon($scale, $path, $canvas) {
  if (-not $canvas) { $canvas = $N * $scale }
  $bmp = New-Object System.Drawing.Bitmap $canvas, $canvas, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  for ($y = 0; $y -lt $N; $y++) {
    for ($x = 0; $x -lt $N; $x++) {
      $ch = [string]$grid[$x, $y]
      if ($ch -eq '.') { continue }
      $col = [System.Drawing.ColorTranslator]::FromHtml($colors[$ch])
      for ($dy = 0; $dy -lt $scale; $dy++) { for ($dx = 0; $dx -lt $scale; $dx++) { $bmp.SetPixel($x * $scale + $dx, $y * $scale + $dy, $col) } }
    }
  }
  $dir = Split-Path $path
  if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force $dir | Out-Null }
  $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Dispose()
}

$root = Split-Path $PSScriptRoot
# RuneLite scales sidebar icons to exactly 16x16, so save 16x16 (art plus a blank
# edge) and it is never resampled.
Save-Icon 1 (Join-Path $root 'src\main\resources\com\forgebingo\raidfinder\icon.png') 16   # sidebar button
Save-Icon 3 (Join-Path $root 'icon.png')                                                 # Plugin Hub listing (45x45)
Save-Icon 12 (Join-Path $root 'build\shots\icon-preview.png')                            # for looking at
'icon drawn'
