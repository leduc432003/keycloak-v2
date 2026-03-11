#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE DATABASE keycloak;
    CREATE DATABASE userdb;
    CREATE DATABASE orderdb;
    CREATE DATABASE walletdb;
EOSQL
