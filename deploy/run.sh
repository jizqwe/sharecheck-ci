#!/usr/bin/env bash
set -euo pipefail
export ANSIBLE_HOST_KEY_CHECKING=True ANSIBLE_NOCOLOR=True
for pass in 1 2; do
  ansible-playbook -i deploy/inventory.yml deploy/site.yml | tee "$RUNNER_TEMP/pass-$pass"
done
grep -Eq 'app +: ok=[0-9]+ +changed=0 +unreachable=0 +failed=0' "$RUNNER_TEMP/pass-2"
{
  echo '### SSH deployment'
  echo '~~~text'
  for pass in 1 2; do
    echo "Pass $pass"
    grep -E 'HTTP 200|^app +:' "$RUNNER_TEMP/pass-$pass"
  done
  echo '~~~'
} >> "$GITHUB_STEP_SUMMARY"
