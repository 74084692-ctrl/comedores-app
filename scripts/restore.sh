#!/usr/bin/env bash
# Restaura una copia. Uso: ./scripts/restore.sh backups/comedores_2026-12-10_0800.sql.gz
set -euo pipefail
[ $# -eq 1 ] || { echo "Uso: $0 archivo.sql.gz"; exit 1; }
cd "$(dirname "$0")/.."
[ -f .env ] && set -a && . ./.env && set +a
read -r -p "Esto REEMPLAZA los datos actuales de comedores_app. Escribe SI para continuar: " r
[ "$r" = "SI" ] || { echo "Cancelado."; exit 1; }
gunzip -c "$1" | docker exec -i -e MYSQL_PWD="${DB_ROOT_PASSWORD:-root123}" comedores-mysql mysql -uroot comedores_app
echo "Restauracion terminada."
