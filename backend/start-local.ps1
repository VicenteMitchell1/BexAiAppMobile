param(
    [switch]$Rebuild,
    [ValidateSet("local", "postgres")]
    [string]$Profile = "local"
)

$ErrorActionPreference = "Stop"
$BackendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$LogsDir = Join-Path $BackendDir "logs"
$PidsFile = Join-Path $BackendDir ".local-pids.json"

New-Item -ItemType Directory -Force -Path $LogsDir | Out-Null

function Resolve-JavaExe {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
        return (Join-Path $env:JAVA_HOME "bin\java.exe")
    }
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $candidate = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match "21" } |
        Select-Object -First 1
    if ($candidate -and (Test-Path (Join-Path $candidate.FullName "bin\java.exe"))) {
        return (Join-Path $candidate.FullName "bin\java.exe")
    }
    throw "No se encontro Java 21. Configura JAVA_HOME o instala JDK 21."
}

function Resolve-MvnCmd {
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $wrapperMvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($wrapperMvn) { return $wrapperMvn.FullName }
    throw "No se encontro Maven (mvn)."
}

$JavaExe = Resolve-JavaExe
$JavaHomeDir = Split-Path (Split-Path $JavaExe -Parent) -Parent
$env:JAVA_HOME = $JavaHomeDir

$services = @(
    @{ Name = "catalogo-service"; Port = 8081; Jar = "catalogo-service\target\catalogo-service-1.0.0.jar" },
    @{ Name = "alertas-service"; Port = 8083; Jar = "alertas-service\target\alertas-service-1.0.0.jar" },
    @{ Name = "movimientos-service"; Port = 8082; Jar = "movimientos-service\target\movimientos-service-1.0.0.jar" },
    @{ Name = "api-gateway"; Port = 8080; Jar = "api-gateway\target\api-gateway-1.0.0.jar" }
)

$needsBuild = $Rebuild -or ($services | Where-Object { -not (Test-Path (Join-Path $BackendDir $_.Jar)) }).Count -gt 0
if ($needsBuild) {
    $MvnCmd = Resolve-MvnCmd
    Write-Host "Compilando microservicios BexAI..." -ForegroundColor Cyan
    Push-Location $BackendDir
    & $MvnCmd -DskipTests package
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Error compilando microservicios" }
    Pop-Location
}

if (Test-Path $PidsFile) {
    & (Join-Path $BackendDir "stop-local.ps1")
}

$pids = @()
foreach ($svc in $services) {
    $jarPath = Join-Path $BackendDir $svc.Jar
    $outLog = Join-Path $LogsDir "$($svc.Name).out.log"
    $errLog = Join-Path $LogsDir "$($svc.Name).err.log"
    $args = @("-jar", $jarPath)
    if ($svc.Name -ne "api-gateway") {
        $args += "--spring.profiles.active=$Profile"
    }

    Write-Host "Iniciando $($svc.Name) en puerto $($svc.Port)..." -ForegroundColor Yellow
    $proc = Start-Process -FilePath $JavaExe -ArgumentList $args -WorkingDirectory $BackendDir `
        -RedirectStandardOutput $outLog -RedirectStandardError $errLog -PassThru -WindowStyle Hidden

    $pids += @{ Name = $svc.Name; Pid = $proc.Id; Port = $svc.Port }
}

$pids | ConvertTo-Json | Set-Content $PidsFile

Write-Host "Esperando a que los microservicios respondan..." -ForegroundColor Cyan
$gatewayReady = $false
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 2
    try {
        $resp = Invoke-RestMethod -Uri "http://localhost:8080/api/health" -TimeoutSec 2
        if ($resp.status -eq "UP") {
            $gatewayReady = $true
            break
        }
    } catch {}
}

$lanIp = (Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object {
        $_.IPAddress -notlike "127.*" -and
        $_.IPAddress -notlike "169.254.*" -and
        $_.InterfaceAlias -notmatch "VirtualBox|vEthernet|WSL|Loopback"
    } |
    Select-Object -First 1).IPAddress

Write-Host ""
if ($gatewayReady) {
    Write-Host "Todos los microservicios BexAI estan ACTIVOS." -ForegroundColor Green
} else {
    Write-Host "Los procesos fueron iniciados; revisa logs en $LogsDir si alguno aun arranca." -ForegroundColor Yellow
}
Write-Host "  Gateway Local PC : http://localhost:8080/api/health"
Write-Host "  Emulador Android : http://10.0.2.2:8080/api/"
if ($lanIp) {
    Write-Host "  Celular Wi-Fi LAN: http://$lanIp`:8080/api/"
}
