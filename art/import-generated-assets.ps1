# Mechanical atlas extraction, nearest-neighbor scaling and Minecraft UV packing only.
# Creative source artwork was produced with the OpenAI image tool; see ASSET_RIGHTS.yml.
param(
    [string]$ProjectRoot = (Split-Path $PSScriptRoot -Parent),
    [switch]$SpritesOnly
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$textureRoot = Join-Path $ProjectRoot 'src/main/resources/assets/holycraft/textures'
$atlas = [System.Drawing.Bitmap]::FromFile((Join-Path $PSScriptRoot 'source/devotional-atlas.png'))
$remaining = [System.Drawing.Bitmap]::FromFile((Join-Path $PSScriptRoot 'source/devotional-items-atlas.png'))
function New-Texture([int]$w, [int]$h) { return [System.Drawing.Bitmap]::new($w, $h, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb) }
function Copy-Region($source, $target, [double[]]$rect, [int[]]$dest, [switch]$Over) {
    $g = [System.Drawing.Graphics]::FromImage($target)
    try {
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $g.CompositingMode = if ($Over) { [System.Drawing.Drawing2D.CompositingMode]::SourceOver } else { [System.Drawing.Drawing2D.CompositingMode]::SourceCopy }
        $g.DrawImage($source, [System.Drawing.Rectangle]::new($dest[0],$dest[1],$dest[2],$dest[3]),
            [single]$rect[0], [single]$rect[1], [single]$rect[2], [single]$rect[3], [System.Drawing.GraphicsUnit]::Pixel)
    } finally { $g.Dispose() }
}
function Save-Texture($bitmap, [string]$path) {
    $target = Join-Path $textureRoot $path
    New-Item -ItemType Directory -Force -Path (Split-Path $target -Parent) | Out-Null
    $bitmap.Save($target, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}
$cells = @('item/medal.png','item/wedding_rings.png','item/dalmatic.png','item/chasuble.png',
    'item/mitre.png','item/relic_fragment.png','block/processional_candle.png','block/processional_candle_lit.png',
    'block/aisle_runner_white.png','block/aisle_runner_red.png','block/wedding_garland.png','item/baptismal_font.png',
    'item/chalice.png','item/paten.png','item/cruet_water.png','item/cruet_wine.png')
for ($i=0; $i -lt $cells.Count; $i++) {
    $cell = $atlas.Width / 4.0
    $rect = @((($i % 4)*$cell), ([math]::Floor($i/4)*$cell), $cell, $cell)
    # A runner is a continuous fabric tile, so discard transparent presentation margins.
    if ($i -eq 8 -or $i -eq 9) { $rect = @((($i%4)*$cell + 56), (2*$cell + 10), 184, 287) }
    # Keep inventory sprites and their matching block surfaces at vanilla 16px density.
    $bitmap = New-Texture 16 16
    Copy-Region $atlas $bitmap $rect @(0,0,16,16)
    Save-Texture $bitmap $cells[$i]
}
$items = @('rosary','crucifix','hand_crucifix','empty_vessel','water_vessel','holy_water','incense','cruet',
    'oil_stock','oil_stock_chrism','oil_stock_of_the_sick','prayer_candle','votive_candle','thurible','thurible_lit','altar_bread')
for ($i=0; $i -lt $items.Count; $i++) {
    $cell = $remaining.Width / 4.0
    $bitmap = New-Texture 16 16
    Copy-Region $remaining $bitmap @((($i%4)*$cell),([math]::Floor($i/4)*$cell),$cell,$cell) @(0,0,16,16)
    Save-Texture $bitmap "item/$($items[$i]).png"
}
$atlas.Dispose()
$remaining.Dispose()
if ($SpritesOnly) { return }
$skin = [System.Drawing.Bitmap]::FromFile((Join-Path $PSScriptRoot 'source/clergy-vestment-atlas.png'))
# Art-directed face crops packed into the documented Minecraft UV layout. Coordinates below
# are expressed against the 1280px preview and normalized to the original atlas size.
function Skin-Region($target, [double[]]$rect, [int[]]$dest, [switch]$Over) {
    $ratio = $skin.Width / 1280.0
    Copy-Region $skin $target @(($rect[0]*$ratio),($rect[1]*$ratio),($rect[2]*$ratio),($rect[3]*$ratio)) $dest -Over:$Over
}
# CubeListBuilder uses a box unfold: top/bottom above west/north/east/south.
# Normalize the existing cloth crop's near-opaque alpha before compositing ornaments;
# transparent presentation margins never become holes in a solid garment face.
function Armor-Face($target, [double[]]$cloth, [double[]]$art, [int[]]$dest) {
    Skin-Region $target $cloth $dest
    for ($y=$dest[1]; $y -lt $dest[1]+$dest[3]; $y++) {
        for ($x=$dest[0]; $x -lt $dest[0]+$dest[2]; $x++) {
            $pixel = $target.GetPixel($x,$y)
            $target.SetPixel($x,$y,[System.Drawing.Color]::FromArgb(255,$pixel.R,$pixel.G,$pixel.B))
        }
    }
    Skin-Region $target $art $dest -Over
}
function Armor-Cube($target, [int]$u, [int]$v, [int]$w, [int]$h, [int]$d,
                    [double[]]$cloth, [double[]]$front, [double[]]$back, [double[]]$sides) {
    Armor-Face $target $cloth $cloth @(($u+$d),$v,$w,$d)
    Armor-Face $target $cloth $cloth @(($u+$d+$w),$v,$w,$d)
    Armor-Face $target $cloth $sides @($u,($v+$d),$d,$h)
    Armor-Face $target $cloth $front @(($u+$d),($v+$d),$w,$h)
    Armor-Face $target $cloth $sides @(($u+$d+$w),($v+$d),$d,$h)
    Armor-Face $target $cloth $back @(($u+2*$d+$w),($v+$d),$w,$h)
}
function Garment([bool]$chasuble) {
    $t = New-Texture 64 32
    $front = if ($chasuble) { @(161,906,155,192) } else { @(784,268,155,180) }
    # Center the back cross on a texel column so its horizontal arms survive 8px sampling.
    $back = if ($chasuble) { @(489,934,98,132) } else { $front }
    $cloth = if ($chasuble) { @(285,985,25,65) } else { @(842,292,33,91) }
    $sleeve = if ($chasuble) { @(36,915,104,112) } else { @(651,277,105,104) }
    $trim = if ($chasuble) { @(285,1073,32,19) } else { @(835,420,40,20) }
    $hemFront = if ($chasuble) { @(161,1052,155,46) } else { @(784,400,155,40) }
    $hemBack = if ($chasuble) { $cloth } else { $hemFront }
    $length = if ($chasuble) { 5 } else { 8 }
    Armor-Cube $t 0 0 8 12 4 $cloth $front $back $cloth
    Armor-Cube $t 24 0 4 $length 4 $cloth $sleeve $sleeve $sleeve
    Armor-Cube $t 40 0 7 1 5 $cloth $trim $trim $trim
    Armor-Cube $t 0 16 10 4 6 $cloth $hemFront $hemBack $trim
    if ($chasuble) {
        Armor-Cube $t 32 16 8 12 1 $cloth $front $back $trim
        # Keep the cross at mid-back. The source illustration's curved cutout hem
        # belongs to its silhouette, so the lower UV rows use continuous cloth.
        Armor-Face $t $cloth $cloth @(16,12,8,4)
        Armor-Face $t $cloth $cloth @(42,25,8,4)
        Armor-Face $t $cloth @(194,1104,90,9) @(22,25,10,1)
    } else {
        Armor-Cube $t 40 7 4 1 4 $cloth @(651,343,105,27) @(651,343,105,27) @(651,343,105,27)
    }
    return $t
}
Save-Texture (Garment $false) 'models/armor/dalmatic_white_layer_1.png'
Save-Texture (Garment $true) 'models/armor/chasuble_white_layer_1.png'
$mitre = New-Texture 64 32
$mitreCloth = @(747,690,17,24)
$mitreGold = @(787,786,36,20)
Armor-Cube $mitre 0 0 8 2 8 $mitreCloth @(714,779,152,39) @(985,780,140,37) $mitreGold
# The four fronts are vertically contiguous crops of one crown, narrowing toward its
# point. Only the base contains the cross; the upper tiers continue the same cloth.
Armor-Cube $mitre 0 12 8 3 1 $mitreCloth @(741,729,106,55) @(1015,729,96,55) $mitreGold
Armor-Cube $mitre 18 12 6 2 1 $mitreCloth @(754,692,80,37) @(754,692,80,37) $mitreGold
Armor-Cube $mitre 32 12 4 1 1 $mitreCloth @(768,674,53,18) @(768,674,53,18) $mitreGold
Armor-Cube $mitre 42 12 2 1 1 $mitreCloth @(781,656,27,18) @(781,656,27,18) $mitreGold
Armor-Cube $mitre 40 0 2 7 1 $mitreCloth @(1139,754,38,105) @(1190,754,38,105) $mitreGold
Save-Texture $mitre 'models/armor/mitre_white_layer_1.png'
$npc = New-Texture 64 64
Skin-Region $npc @(107,119,94,88) @(8,8,8,8)
Skin-Region $npc @(15,110,81,94) @(0,8,8,8)
Skin-Region $npc @(211,111,87,95) @(16,8,8,8)
Skin-Region $npc @(319,110,82,91) @(24,8,8,8)
Skin-Region $npc @(110,18,83,83) @(8,0,8,8)
Skin-Region $npc @(211,22,73,72) @(16,0,8,8)
Skin-Region $npc @(243,222,112,223) @(20,20,8,12)
$dark = @(249,300,70,94)
foreach ($dest in @(@(16,20,4,12),@(28,20,4,12),@(32,20,8,12),@(20,16,8,4),@(28,16,8,4))) { Skin-Region $npc $dark $dest }
foreach ($dest in @(@(40,20,4,12),@(44,20,4,12),@(48,20,4,12),@(52,20,4,12),@(32,52,4,12),@(36,52,4,12),@(40,52,4,12),@(44,52,4,12))) { Skin-Region $npc @(41,268,79,132) $dest }
foreach ($dest in @(@(44,16,4,4),@(48,16,4,4),@(36,48,4,4),@(40,48,4,4))) { Skin-Region $npc $dark $dest }
foreach ($dest in @(@(0,20,4,12),@(4,20,4,12),@(8,20,4,12),@(12,20,4,12),@(16,52,4,12),@(20,52,4,12),@(24,52,4,12),@(28,52,4,12))) { Skin-Region $npc @(249,467,88,130) $dest }
foreach ($dest in @(@(4,16,4,4),@(8,16,4,4),@(20,48,4,4),@(24,48,4,4))) { Skin-Region $npc $dark $dest }
Save-Texture $npc 'entity/clergy_npc.png'
$skin.Dispose()
