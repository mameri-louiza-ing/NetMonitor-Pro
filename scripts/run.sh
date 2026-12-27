#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."
exec java -cp 'portable/netmonitor.jar:portable/lib/*' dz.netmonitor.WebApp
