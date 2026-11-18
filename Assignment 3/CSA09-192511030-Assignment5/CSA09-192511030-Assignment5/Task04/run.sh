#!/bin/bash
cd "$(dirname "$0")"; mkdir -p out
JDBC=${JDBC_JAR:-/usr/share/java/mariadb-java-client.jar}
javac -d out src/*.java 2>&1 | grep -v -E "Picked|Note:" 
[ -f data/legacy_passes.txt ] || java -cp out MakeLegacy
java -cp out:$JDBC Migrator 2>&1 | grep -v Picked | tee output_migration.txt
java -cp out:$JDBC ConcurrencyTest 2>&1 | grep -v Picked | tee output_concurrency.txt
java -Xmx2g -cp out:$JDBC DecisionBench 2>&1 | grep -v Picked | tee output_decision.txt
