#!/bin/bash
# Run once from inside this folder AFTER creating the empty GitHub repo.
# Replace <username> and the repo name with your own. Makes one commit per task.
git init
git branch -M main
git add README.md && git commit -m "Add README"
git add Task03 && git commit -m "Task 3: slot allocation and release"
git add Task08 && git commit -m "Task 8: fee calculation and polymorphism demo"
git add Task11 && git commit -m "Task 11: complete system, tests and benchmark"
git add Task12 && git commit -m "Task 12: adapt design for new requirements"
git add REPORT.md && git commit -m "Add report for Tasks 1-12"
git add -A && git commit -m "Final touches" || true
git remote add origin https://github.com/<username>/CSA09-<RegisterNumber>-Assignment1.git
git push -u origin main
