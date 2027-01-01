[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | ? { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $t) { $m = $asTask.MakeGenericMethod($t); $task = $m.Invoke($null, @($op)); if (!$task.Wait(4000)) { throw 'Timeout' }; $task.Result }
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
Add-Type -AssemblyName System.Drawing
function Cover($properties) {
  if (!$properties.Thumbnail) { return '' }
  $stream = $reader = $image = $bitmap = $output = $null
  try {
    $stream = Await ($properties.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime])
    if ($stream.Size -gt 8388608) { return '' }
    $reader = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)
    $image = [System.Drawing.Image]::FromStream($reader)
    $bitmap = [System.Drawing.Bitmap]::new($image,64,64)
    $output = [System.IO.MemoryStream]::new()
    $bitmap.Save($output,[System.Drawing.Imaging.ImageFormat]::Png)
    return [Convert]::ToBase64String($output.ToArray())
  } catch { return '' }
  finally {
    foreach ($resource in @($output,$bitmap,$image,$reader,$stream)) {
      if ($resource -is [IDisposable]) { $resource.Dispose() }
    }
  }
}
$last = ''
$commands = [System.IO.StreamReader]::new([Console]::OpenStandardInput())
$inputTask = $commands.ReadLineAsync()
while ($true) {
  try {
    $s = $mgr.GetCurrentSession()
    if ($mode -ne 2) {
      $spotify = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
      if ($mode -eq 1 -or ($spotify -and $spotify.GetPlaybackInfo().PlaybackStatus -eq 'Playing')) { $s = $spotify }
    }
    if ($inputTask -and $inputTask.IsCompleted) {
      $button = $inputTask.Result
      $inputTask = $null
      if ($null -ne $button) {
        $inputTask = $commands.ReadLineAsync()
        if ($s) {
          switch ($button) {
            '0' { [void](Await ($s.TrySkipPreviousAsync()) ([bool])) }
            '1' { [void](Await ($s.TryTogglePlayPauseAsync()) ([bool])) }
            '2' { [void](Await ($s.TrySkipNextAsync()) ([bool])) }
          }
        }
      }
    }
    if (!$s) { throw 'No session' }
    $p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
    $i = $s.GetPlaybackInfo()
    $t = $s.GetTimelineProperties()
    $title = $p.Title -replace '[|\r\n]',' '
    $artist = $p.Artist -replace '[|\r\n]',' '
    $key = $title + '|' + $artist
    $art = '-'
    if ($key -cne $last) { $art = Cover $p }
    $last = $key
    $position = $t.Position.TotalMilliseconds
    if ($i.PlaybackStatus -eq 'Playing') {
      $delta = ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds
      if ($delta -gt 0 -and $delta -lt 86400000) { $position += $delta }
    }
    [Console]::WriteLine($key + '|' + $i.PlaybackStatus + '|' + [int]$position + '|' + [int]$t.EndTime.TotalMilliseconds + '|' + $art)
  } catch {
    $last = ''
    [Console]::WriteLine('||None|0|0|')
  }
  Start-Sleep -Milliseconds 900
}
