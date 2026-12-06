$BackendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$PidsFile = Join-Path $BackendDir ".local-pids.json"

if (Test-Path $PidsFile) {
    $entries = Get-Content $PidsFile | ConvertFrom-Json
    foreach ($entry in $entries) {
        try {
            $proc = Get-Process -Id $entry.Pid -ErrorAction SilentlyContinue
            if ($proc) {
                Stop-Process -Id $entry.Pid -Force
                Write-Host "Detenido $($entry.Name) (PID $($entry.Pid))" -ForegroundColor Gray
            }
        } catch {}
    }
    Remove-Item $PidsFile -Force -ErrorAction SilentlyContinue
}
