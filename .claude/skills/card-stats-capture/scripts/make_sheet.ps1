param([string]$Names, [string]$OutPrefix, [Parameter(Mandatory)][string]$Dir)
# Names: "Little_Prince;Skeleton_King". Picks the stat pages of every tab (3 pages -> p2, 5 pages -> p3,p4),
# crops the title band and the stat box, and puts 6 of them (2 columns x 3 rows) on each sheet,
# <Dir>\sheets\<OutPrefix>_<n>.png.
Add-Type -AssemblyName System.Drawing
$ShotDir = Join-Path $Dir "shots"
$sheetDir = (New-Item -ItemType Directory -Force (Join-Path $Dir "sheets")).FullName
$items = @()
foreach ($n in $Names.Split(';')) {
    foreach ($t in @('n', 'e', 'h')) {
        $pages = @(Get-ChildItem "$ShotDir\${n}_${t}_p*.png" -ErrorAction SilentlyContinue | Where-Object { $_.Name -match '_p\d+\.png$' })
        if ($pages.Count -eq 0) { continue }
        $want = if ($pages.Count -ge 5) { @(3, 4) } elseif ($pages.Count -eq 3) { @(2) } else { 2..$pages.Count }
        foreach ($w in $want) { $f = "$ShotDir\${n}_${t}_p$w.png"; if (Test-Path $f) { $items += $f } }
    }
}
$W = 480; $H = 18 + 70 + 265
$k = 0; $sheet = 1
while ($k -lt $items.Count) {
    $bmp = New-Object System.Drawing.Bitmap ($W * 2), ($H * 3)
    $g = [System.Drawing.Graphics]::FromImage($bmp); $g.Clear([System.Drawing.Color]::Black)
    $font = New-Object System.Drawing.Font "Arial", 10
    for ($i = 0; $i -lt 6 -and $k -lt $items.Count; $i++, $k++) {
        $src = [System.Drawing.Bitmap]::FromFile($items[$k])
        $c = $src.GetPixel(590, 87); $tall = ($c.R -gt 200 -and $c.G -lt 90)
        if (-not $tall) { $c2 = $src.GetPixel(566, 70); $tall = ($c2.R -gt 200 -and $c2.G -lt 90) }
        $ty = if ($tall) { 92 } else { 328 }
        $ox = ($i % 2) * $W; $oy = [math]::Floor($i / 2) * $H
        $g.DrawString([IO.Path]::GetFileNameWithoutExtension($items[$k]), $font, [System.Drawing.Brushes]::Yellow, $ox + 2, $oy + 2)
        $g.DrawImage($src, (New-Object System.Drawing.Rectangle ($ox), ($oy + 18), $W, 70), (New-Object System.Drawing.Rectangle 105, $ty, $W, 70), [System.Drawing.GraphicsUnit]::Pixel)
        $g.DrawImage($src, (New-Object System.Drawing.Rectangle ($ox), ($oy + 88), $W, 265), (New-Object System.Drawing.Rectangle 105, 538, $W, 265), [System.Drawing.GraphicsUnit]::Pixel)
        $src.Dispose()
    }
    $out = "$sheetDir\${OutPrefix}_$sheet.png"; $bmp.Save($out); $g.Dispose(); $bmp.Dispose()
    Write-Output $out
    $sheet++
}
