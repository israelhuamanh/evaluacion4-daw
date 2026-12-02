# ============================================================================
# Script de inicio secuencial en Windows (PowerShell)
# Proyecto: Sistema de Gestion de Mantenimiento de Equipos - Evaluacion N.º 03
# ============================================================================
$ErrorActionPreference = "Stop"
$rootDir = Split-Path -Parent $PSScriptRoot

Write-Host "=== 1. Verificando que los JARs esten compilados ===" -ForegroundColor Cyan
$services = @(
    @{ Name = "eureka-server"; Port = 8761 },
    @{ Name = "cliente-service"; Port = 8081 },
    @{ Name = "equipo-service"; Port = 8082 },
    @{ Name = "orden-servicio-service"; Port = 8083 },
    @{ Name = "api-gateway"; Port = 8080 }
)

foreach ($svc in $services) {
    $jarPath = Join-Path $rootDir "$($svc.Name)\target\$($svc.Name)-0.0.1-SNAPSHOT.jar"
    if (-not (Test-Path $jarPath)) {
        Write-Host "Compilando $($svc.Name)..." -ForegroundColor Yellow
        Push-Location (Join-Path $rootDir $svc.Name)
        mvn clean package -DskipTests
        Pop-Location
    }
}

Write-Host "=== 2. Iniciando servicios en ventanas separadas ===" -ForegroundColor Cyan
foreach ($svc in $services) {
    $jarPath = Join-Path $rootDir "$($svc.Name)\target\$($svc.Name)-0.0.1-SNAPSHOT.jar"
    Write-Host "Iniciando $($svc.Name) en puerto $($svc.Port)..." -ForegroundColor Green
    Start-Process -FilePath "java" -ArgumentList "-jar `"$jarPath`"" -WorkingDirectory (Join-Path $rootDir $svc.Name)
    if ($svc.Name -eq "eureka-server") {
        Write-Host "Esperando 12 segundos a que Eureka Server (:8761) este listo..." -ForegroundColor Yellow
        Start-Sleep -Seconds 12
    } else {
        Start-Sleep -Seconds 5
    }
}

Write-Host "=== Todos los servicios fueron lanzados. Verifique http://localhost:8761 ===" -ForegroundColor Cyan
