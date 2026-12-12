# Pruebas manuales de seguridad contra la aplicacion en marcha (http://localhost:8080).
# Uso en PowerShell:  powershell -ExecutionPolicy Bypass -File scripts\pruebas_seguridad.ps1 -AdminClave "clave-del-usuario-admin"
# La clave del admin se imprime UNA vez en la consola de la aplicacion al arrancar (o es APP_ADMIN_PASSWORD si la definiste en .env).
# Cada prueba imprime PASA / FALLA. Guarda la salida como evidencia para el informe (Anexo).
param([string]$Base = "http://localhost:8080", [Parameter(Mandatory = $true)][string]$AdminClave)

$resultados = @()
function Registrar($nombre, $ok, $detalle = "") {
    $estado = if ($ok) { "PASA " } else { "FALLA" }
    Write-Host "$estado  $nombre"
    if (-not $ok -and $detalle) { Write-Host "         -> $detalle" -ForegroundColor Yellow }
    $script:resultados += $ok
}
function Cuerpo($r) { if ($r.Content) { $t = "$($r.Content)"; if ($t.Length -gt 160) { $t = $t.Substring(0,160) }; return $t } return "(sin cuerpo)" }

function Nueva-Sesion { New-Object Microsoft.PowerShell.Commands.WebRequestSession }

# Funciona en Windows PowerShell 5.1 y en PowerShell 7: devuelve StatusCode, Content y Headers
# tambien cuando el servidor responde con error (401, 403...), sin lanzar excepcion.
function Pedir($sesion, $metodo, $ruta, $cuerpoJson = $null, $formulario = $null, $cabeceras = @{}) {
    $p = @{ Uri = "$Base$ruta"; Method = $metodo; UseBasicParsing = $true; Headers = $cabeceras }
    if ($sesion) { $p.WebSession = $sesion }
    if ($cuerpoJson) { $p.Body = ($cuerpoJson | ConvertTo-Json); $p.ContentType = "application/json" }
    if ($formulario) { $p.Body = $formulario; $p.ContentType = "application/x-www-form-urlencoded" }
    try {
        $r = Invoke-WebRequest @p
        $txt = $r.Content
        if ($txt -is [byte[]]) { $txt = [System.Text.Encoding]::UTF8.GetString($txt) }
        return [pscustomobject]@{ StatusCode = [int]$r.StatusCode; Content = $txt; Headers = $r.Headers }
    } catch {
        $resp = $_.Exception.Response
        if (-not $resp) { throw }
        # PowerShell 7 deja el cuerpo en ErrorDetails; Windows PowerShell 5.1 se lee del flujo de respuesta
        $texto = $_.ErrorDetails.Message
        if (-not $texto) {
            try { $st = $resp.GetResponseStream(); if ($st.CanSeek) { $st.Position = 0 }; $texto = (New-Object System.IO.StreamReader($st)).ReadToEnd() } catch { $texto = "" }
        }
        return [pscustomobject]@{ StatusCode = [int]$resp.StatusCode; Content = $texto; Headers = $resp.Headers }
    }
}

# Igual que Pedir, pero agrega el token CSRF que el servidor dejo en la cookie XSRF-TOKEN
function Llamar($sesion, $metodo, $ruta, $cuerpoJson = $null, $formulario = $null) {
    if ($metodo -ne "GET" -and $ruta -ne "/api/auth/csrf") { Pedir $sesion GET "/api/auth/csrf" | Out-Null }
    $cookie = $sesion.Cookies.GetCookies($Base)["XSRF-TOKEN"]
    $cab = @{}
    if ($cookie) { $cab["X-XSRF-TOKEN"] = $cookie.Value }
    Pedir $sesion $metodo $ruta $cuerpoJson $formulario $cab
}

function Tiene-Cabecera($r, $nombre) { return ($r.Headers.AllKeys -contains $nombre) -or ($r.Headers.Keys -contains $nombre) }

# 1. Sin sesion no se accede a datos
$anonimo = Nueva-Sesion
Registrar "Sin iniciar sesion, /api/beneficiarios responde 401" ((Pedir $anonimo GET "/api/beneficiarios").StatusCode -eq 401)

# 2. CSRF: un POST sin token es rechazado
$sinToken = Nueva-Sesion
$r = Pedir $sinToken POST "/api/auth/login" -formulario "username=admin&password=x"
Registrar "POST sin token CSRF es rechazado (403)" ($r.StatusCode -eq 403)

