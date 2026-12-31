param([int]$X, [int]$Y, [string]$Name, [Parameter(Mandatory)][string]$Dir, [switch]$Direct, [switch]$Opened)
# One card: open its info dialog from the collection grid, capture every page of every tab, close it,
# and close the card's menu. Coordinates are those of the captured image (620x1028, Google Play Games sidebar shown).
# -Dir: the shots go to <Dir>\shots\<Name>_<tab n/e/h>_p<page>.png.
# -Direct: the card is not owned, so tapping it opens the dialog without a menu.
# -Opened: the info dialog is already open.
$ErrorActionPreference = "Stop"
$s = $PSScriptRoot
$OutDir = Join-Path $Dir "shots"
New-Item -ItemType Directory -Force $OutDir | Out-Null
$p = (Get-Process crosvm | Where-Object { $_.MainWindowTitle -match 'Clash Royale' }).Id
Add-Type -AssemblyName System.Drawing

function Shot([string]$f) {
    powershell -NoProfile -ExecutionPolicy Bypass -File "$s\capture.ps1" -ProcessId $p -OutFile $f | Out-Null
    return [System.Drawing.Bitmap]::FromFile($f)
}
function Click([int]$cx, [int]$cy) { powershell -NoProfile -ExecutionPolicy Bypass -File "$s\click.ps1" -X $cx -Y $cy | Out-Null }
function Drag([int]$x1, [int]$y1, [int]$x2, [int]$y2) { powershell -NoProfile -ExecutionPolicy Bypass -File "$s\click.ps1" -X $x1 -Y $y1 -ToX $x2 -ToY $y2 | Out-Null }
function IsBlue($c) { return ($c.B -gt 190 -and $c.R -lt 130 -and $c.G -gt 130 -and $c.G -lt 200) }
function IsYellow($c) { return ($c.R -gt 200 -and $c.G -gt 140 -and $c.G -lt 222 -and $c.B -lt 90) }
function IsRed($c) { return ($c.R -gt 200 -and $c.G -lt 160 -and $c.B -lt 160) }
function IsPurple($c) { return ($c.R -ge 50 -and $c.R -le 130 -and $c.G -lt 45 -and $c.B -gt 130) }
function IsOrange($c) { return ($c.R -gt 170 -and $c.G -ge 80 -and $c.G -le 140 -and $c.B -lt 50) }
function IsDot($c) { return ($c.R -gt 230 -and $c.G -gt 160 -and $c.G -lt 215 -and $c.B -lt 50) }

function FindMenu($bmp) {
    $cls = @{}
    for ($yy = [math]::Max(110, $Y - 150); $yy -lt 930; $yy++) {
        $cls[$yy] = "."
        foreach ($dx in @(-60, -52, -45, -38)) {
            $c = $bmp.GetPixel($X + $dx, $yy)
            if ((IsBlue $c) -or ($c.G -gt 200 -and $c.R -lt 150 -and $c.B -lt 150)) { $cls[$yy] = "b"; break }
            elseif ((IsYellow $c) -or ($c.R -ge 180 -and $c.R -le 215 -and $c.R -eq $c.G -and $c.G -eq $c.B)) { $cls[$yy] = "y"; break }
        }
    }
    $rt = New-Object System.Collections.Generic.List[string]; $rs = New-Object System.Collections.Generic.List[int]; $re = New-Object System.Collections.Generic.List[int]
    for ($yy = [math]::Max(110, $Y - 150); $yy -lt 930; $yy++) {
        if ($rt.Count -eq 0 -or $rt[$rt.Count - 1] -ne $cls[$yy]) { $rt.Add($cls[$yy]); $rs.Add($yy); $re.Add($yy) } else { $re[$re.Count - 1] = $yy }
    }
    for ($i = 0; $i -lt $rt.Count; $i++) {
        if ($rt[$i] -ne "b" -or ($re[$i] - $rs[$i]) -lt 15) { continue }
        for ($j = $i + 1; $j -lt $rt.Count; $j++) {
            if ($rs[$j] - $re[$i] -gt 45) { break }
            if ($rt[$j] -eq "y" -and ($re[$j] - $rs[$j]) -ge 15) { return [int](($rs[$i] + $re[$i]) / 2) }
        }
    }
    return -1
}
$script:closeX = 566
function RedRun($b, [int]$yy) {
    $n = 0; $sum = 0
    for ($xx = 530; $xx -le 605; $xx++) { $c = $b.GetPixel($xx, $yy); if ($c.R -gt 200 -and $c.G -lt 90 -and $c.B -lt 90) { $n++; $sum += $xx } }
    if ($n -ge 8) { $script:closeX = [int]($sum / $n); return $true }
    return $false
}
function StateOf($b) {
    foreach ($yy in @(78, 87, 92)) { if (RedRun $b $yy) { return "tall" } }
    foreach ($yy in @(314, 323, 330)) { if (RedRun $b $yy) { return "short" } }
    return "none"
}
function State([string]$f, [int]$tries = 4) {
    for ($t = 0; $t -lt $tries; $t++) {
        $b = Shot $f; $st = StateOf $b; $b.Dispose()
        if ($st -ne "none") { return $st }
        Start-Sleep -Milliseconds 1500
    }
    return "none"
}
function AnyIn($b, $x0, $x1, $test) {
    for ($yy = 968; $yy -le 996; $yy += 2) { for ($xx = $x0; $xx -le $x1; $xx++) { if (& $test ($b.GetPixel($xx, $yy))) { return $true } } }
    return $false
}
function Tabs($b) {
    if ((AnyIn $b 316 356 ${function:IsPurple}) -and (AnyIn $b 466 506 ${function:IsOrange})) { return @(@{x=188;t='n'}, @{x=336;t='e'}, @{x=486;t='h'}) }
    if (AnyIn $b 396 436 ${function:IsPurple}) { return @(@{x=259;t='n'}, @{x=416;t='e'}) }
    if (AnyIn $b 396 436 ${function:IsOrange}) { return @(@{x=259;t='n'}, @{x=416;t='h'}) }
    return @()
}
function DotX($b) {
    $sum = 0; $n = 0
    for ($yy = 800; $yy -le 845; $yy++) { for ($xx = 200; $xx -le 480; $xx += 1) { if (IsDot ($b.GetPixel($xx, $yy))) { $sum += $xx; $n++ } } }
    if ($n -lt 10) { return -1 }
    return [int]($sum / $n)
}

