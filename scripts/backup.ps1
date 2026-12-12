# Copia de seguridad en Windows (PowerShell). Uso:  .\scripts\backup.ps1
# Genera backups\comedores_AAAA-MM-DD_HHMM.sql y conserva las ultimas 14 copias.
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$clave = if ($env:DB_ROOT_PASSWORD) { $env:DB_ROOT_PASSWORD } else { "root123" }
New-Item -ItemType Directory -Force -Path backups | Out-Null
$archivo = "backups\comedores_{0}.sql" -f (Get-Date -Format "yyyy-MM-dd_HHmm")

# --result-file evita problemas de codificacion de la redireccion de PowerShell
docker exec -e MYSQL_PWD=$clave comedores-mysql mysqldump -uroot --single-transaction --routines --result-file=/tmp/respaldo.sql comedores_app
docker cp comedores-mysql:/tmp/respaldo.sql $archivo
docker exec comedores-mysql rm /tmp/respaldo.sql

Write-Host "Copia creada: $archivo"
Get-ChildItem backups\comedores_*.sql | Sort-Object LastWriteTime -Descending | Select-Object -Skip 14 | Remove-Item