# 3. Login incorrecto: mensaje generico
$s = Nueva-Sesion
Llamar $s GET "/api/auth/csrf" | Out-Null
$r = Llamar $s POST "/api/auth/login" -formulario "username=admin&password=incorrecta"
Registrar "Login con clave mala responde 401 y mensaje generico" (($r.StatusCode -eq 401) -and ((-not $r.Content) -or ($r.Content -like "*incorrectos*"))) "recibido $($r.StatusCode): $(Cuerpo $r)"

# 4. Registro publico: no se puede elegir el rol
$usuario = "prueba" + (Get-Random -Maximum 99999)
Llamar $s GET "/api/auth/csrf" | Out-Null
$r = Llamar $s POST "/api/auth/registro" -cuerpoJson @{ usuario = $usuario; correo = "$usuario@mail.com"; nombreCompleto = "Prueba Seguridad"; password = "Quinua&Papa2026"; rol = "ADMIN" }
Registrar "Registro con rol=ADMIN en el cuerpo se crea sin privilegios (201)" ($r.StatusCode -eq 201)
Llamar $s GET "/api/auth/csrf" | Out-Null
$r = Llamar $s POST "/api/auth/login" -formulario "username=$usuario&password=Quinua%26Papa2026"
Registrar "La cuenta recien registrada NO puede ingresar (pendiente)" ($r.StatusCode -eq 403)

# 5. Contrasena debil rechazada
$r = Llamar $s POST "/api/auth/registro" -cuerpoJson @{ usuario = "debil$usuario"; correo = "d$usuario@mail.com"; nombreCompleto = "Debil"; password = "12345678" }
Registrar "Contrasena debil rechazada (400)" ($r.StatusCode -eq 400) "recibido $($r.StatusCode): $(Cuerpo $r)"

# 6. Bloqueo por intentos fallidos
$victima = $usuario
for ($i = 1; $i -le 6; $i++) {
    Llamar $s GET "/api/auth/csrf" | Out-Null
    $r = Llamar $s POST "/api/auth/login" -formulario "username=$victima&password=mala$i"
}
Registrar "Tras 5 intentos fallidos la cuenta queda bloqueada (423)" ($r.StatusCode -eq 423)

# 7. Admin: entra y accede a su area
$admin = Nueva-Sesion
Llamar $admin GET "/api/auth/csrf" | Out-Null
$r = Llamar $admin POST "/api/auth/login" -formulario ("username=admin&password=" + [uri]::EscapeDataString($AdminClave))
Registrar "El administrador puede ingresar (200)" ($r.StatusCode -eq 200) "recibido $($r.StatusCode): $(Cuerpo $r)  (revisa AdminClave: es la clave del usuario admin, no la de MySQL)"
Llamar $admin GET "/api/auth/yo" | Out-Null
$r = Llamar $admin GET "/api/admin/usuarios"
Registrar "El administrador ve la lista de usuarios (200)" ($r.StatusCode -eq 200) "recibido $($r.StatusCode)"
Registrar "La lista de usuarios NO contiene hashes de contrasena" ($r.Content -notmatch "passwordHash|bcrypt")
$r = Llamar $admin GET "/api/admin/auditoria/verificar"
Registrar "La cadena de auditoria es valida" (($r.StatusCode -eq 200) -and ($r.Content -like '*"valida":true*')) "recibido $($r.StatusCode): $(Cuerpo $r)"

# 8. Un usuario sin rol de admin no entra al area de administracion
$r = Pedir $anonimo GET "/api/admin/usuarios"
Registrar "Sin sesion, /api/admin/usuarios responde 401" ($r.StatusCode -eq 401)

# 9. Cabeceras de seguridad
$r = Pedir $null GET "/login.html"
Registrar "Cabecera Content-Security-Policy presente" (Tiene-Cabecera $r "Content-Security-Policy")
Registrar "Cabecera X-Content-Type-Options presente" (Tiene-Cabecera $r "X-Content-Type-Options")
Registrar "Cabecera X-Frame-Options presente" (Tiene-Cabecera $r "X-Frame-Options")
$r = Pedir $null GET "/actuator/health"
Registrar "/actuator/health responde UP sin revelar detalles" (($r.Content -like '*"UP"*') -and ($r.Content -notlike "*mysql*")) "recibido $($r.StatusCode): $(Cuerpo $r)"
$r = Pedir $null GET "/actuator/env"
Registrar "/actuator/env NO esta expuesto" ($r.StatusCode -ne 200)

$ok = ($resultados | Where-Object { $_ }).Count
Write-Host ""
Write-Host "Resultado: $ok de $($resultados.Count) pruebas pasaron."
