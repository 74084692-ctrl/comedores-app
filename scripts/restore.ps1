# Restaura una copia en Windows. Uso:  .\scripts\restore.ps1 backups\comedores_2026-12-10_0800.sql
param([Parameter(Mandatory = $true)][string]$Archivo)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$clave = if ($env:DB_ROOT_PASSWORD) { $env:DB_ROOT_PASSWORD } else { "root123" }
$r = Read-Host "Esto REEMPLAZA los datos actuales. Escribe SI para continuar"
if ($r -ne "SI") { Write-Host "Cancelado."; exit 1 }
docker cp $Archivo comedores-mysql:/tmp/restaurar.sql
docker exec -e MYSQL_PWD=$clave comedores-mysql sh -c "mysql -uroot comedores_app < /tmp/restaurar.sql && rm /tmp/restaurar.sql"
Write-Host "Restauracion terminada."
