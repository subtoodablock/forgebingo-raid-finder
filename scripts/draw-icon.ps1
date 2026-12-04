# Draws the plugin icon: the ForgeBingo blood drop in front of a twisted bow and Tumeken's shadow,
# as 15x15 pixel art (an odd size, so the 7-wide drop sits exactly on the centre line), then saves it at whole-number scales (no blurring).
#   powershell -File scripts/draw-icon.ps1
Add-Type -AssemblyName System.Drawing

$N = 15
$grid = New-Object 'char[,]' $N, $N
for ($y = 0; $y -lt $N; $y++) { for ($x = 0; $x -lt $N; $x++) { $grid[$x, $y] = '.' } }

function Set-Px($x, $y, $c) { if ($x -ge 0 -and $y -ge 0 -and $x -lt $N -and $y -lt $N) { $grid[$x, $y] = $c } }

# Behind the drop, crossed like a crest: a twisted bow from the top-left to the
# bottom-right, and Tumeken's shadow from the top-right to the bottom-left.
# Drawn from scratch in the game's spirit, not copied from its sprites.
# Twisted bow: pale-green limb with a dark edge, curled tips, and a string.
for ($i = 1; $i -le 13; $i++) {
  Set-Px $i $i 'T'
  Set-Px ($i + 1) $i 'U'
}
Set-Px 0 1 'T'; Set-Px 1 0 'U'      # top tip curls back
Set-Px 14 13 'T'; Set-Px 13 14 'U'  # bottom tip curls back
for ($i = 3; $i -le 13; $i++) { Set-Px ($i - 2) $i 'W' }   # bow string
# Tumeken's shadow: dark staff, gold head with a cyan gem at the top-right.
for ($i = 3; $i -le 13; $i++) {
  Set-Px (14 - $i) $i 'P'
  Set-Px (15 - $i) $i 'Q'
}
Set-Px 12 0 'G'; Set-Px 11 1 'G'; Set-Px 13 1 'G'; Set-Px 12 2 'G'; Set-Px 14 2 'G'; Set-Px 13 3 'G'
Set-Px 12 1 'C'; Set-Px 13 2 'C'
Set-Px 1 13 'Y'; Set-Px 0 14 'Y'    # gold foot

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

# A black outline around the bow and staff, so they read on the dark sidebar.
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
  'T' = '#b9c98a'; 'U' = '#5a6b34'; 'W' = '#d8d2b8'; 'P' = '#4a3560'; 'Q' = '#221a2c'
  'G' = '#e0a83a'; 'Y' = '#9a6414'; 'C' = '#5fe6ff'
}

function Save-Icon($scale, $path) {
  $bmp = New-Object System.Drawing.Bitmap ($N * $scale), ($N * $scale), ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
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
Save-Icon 1 (Join-Path $root 'src\main\resources\com\forgebingo\raidfinder\icon.png')   # sidebar button (15x15)
Save-Icon 3 (Join-Path $root 'icon.png')                                                 # Plugin Hub listing (45x45)
Save-Icon 12 (Join-Path $root 'build\shots\icon-preview.png')                            # for looking at
'icon drawn'