$infoY = -1
if ($Opened) {
} elseif ($Direct) {
    Click $X $Y
    Start-Sleep -Milliseconds 2800
} else {
    $bmp = Shot "$OutDir\${Name}_before.png"; $already = FindMenu $bmp; $bmp.Dispose()
    if ($already -lt 0) { Click $X $Y; Start-Sleep -Milliseconds 1300 }
    for ($try = 0; $try -lt 3; $try++) {
        $bmp = Shot "$OutDir\${Name}_menu.png"; $infoY = FindMenu $bmp; $bmp.Dispose()
        if ($infoY -ge 0) { break }
        Start-Sleep -Milliseconds 1500
    }
    if ($infoY -lt 0) { Write-Output "NO_MENU"; exit 1 }
    Click $X $infoY
    Start-Sleep -Milliseconds 2800
}
$st = State "$OutDir\${Name}_opened.png"
if ($st -eq "none") { Write-Output "NOT_OPEN infoY=$infoY"; exit 1 }
$b = [System.Drawing.Bitmap]::FromFile("$OutDir\${Name}_opened.png"); $tabs = @(Tabs $b); $b.Dispose()
if ($tabs.Count -eq 0) { $tabs = @(@{x=-1;t='n'}) }
$log = @()
foreach ($tab in $tabs) {
    if ($tab.x -ge 0) {
        Click $tab.x 982
        Start-Sleep -Milliseconds 2800
    }
    $st = State "$OutDir\${Name}_$($tab.t)_tab.png"
    if ($st -eq "none") { Write-Output "LOST_DIALOG tab=$($tab.t)"; exit 1 }
    for ($i = 0; $i -lt 4; $i++) { Drag 160 660 520 660; Start-Sleep -Milliseconds 900 }
    Start-Sleep -Milliseconds 800
    $page = 1; $prev = -99
    while ($page -le 7) {
        $f = "$OutDir\${Name}_$($tab.t)_p$page.png"
        $b = Shot $f; $st = StateOf $b; $dx = DotX $b; $b.Dispose()
        if ($st -eq "none") { Start-Sleep -Milliseconds 1500; $b = Shot $f; $st = StateOf $b; $dx = DotX $b; $b.Dispose() }
        if ($st -eq "none") { Write-Output "LOST_DIALOG tab=$($tab.t) page=$page"; exit 1 }
        if ($page -gt 1 -and $dx -eq $prev) { Remove-Item $f; break }
        $prev = $dx
        $log += "$($tab.t)p$page dot=$dx $st"
        Drag 520 660 160 660
        Start-Sleep -Milliseconds 1500
        $page++
    }
}
$closeY = if ($st -eq "tall") { 87 } else { 323 }
Click $script:closeX $closeY
Start-Sleep -Milliseconds 1500
$b = Shot "$OutDir\${Name}_closed.png"; $still = StateOf $b; $b.Dispose()
if ($still -ne "none") { Write-Output "STILL_OPEN"; exit 1 }
if (-not $Direct -and -not $Opened) { Click $X ($infoY - 123); Start-Sleep -Milliseconds 1200 }
Write-Output ("DONE infoY=$infoY " + ($log -join "; "))
