#!/bin/sh
# Store screenshots: seeds demo progress into a booted simulator's installed Lancar, drives it
# through a script with XCUITest, and collects the PNGs. Needs xcodegen and sqlite3.
#   tools/ui-drive/run.sh <booted-sim-udid> <out-dir> [script, default store-shots.txt]
# iPhone 6.9" sims give 1320x2868; "iPad Pro (12.9-inch) (6th generation)" gives 2048x2732.
set -e
U=$1; OUT=$2; D=$(cd "$(dirname "$0")" && pwd)
[ -n "$OUT" ] || { echo "usage: $0 <booted-sim-udid> <out-dir> [script]"; exit 1; }
SCRIPT=${3:-$D/store-shots.txt}

DB="$(xcrun simctl get_app_container "$U" cx.viz.lancar data)/Library/Application Support/databases/lancar.db"
[ -f "$DB" ] || { echo "Launch Lancar once on $U first so its database exists."; exit 1; }
xcrun simctl terminate "$U" cx.viz.lancar 2>/dev/null || true
ruby "$D/../../scripts/gen_seed_sql.rb" | sqlite3 "$DB"
xcrun simctl status_bar "$U" override --time "9:41" --batteryState discharging --batteryLevel 100 --cellularBars 4 --wifiBars 3

# The test runner writes to /tmp/shots (simulator processes share the host filesystem).
rm -rf /tmp/shots; mkdir -p /tmp/shots "$OUT"; cp "$SCRIPT" /tmp/shots/script.txt
cd "$D" && xcodegen -q
xcodebuild test -project UIDrive.xcodeproj -scheme UIDrive \
  -destination "platform=iOS Simulator,id=$U" -derivedDataPath /tmp/ui-drive-dd 2>&1 \
  | grep -E "Drive testRun|XCTAssert|error:|\*\* TEST"
xcrun simctl status_bar "$U" clear
mv /tmp/shots/*.png "$OUT"/
ls "$OUT"
