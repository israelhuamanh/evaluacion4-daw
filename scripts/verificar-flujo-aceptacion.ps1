# ============================================================================
# Script de verificacion del flujo de aceptacion y errores a traves del Gateway
# Proyecto: Sistema de Gestion de Mantenimiento de Equipos - Evaluacion N.º 03
# ============================================================================
param(
    [string]$GatewayUrl = "http://localhost:8080"
)

function Invoke-ApiTest {
    param(
        [string]$Title,
        [string]$Method,
        [string]$Uri,
        [string]$Body = $null
    )
    Write-Host "`n------------------------------------------------------------" -ForegroundColor DarkGray
    Write-Host "PRUEBA: $Title" -ForegroundColor Cyan
    Write-Host "$Method $Uri" -ForegroundColor Yellow
    if ($Body) {
        Write-Host "Payload: $Body" -ForegroundColor Gray
    }

    try {
        $params = @{
            Method      = $Method
            Uri         = $Uri
            Headers     = @{ "Content-Type" = "application/json" }
            UseBasicParsing = $true
        }
        if ($Body) {
            $params.Body = [System.Text.Encoding]::UTF8.GetBytes($Body)
        }
        $resp = Invoke-WebRequest @params
        Write-Host "HTTP Status: $($resp.StatusCode)" -ForegroundColor Green
        Write-Host "Respuesta  : $($resp.Content)" -ForegroundColor White
        if ($resp.Content) {
            return ($resp.Content | ConvertFrom-Json)
        }
        return $null
    } catch {
        $errResp = $_.Exception.Response
        if ($errResp) {
            $statusCode = [int]$errResp.StatusCode
            $reader = New-Object System.IO.StreamReader($errResp.GetResponseStream())
            $errBody = $reader.ReadToEnd()
            Write-Host "HTTP Status: $statusCode (Error controlado)" -ForegroundColor Magenta
            Write-Host "Respuesta  : $errBody" -ForegroundColor White
        } else {
            Write-Host "Error de conexion: $($_.Exception.Message)" -ForegroundColor Red
        }
        return $null
    }
}

$sufijo = (Get-Date -Format "HHmmss")

# 1. Crear cliente
$cliente = Invoke-ApiTest -Title "1. Crear Cliente valido (201 Created)" `
    -Method "POST" -Uri "$GatewayUrl/api/clientes" `
    -Body '{"nombres":"Ana","apellidos":"Torres","telefono":"999888777","email":"ana@example.com"}'

$idCliente = $cliente.id

# 2. Crear equipo asociado al cliente
$equipo = Invoke-ApiTest -Title "2. Crear Equipo con idCliente=$idCliente (201 Created)" `
    -Method "POST" -Uri "$GatewayUrl/api/equipos" `
    -Body "{`"codigo`":`"EQ-$sufijo`",`"tipo`":`"Laptop`",`"marca`":`"Lenovo`",`"modelo`":`"ThinkPad T14`",`"idCliente`":$idCliente}"

$idEquipo = $equipo.id

# 3. PRUEBA DE ACEPTACION ESPECIFICA (PDF pag. 5) - Paso A: Crear Orden
$orden = Invoke-ApiTest -Title "3. [ACEPTACION] Crear Orden para idEquipo=$idEquipo (201 Created, estado RECIBIDO)" `
    -Method "POST" -Uri "$GatewayUrl/api/ordenes" `
    -Body "{`"idEquipo`":$idEquipo,`"fechaIngreso`":`"2026-11-04T10:00:00`",`"descripcion`":`"El equipo no enciende`",`"costoEstimado`":150.00}"

$idOrden = $orden.id

# 4. PRUEBA DE ACEPTACION ESPECIFICA (PDF pag. 5) - Paso B: Actualizar estado a EN_REPARACION
Invoke-ApiTest -Title "4. [ACEPTACION] Actualizar estado de Orden $idOrden a EN_REPARACION (200 OK)" `
    -Method "PUT" -Uri "$GatewayUrl/api/ordenes/$idOrden/estado" `
    -Body '{"estado":"EN_REPARACION"}' | Out-Null

# 5. Actualizar estado a LISTO y ENTREGADO
Invoke-ApiTest -Title "5. Actualizar estado de Orden $idOrden a LISTO (200 OK)" `
    -Method "PUT" -Uri "$GatewayUrl/api/ordenes/$idOrden/estado" `
    -Body '{"estado":"LISTO"}' | Out-Null

Invoke-ApiTest -Title "6. Actualizar estado de Orden $idOrden a ENTREGADO (200 OK)" `
    -Method "PUT" -Uri "$GatewayUrl/api/ordenes/$idOrden/estado" `
    -Body '{"estado":"ENTREGADO"}' | Out-Null

# 6. Casos de error controlados
Invoke-ApiTest -Title "7. Error: Equipo con Cliente inexistente (404 Not Found)" `
    -Method "POST" -Uri "$GatewayUrl/api/equipos" `
    -Body '{"codigo":"EQ-FAIL","tipo":"PC","marca":"HP","modelo":"ProDesk","idCliente":99999}' | Out-Null

Invoke-ApiTest -Title "8. Error: Codigo de Equipo duplicado (409 Conflict)" `
    -Method "POST" -Uri "$GatewayUrl/api/equipos" `
    -Body "{`"codigo`":`"EQ-$sufijo`",`"tipo`":`"Laptop`",`"marca`":`"Lenovo`",`"modelo`":`"ThinkPad T14`",`"idCliente`":$idCliente}" | Out-Null

Invoke-ApiTest -Title "9. Error: Estado de Orden invalido CANCELADO (400 Bad Request)" `
    -Method "PUT" -Uri "$GatewayUrl/api/ordenes/$idOrden/estado" `
    -Body '{"estado":"CANCELADO"}' | Out-Null
