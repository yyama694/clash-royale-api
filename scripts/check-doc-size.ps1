<#
.SYNOPSIS
    文書が上限の字数を超えていたら知らせる(Claude CodeのSessionStartフックから呼ぶ)。

.DESCRIPTION
    上限は CLAUDE.md の「ドキュメント」の表から読む。問題が無ければ何も出さない。
    整理するたびに書き足しで元の量に戻ったので、決まりだけでなく自動でも確かめる(2026-12-31)。
#>
param([string]$Root = (Split-Path $PSScriptRoot))

# Windows PowerShell 5.1 の標準出力はCP932なので、Claude CodeがUTF-8で読めるようにする。
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$Root = (Resolve-Path $Root).Path.TrimEnd('\')
$over = @()
$unread = @()
$rows = 0
foreach ($line in [IO.File]::ReadAllLines("$Root\CLAUDE.md")) {
    if ($line -notmatch '^\|([^|]*`[^|]*)\|[^|]*\|([^|]*\d[^|]*)\|\s*$') { continue }
    $rows++
    $nameCell, $limitCell = $Matches[1], $Matches[2]
    $names = @([regex]::Matches($nameCell, '`([^`]+)`') | ForEach-Object { $_.Groups[1].Value })
    $limits = @([regex]::Matches($limitCell, '\d[\d,]*') | ForEach-Object { [int]($_.Value -replace ',') })
    if ($limits.Count -ne 1 -and $limits.Count -ne $names.Count) { $unread += $nameCell.Trim(); continue }
    for ($i = 0; $i -lt $names.Count; $i++) {
        $limit = if ($limits.Count -eq 1) { $limits[0] } else { $limits[$i] }
        $files = @(Get-ChildItem -Path (Join-Path $Root $names[$i]) -File -ErrorAction SilentlyContinue)
        if ($files.Count -eq 0) { $unread += $names[$i] }
        foreach ($file in $files) {
            $length = [IO.File]::ReadAllText($file.FullName).Length
            if ($length -gt $limit) { $over += '{0} {1:N0}字(上限{2:N0})' -f $file.FullName.Substring($Root.Length + 1), $length, $limit }
        }
    }
}

$problems = @()
if ($over) { $problems += "上限の字数を超えています: $($over -join '、')" }
if ($rows -eq 0) { $problems += '上限の表が見つからず、確かめられません' }
if ($unread) { $problems += "上限の表と合わず、確かめられません: $($unread -join '、')" }

if ($problems) {
    $message = "⚠ 文書の量: $($problems -join '。')。決まりは CLAUDE.md の「ドキュメント」。"
    @{
        systemMessage      = $message
        hookSpecificOutput = @{ hookEventName = 'SessionStart'; additionalContext = "$message ユーザーに伝え、文書に書き足す前に、古いもの・済んだものを消すこと。" }
    } | ConvertTo-Json -Compress
}
