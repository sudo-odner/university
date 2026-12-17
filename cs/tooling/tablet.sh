#!/bin/sh
set -eu

sdk=$1
adb=$2
port=$3
avd_home=$4
emulator="$sdk/emulator/emulator"
serial="emulator-$port"
emulator_pid=

if [ ! -x "$emulator" ] || [ ! -x "$adb" ]; then
    echo 'Установите Android Emulator и Android SDK Platform-Tools в Android Studio.' >&2
    exit 1
fi

if ! "$adb" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | grep -Fxq 'CsLabsTablet'; then
    if "$adb" devices | grep -q "^$serial[[:space:]]"; then
        echo "Порт $port уже занят другим эмулятором. Укажите свободный чётный PORT." >&2
        exit 1
    fi

    case "$(uname -m)" in
        arm64|aarch64) abi=arm64-v8a; arch=arm64 ;;
        *) abi=x86_64; arch=x86_64 ;;
    esac
    image=${ANDROID_IMAGE:-}
    if [ -z "$image" ] && [ -d "$sdk/system-images" ]; then
        system=$(find "$sdk/system-images" -name system.img | awk -v abi="$abi" 'index($0, "/" abi "/") { print; exit }')
        image=${system#"$sdk"/}
        image=${image%/system.img}
    fi
    if [ -z "$image" ] || [ ! -f "$sdk/$image/system.img" ]; then
        echo "Добавьте образ Android для $abi через Device Manager либо задайте ANDROID_IMAGE." >&2
        exit 1
    fi

    mkdir -p "$avd_home/CsLabsTablet.avd"
    cat > "$avd_home/CsLabsTablet.ini" <<CONFIG
avd.ini.encoding=UTF-8
path=$avd_home/CsLabsTablet.avd
path.rel=CsLabsTablet.avd
CONFIG
    cat > "$avd_home/CsLabsTablet.avd/config.ini" <<CONFIG
AvdId=CsLabsTablet
avd.ini.displayname=CS Labs Tablet
abi.type=$abi
disk.dataPartition.size=4G
hw.cpu.arch=$arch
hw.cpu.ncore=4
hw.gpu.enabled=yes
hw.gpu.mode=auto
hw.initialOrientation=landscape
hw.keyboard=yes
hw.lcd.density=160
hw.lcd.height=1280
hw.lcd.width=800
hw.ramSize=3072
image.sysdir.1=$image/
showDeviceFrame=no
skin.dynamic=yes
CONFIG
    ANDROID_HOME="$sdk" ANDROID_AVD_HOME="$avd_home" \
        nohup "$emulator" -avd CsLabsTablet -port "$port" -no-snapshot-load -no-boot-anim \
        > "$avd_home/emulator.log" 2>&1 < /dev/null &
    emulator_pid=$!
fi

count=0
while [ "$count" -lt 120 ]; do
    if [ "$("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then
        exit 0
    fi
    if [ -n "$emulator_pid" ] && ! kill -0 "$emulator_pid" 2>/dev/null; then
        break
    fi
    count=$((count + 1))
    sleep 2
done

echo "Эмулятор не загрузился. Журнал: $avd_home/emulator.log" >&2
exit 1
