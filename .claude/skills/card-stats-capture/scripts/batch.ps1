param([string]$Cards, [Parameter(Mandatory)][string]$Dir)
# "x:y:name;x:y:name" -> card_shots.ps1 for each; keeps going after a failure and prints one line per card.
foreach ($c in $Cards.Split(';')) {
    $x, $y, $n = $c.Split(':')
    $r = & "$PSScriptRoot\card_shots.ps1" -X ([int]$x) -Y ([int]$y) -Name $n -Dir $Dir 2>&1
    Write-Output "$n : $($r -join ' ')"
    if (($r -join ' ') -match 'NOT_OPEN|LOST_DIALOG|STILL_OPEN') { Write-Output "STOP: dialog state unknown"; break }
}
