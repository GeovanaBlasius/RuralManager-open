#!/usr/bin/env bash
# Abre um backup criptografado (.dump.gpg) gerado pelo workflow "Backup diario do banco"
# e restaura num Postgres. Use primeiro num banco de TESTE para conferir o arquivo.
#
# Uso:
#   BACKUP_PASSPHRASE='sua frase' ./scripts/restaurar-backup.sh ruralmanager-AAAAMMDD-HHMM.dump.gpg 'postgresql://postgres:senha@localhost:5433/postgres'
#
# ATENCAO: apaga o schema "public" do banco de destino antes de restaurar (e o que torna a restauracao
# limpa). Num banco de producao, faca antes um backup do estado atual e suspenda a API no Render.
set -euo pipefail

ARQ_GPG="${1:?informe o arquivo .dump.gpg}"
DESTINO="${2:?informe a URL do banco de destino (postgresql://...)}"
: "${BACKUP_PASSPHRASE:?defina BACKUP_PASSPHRASE com a frase do backup}"

for cmd in gpg pg_restore psql; do
  command -v "$cmd" >/dev/null || { echo "Falta o programa $cmd (instale gnupg e o cliente do Postgres 17)."; exit 1; }
done

TMP="$(mktemp -d)"
trap 'shred -u "$TMP"/*.dump 2>/dev/null || true; rm -rf "$TMP"' EXIT
umask 077

printf '%s' "$BACKUP_PASSPHRASE" | gpg --batch --quiet --pinentry-mode loopback --passphrase-fd 0 \
  --decrypt --output "$TMP/backup.dump" "$ARQ_GPG"

echo "Backup aberto. Tabelas com dados: $(pg_restore --list "$TMP/backup.dump" | grep -c ' TABLE DATA public ' || true)"
read -r -p "Apagar o schema public de '${DESTINO%%@*}@...' e restaurar? Digite RESTAURAR: " ok
[ "$ok" = "RESTAURAR" ] || { echo "Cancelado."; exit 1; }

psql "$DESTINO" -v ON_ERROR_STOP=1 -qc 'DROP SCHEMA IF EXISTS public CASCADE;'
pg_restore --dbname="$DESTINO" --no-owner --no-privileges --exit-on-error "$TMP/backup.dump"
echo "Restaurado. Conferindo:"
psql "$DESTINO" -tAc "select 'produtores: ' || count(*) from produtor; select 'ultima migration: V' || max(version::int) from flyway_schema_history where version ~ '^[0-9]+$';"
