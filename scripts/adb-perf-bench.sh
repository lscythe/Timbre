#!/usr/bin/env bash
set -euo pipefail

SERIAL=""
PACKAGE="dev.lscythe.app.timbre.foss"
APK_PATH=""
SWIPES=4

usage() {
    echo "Usage: $0 [-s serial] [-p package] [--install apk_path] [--swipes count]"
    exit 1
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        -s)
            SERIAL="${2:-}"
            shift 2
            ;;
        -p)
            PACKAGE="${2:-}"
            shift 2
            ;;
        --install)
            APK_PATH="${2:-}"
            shift 2
            ;;
        --swipes)
            SWIPES="${2:-}"
            shift 2
            ;;
        -h|--help)
            usage
            ;;
        *)
            usage
            ;;
    esac
done

resolve_serial() {
    if [[ -n "$SERIAL" ]]; then
        return
    fi
    local devices
    devices=$(adb devices | awk 'NR>1 && $2=="device" {print $1}')
    local count
    count=$(printf '%s\n' "$devices" | sed '/^$/d' | wc -l | tr -d ' ')
    if [[ "$count" -ne 1 ]]; then
        echo "Expected 1 connected device (found $count). Pass -s <serial>." >&2
        exit 1
    fi
    SERIAL="$devices"
}

adb_cmd() {
    adb -s "$SERIAL" "$@"
}

print_display_modes() {
    echo "=== Display Refresh Rate ($SERIAL) ==="
    adb_cmd shell dumpsys display \
        | grep -E "mActiveSfDisplayMode|renderFrameRate|mDisplayModeSpecs=" \
        | head -n 6 || true
}

install_apk_if_requested() {
    if [[ -z "$APK_PATH" ]]; then
        return
    fi
    if [[ ! -f "$APK_PATH" ]]; then
        echo "APK not found: $APK_PATH" >&2
        exit 1
    fi
    echo "=== Installing ($APK_PATH) ==="
    adb_cmd install -r "$APK_PATH"
}

launch_and_measure_startup() {
    local activity
    activity=$(adb_cmd shell cmd package resolve-activity --brief "$PACKAGE" | tail -n 1 | tr -d '\r')
    if [[ -z "$activity" || "$activity" == *"No activity found"* ]]; then
        echo "Could not resolve launcher activity for $PACKAGE" >&2
        exit 1
    fi
    echo "=== Startup ($activity) ==="
    adb_cmd logcat -c
    adb_cmd shell am force-stop "$PACKAGE"
    adb_cmd shell am start -W -n "$activity"
    sleep 2
    local pid
    pid=$(adb_cmd shell pidof "$PACKAGE" | tr -d '\r' || true)
    echo "PID: ${pid:-none}"
}

run_scroll_sweeps() {
    local width="$1"
    local height="$2"
    local start_y=$((height * 75 / 100))
    local end_y=$((height * 25 / 100))
    local mid_x=$((width / 2))
    local i
    for ((i = 1; i <= SWIPES; i++)); do
        adb_cmd shell input swipe "$mid_x" "$start_y" "$mid_x" "$end_y" 260
        sleep 0.35
    done
    for ((i = 1; i <= SWIPES; i++)); do
        adb_cmd shell input swipe "$mid_x" "$end_y" "$mid_x" "$start_y" 260
        sleep 0.35
    done
}

run_scroll_benchmark() {
    local size_line
    size_line=$(adb_cmd shell wm size | tail -n 1 | tr -d '\r')
    local dims
    dims=$(printf '%s' "$size_line" | awk '{print $NF}')
    local width="${dims%x*}"
    local height="${dims#*x}"
    echo "=== Scroll Benchmark (${width}x${height}, $SWIPES sweeps each way) ==="
    adb_cmd shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null

    run_scroll_sweeps "$width" "$height"

    local lib_x=$((width * 62 / 100))
    local nav_y=$((height * 95 / 100))
    adb_cmd shell input tap "$lib_x" "$nav_y"
    sleep 0.8

    run_scroll_sweeps "$width" "$height"
    sleep 0.5

    echo "=== Frame Stats (gfxinfo) ==="
    adb_cmd shell dumpsys gfxinfo "$PACKAGE" \
        | grep -E "Total frames|Janky frames|percentile|GPU HISTOGRAM|HISTOGRAM:" \
        | head -n 12 || true
}

check_for_crashes() {
    echo "=== Crash Check ==="
    local pid
    pid=$(adb_cmd shell pidof "$PACKAGE" | tr -d '\r' || true)
    if [[ -z "$pid" ]]; then
        echo "Process is not running: $PACKAGE" >&2
        exit 1
    fi
    local errors
    errors=$(adb_cmd logcat -d -v time '*:E' | grep -E "FATAL|AndroidRuntime" || true)
    if [[ -n "$errors" ]]; then
        echo "$errors" >&2
        exit 1
    fi
    echo "OK (PID $pid, no FATAL/AndroidRuntime errors)"
}

resolve_serial
print_display_modes
install_apk_if_requested
launch_and_measure_startup
run_scroll_benchmark
check_for_crashes
