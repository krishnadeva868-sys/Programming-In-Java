#!/bin/bash
cd "$(dirname "$0")"; mkdir -p out
JDBC=${JDBC_JAR:-/usr/share/java/mariadb-java-client.jar}
javac -d out src/*.java || exit 1
java -cp out:$JDBC JdbcBench 2>&1 | grep -v Picked | tee output_jdbc.txt
