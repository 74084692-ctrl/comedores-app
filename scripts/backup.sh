#!/usr/bin/env bash
# Copia de seguridad de la base de datos (DISPONIBILIDAD). Uso: ./scripts/backup.sh
# Genera backups/comedores_AAAA-MM-DD_HHMM.sql.gz y conserva las ultimas 14 copias.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -f .env ] && set -a && . ./.env && set +a
mkdir -p backups
ARCHIVO="backups/comedores_$(date +%F_%H%M).sql.gz"

docker exec -e MYSQL_PWD="${DB_ROOT_PASSWORD:-root123}" comedores-mysql \
  mysqldump -uroot --single-transaction --routines comedores_app | gzip > "$ARCHIVO"

echo "Copia creada: $ARCHIVO ($(du -h "$ARCHIVO" | cut -f1))"
# Rotacion: borra las copias mas antiguas y deja las 14 mas recientes
ls -1t backups/comedores_*.sql.gz | tail -n +15 | xargs -r rm --
