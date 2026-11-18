#!/bin/bash
# Needs Task01 compiled (../Task01/out), MySQL/MariaDB test DB and a JDBC driver jar (see README).
cd "$(dirname "$0")"; mkdir -p out
JDBC=${JDBC_JAR:-/usr/share/java/mariadb-java-client.jar}
javac -cp ../Task01/out -d out src/*.java || exit 1
cp sql/users.sql out/
{ echo "=== LoginDemo ==="; java -cp out:$JDBC LoginDemo; } 2>&1 | grep -v Picked | tee output_login.txt
{ echo "=== DamagedDataTest ==="; java -cp out:../Task01/out DamagedDataTest; } 2>&1 | grep -v Picked | tee output_damaged.txt
