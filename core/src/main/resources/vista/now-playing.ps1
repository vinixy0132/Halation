# Vista Client: prints what is playing on this computer, once a second, for the music element of the HUD.
# It reads the same list that Windows shows next to the volume slider. It changes nothing and sends nothing anywhere.
param([Parameter(Mandatory)] [int] $Game)
$ErrorActionPreference = 'Stop'
# Windows does not say when nobody reads the lines any more, so a crashed game is noticed by looking at the game.
$owner = [Diagnostics.Process]::GetProcessById($Game)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]

$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
} | Select-Object -First 1

function Wait-Result($operation, [Type] $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
    if (-not $task.Wait(3000)) { throw 'No answer' }
    $task.Result
}

function Encode([string] $text) {
    [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($text))
}

# The picture as a small PNG, and its width in percent of its height.
function Read-Cover($reference) {
    $opened = Wait-Result ($reference.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
    $stream = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($opened)
    $image = [System.Drawing.Image]::FromStream($stream)
    $side = [Math]::Min($image.Width, $image.Height)
    $small = New-Object System.Drawing.Bitmap 128, 128
    $graphics = [System.Drawing.Graphics]::FromImage($small)
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $from = New-Object System.Drawing.Rectangle ([int](($image.Width - $side) / 2)), ([int](($image.Height - $side) / 2)), $side, $side
    $to = New-Object System.Drawing.Rectangle 0, 0, 128, 128
    $graphics.DrawImage($image, $to, $from, [System.Drawing.GraphicsUnit]::Pixel)
    $out = New-Object System.IO.MemoryStream
    $small.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
    $shape = [int](100 * $image.Width / $image.Height)
    $graphics.Dispose(); $small.Dispose(); $image.Dispose(); $stream.Dispose()
    @($shape, [Convert]::ToBase64String($out.ToArray()))
}

$type = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
$manager = Wait-Result ($type::RequestAsync()) $type
$properties = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]
$browsers = 'chrome', 'msedge', 'firefox', 'brave', 'opera', 'vivaldi', 'zen', 'librewolf', 'chromium', 'arc'
$covers = @{}

while (-not $owner.HasExited) {
    $windows = $null
    $sessions = @($manager.GetSessions())
    if ($sessions.Count -eq 0) { $sessions = @($manager.GetCurrentSession()) }
    foreach ($session in $sessions) {
        if ($null -eq $session) { continue }
        try {
            $app = $session.SourceAppUserModelId
            $song = Wait-Result ($session.TryGetMediaPropertiesAsync()) $properties
            $playing = [int] $session.GetPlaybackInfo().PlaybackStatus -eq 4
            $time = $session.GetTimelineProperties()
            $position = $time.Position.TotalMilliseconds
            if ($playing -and $time.LastUpdatedTime.Year -gt 2000) {
                $position += ([DateTimeOffset]::Now - $time.LastUpdatedTime).TotalMilliseconds
            }
            if ($null -eq $windows) {
                $windows = (Get-Process -Name $browsers -ErrorAction SilentlyContinue |
                    Where-Object { $_.MainWindowTitle } | ForEach-Object { $_.MainWindowTitle }) -join "`n"
            }
            # Some programs report the picture a moment after the title, so it is asked for a few times.
            $key = "$($song.Title)|$($song.Artist)"
            if (-not $covers[$app] -or $covers[$app].Key -ne $key) {
                $covers[$app] = @{ Key = $key; Tries = 0; Shape = 0 }
            }
            $cover = $covers[$app]
            $picture = ''
            if ($cover.Tries -lt 4 -and $song.Thumbnail) {
                $cover.Tries++
                try {
                    $read = Read-Cover $song.Thumbnail
                    $cover.Shape = $read[0]
                    $picture = $read[1]
                    if ($cover.Tries -ge 2) { $cover.Tries = 4 }
                } catch { }
            }
            $fields = $app, [int] $playing, [long] $position, [long] $time.EndTime.TotalMilliseconds,
                (Encode $song.Title), (Encode $song.Artist), (Encode $windows), $cover.Shape, $picture
            [Console]::Out.WriteLine($fields -join "`t")
        } catch [System.IO.IOException] {
            exit
        } catch { }
    }
    [Console]::Out.WriteLine('.')
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 1000
}
