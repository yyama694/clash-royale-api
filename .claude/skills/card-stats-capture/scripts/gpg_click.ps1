param([int]$X, [int]$Y)
# Clicks inside the Google Play Games launcher window (process "client") without moving the real cursor.
Add-Type @"
using System;
using System.Text;
using System.Runtime.InteropServices;
public static class G {
  public delegate bool EnumProc(IntPtr h, IntPtr l);
  [StructLayout(LayoutKind.Sequential)] public struct POINT { public int X, Y; }
  [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
  [DllImport("user32.dll")] public static extern bool ClientToScreen(IntPtr h, ref POINT p);
  [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
  [DllImport("user32.dll")] public static extern bool EnumChildWindows(IntPtr p, EnumProc f, IntPtr l);
  [DllImport("user32.dll")] public static extern int GetClassName(IntPtr h, StringBuilder s, int n);
  public static IntPtr Find(IntPtr p, string cls) {
    IntPtr found = IntPtr.Zero;
    EnumChildWindows(p, (h, x) => { var s = new StringBuilder(256); GetClassName(h, s, 256); if (s.ToString().StartsWith(cls)) { found = h; return false; } return true; }, IntPtr.Zero);
    return found;
  }
}
"@
[G]::SetProcessDPIAware() | Out-Null
$procs = @(Get-Process -Name client | Where-Object { $_.MainWindowHandle -ne [IntPtr]::Zero })
if ($procs.Count -eq 0) { throw "Google Play Games window not found" }
[IntPtr]$main = $procs[0].MainWindowHandle
[IntPtr]$h = [G]::Find($main, 'Chrome_RenderWidgetHostHWND')
if ($h -eq [IntPtr]::Zero) { $h = [G]::Find($main, 'Chrome_WidgetWin') }
if ($h -eq [IntPtr]::Zero) { $h = $main }
$a = New-Object G+POINT; [G]::ClientToScreen($main, [ref]$a) | Out-Null
$b = New-Object G+POINT; [G]::ClientToScreen($h, [ref]$b) | Out-Null
$x = $X - ($b.X - $a.X); $y = $Y - ($b.Y - $a.Y)
$lp = [IntPtr]((($y) -shl 16) -bor ($x -band 0xFFFF))
[G]::PostMessage($h, 0x0200, [IntPtr]0, $lp) | Out-Null
[G]::PostMessage($h, 0x0201, [IntPtr]1, $lp) | Out-Null
Start-Sleep -Milliseconds 80
[G]::PostMessage($h, 0x0202, [IntPtr]0, $lp) | Out-Null
"posted gpg click ($X,$Y) -> hwnd $h child ($x,$y)"
