#!/bin/bash
# Run from the folder that CONTAINS "Assignment 3" (your local clone of Programming-In-Java).
# One commit per question, so the commit history shows progressive work.
cd "Assignment 3" || exit 1
git add README.md && git commit -m "Assignment 3: add README"
for q in Q1 Q2 Q3 Q4 Q5 Q6 Q7; do
  git add "$q" && git commit -m "$q: code, inputs and recorded output"
done
git add *.pdf && git commit -m "Add joint report"
git push origin main
