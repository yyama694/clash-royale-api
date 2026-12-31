param([string]$Cards, [string]$OutFile)
# Taps each card ("x:y;x:y"), crops the card with the name the game shows on it, taps again to close the menu,
# and puts the crops side by side in one image. Does not open the info dialog or touch the menu buttons.
Add-Type -AssemblyName System.Drawing
$s = $PSScriptRoot
$p = (Get-Process crosvm | Where-Object { $_.MainWindowTitle -match 'Clash Royale' }).Id
$tmp = "$env:TEMP\peek_tmp.png"
$list = $Cards.Split(';')
$out = New-Object System.Drawing.Bitmap (170 * $list.Count), 120
$g = [System.Drawing.Graphics]::FromImage($out)
$i = 0
foreach ($c in $list) {
    $x, $y = $c.Split(':') | ForEach-Object { [int]$_ }
    powershell -NoProfile -ExecutionPolicy Bypass -File "$s\click.ps1" -X $x -Y $y | Out-Null
    Start-Sleep -Milliseconds 1300
    powershell -NoProfile -ExecutionPolicy Bypass -File "$s\capture.ps1" -ProcessId $p -OutFile $tmp | Out-Null
    $b = [System.Drawing.Bitmap]::FromFile($tmp)
    # the grid can shift a little to fit the menu; take a tall band around the card and let the reader find the name
    $g.DrawImage($b, (New-Object System.Drawing.Rectangle (170 * $i), 0, 170, 120), (New-Object System.Drawing.Rectangle ($x - 85), ($y - 40), 170, 120), [System.Drawing.GraphicsUnit]::Pixel)
    $b.Dispose()
    powershell -NoProfile -ExecutionPolicy Bypass -File "$s\click.ps1" -X $x -Y ($y - 20) | Out-Null
    Start-Sleep -Milliseconds 1000
    $i++
}
$out.Save($OutFile); $g.Dispose(); $out.Dispose()
Write-Output $OutFile
