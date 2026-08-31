Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

Add-Type @"
using System;
using System.Runtime.InteropServices;
public class Win32 {
    [DllImport("user32.dll")]
    public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
    [DllImport("user32.dll")]
    public static extern bool SetForegroundWindow(IntPtr hWnd);
    [DllImport("user32.dll")]
    public static extern bool GetWindowRect(IntPtr hWnd, out RECT rect);
    [DllImport("user32.dll")]
    public static extern IntPtr FindWindow(string lpClassName, string lpWindowName);
    [DllImport("user32.dll")]
    public static extern bool EnumWindows(EnumWindowsProc enumProc, IntPtr lParam);
    [DllImport("user32.dll")]
    public static extern int GetWindowText(IntPtr hWnd, System.Text.StringBuilder text, int count);
    [DllImport("user32.dll")]
    public static extern bool IsWindowVisible(IntPtr hWnd);
    [DllImport("user32.dll")]
    public static extern bool PrintWindow(IntPtr hwnd, IntPtr hdcBlt, int nFlags);
    public delegate bool EnumWindowsProc(IntPtr hWnd, IntPtr lParam);
}
[StructLayout(LayoutKind.Sequential)]
public struct RECT {
    public int Left, Top, Right, Bottom;
}
"@

function Save-DesktopScreenshot {
    param([string]$outputPath)
    $screen = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
    $bitmap = New-Object System.Drawing.Bitmap($screen.Width, $screen.Height)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.CopyFromScreen($screen.Location, [System.Drawing.Point]::Empty, $screen.Size)
    $graphics.Dispose()
    $bitmap.Save($outputPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
    Write-Host "Screenshot saved: $outputPath"
}

function Find-JavaWindows {
    $windows = @()
    $callback = [Win32+EnumWindowsProc] {
        param([IntPtr]$hWnd, [IntPtr]$lParam)
        if ([Win32]::IsWindowVisible($hWnd)) {
            $sb = New-Object System.Text.StringBuilder(256)
            [Win32]::GetWindowText($hWnd, $sb, 256) | Out-Null
            $title = $sb.ToString()
            if ($title -like "*Merge Manor*" -or $title -like "*merge*manor*") {
                $script:windows += @{Handle=$hWnd; Title=$title}
            }
        }
        return $true
    }
    [Win32]::EnumWindows($callback, [IntPtr]::Zero) | Out-Null
    return $windows
}

# Wait for game window to appear
Write-Host "Waiting for Merge Manor window..."
$maxWait = 20
$found = $false
for ($i = 0; $i -lt $maxWait; $i++) {
    $wins = Find-JavaWindows
    if ($wins.Count -gt 0) {
        Write-Host "Found window: $($wins[0].Title)"
        $found = $true
        break
    }
    Start-Sleep 1
}

if (-not $found) {
    Write-Host "WARNING: No Merge Manor window found, taking full screen shot anyway"
    Save-DesktopScreenshot "C:\Users\DELL\Merge Manor\capstone_evidence\screen_raw.png"
} else {
    # Bring window to front
    [Win32]::ShowWindow($wins[0].Handle, 9)  # SW_RESTORE
    [Win32]::SetForegroundWindow($wins[0].Handle)
    Start-Sleep 2
    Save-DesktopScreenshot "C:\Users\DELL\Merge Manor\capstone_evidence\screen_raw.png"
}

Write-Host "DONE"
