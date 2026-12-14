#!/usr/bin/env bash
# SessionStart hook: runs the test suite and reports "X/Y tests passed" through systemMessage.
# Always exits 0 so a failing suite never blocks the session.

cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0

output=$(./mvnw -B test 2>&1)

# The aggregated line is the last "Tests run:" line (per-class lines end with "-- in <class>").
summary=$(printf '%s\n' "$output" | grep -E 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' | tail -n 1)

if [ -z "$summary" ]; then
  message="❌ tests did not run (build failure)"
else
  total=$(printf '%s' "$summary" | sed -E 's/.*Tests run: ([0-9]+),.*/\1/')
  failures=$(printf '%s' "$summary" | sed -E 's/.*Failures: ([0-9]+),.*/\1/')
  errors=$(printf '%s' "$summary" | sed -E 's/.*Errors: ([0-9]+),.*/\1/')
  skipped=$(printf '%s' "$summary" | sed -E 's/.*Skipped: ([0-9]+)$/\1/')
  passed=$((total - failures - errors - skipped))
  if [ "$passed" -eq "$total" ]; then
    message="✅ $passed/$total tests passed"
  else
    message="❌ $passed/$total tests passed"
  fi
fi

jq -n --arg msg "$message" '{systemMessage: $msg}'
exit 0
