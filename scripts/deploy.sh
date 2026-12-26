#!/usr/bin/env bash
set -euo pipefail

: "${APP_IMAGE:?}" "${SSH_HOST:?}" "${SSH_USER:?}" "${SSH_PRIVATE_KEY:?}"
umask 077
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
printf '%s\n' "$SSH_PRIVATE_KEY" > "$work/key"
unset SSH_PRIVATE_KEY
export ANSIBLE_NOCOLOR=1

deploy() {
    ansible-playbook -i ansible/inventory.yml --private-key "$work/key" ansible/playbook.yml
}

deploy
deploy | tee "$work/repeat.log"
grep -Eq '^calculator +: +ok=[1-9][0-9]* +changed=0 +unreachable=0 +failed=0 ' "$work/repeat.log"
if [[ -n ${GITHUB_OUTPUT:-} ]]; then
    awk '/^calculator +:/ {print "recap=" $3, $4, $5, $6}' "$work/repeat.log" >> "$GITHUB_OUTPUT"
fi
