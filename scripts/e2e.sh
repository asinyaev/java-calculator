#!/usr/bin/env bash
set -euo pipefail

container=$(docker run -d --rm -p 127.0.0.1::8080 "$1")
trap 'docker rm -f "$container" >/dev/null 2>&1 || true' EXIT
url="http://$(docker port "$container" 8080/tcp)"
curl -fs --retry 12 --retry-delay 1 --retry-all-errors --max-time 3 \
    "$url/health" | jq -e '.status == "ok"' >/dev/null

calculate() {
    curl -fsS --max-time 5 --json "$1" "$url/calculate" | jq -er '.result'
}

sum=$(calculate '{"a":10,"operation":"+","b":5}')
jq -e '. == 15' <<< "$sum" >/dev/null
product=$(calculate "{\"a\":$sum,\"operation\":\"*\",\"b\":4}")
jq -e '. == 60' <<< "$product" >/dev/null
echo 'OK: (10 + 5) * 4 = 60'

response=$(curl -sS --max-time 5 -w '\n%{http_code}' \
    --json '{"a":10,"operation":"/","b":0}' "$url/calculate")
test "$(tail -1 <<< "$response")" = 400
head -1 <<< "$response" | jq -e '.error == "На ноль делить нельзя."' >/dev/null
echo 'OK: division by zero returns HTTP 400'
