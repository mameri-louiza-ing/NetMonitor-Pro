#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."
npm --prefix frontend ci
npm --prefix frontend run build
rm -rf portable/build
mkdir -p portable/build/classes/static
cp -a backend/src/main/resources/static/. portable/build/classes/static/
javac --release 21 -encoding UTF-8 -cp 'portable/lib/*' -d portable/build/classes portable/src/dz/netmonitor/*.java
jar --create --file portable/netmonitor.jar --main-class dz.netmonitor.WebApp -C portable/build/classes .
