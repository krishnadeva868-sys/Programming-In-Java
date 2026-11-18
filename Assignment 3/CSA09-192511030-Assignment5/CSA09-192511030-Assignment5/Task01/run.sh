#!/bin/bash
# Compile and run Task01 (B1). Usage: ./run.sh [quick]
cd "$(dirname "$0")"; mkdir -p out
javac -d out src/*.java || exit 1
{ echo "=== PassStoreDemo ==="; java -cp out PassStoreDemo; } | tee output_demo.txt
{ echo "=== LineCountBench ==="; java -cp out LineCountBench $1; } | tee output_linecount.txt
{ echo "=== SearchBench ==="; java -cp out SearchBench; } | tee output_search.txt
