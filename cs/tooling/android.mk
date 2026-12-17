.DEFAULT_GOAL := run
ROOT := $(abspath $(dir $(lastword $(MAKEFILE_LIST)))/..)
DOCKER ?= docker
ANDROID_SDK ?= $(or $(ANDROID_HOME),$(ANDROID_SDK_ROOT),$(HOME)/Library/Android/sdk)
ADB ?= $(ANDROID_SDK)/platform-tools/adb
ANDROID_RID ?= $(if $(filter arm64 aarch64,$(shell uname -m)),android-arm64,android-x64)
PORT ?= 5580
SERIAL ?=
APK_DIR := $(ROOT)/build/android/Lab$(LAB)
APK := $(APK_DIR)/Lab$(LAB).apk
DEVICE := $(if $(SERIAL),$(SERIAL),emulator-$(PORT))
APP_SOURCES := $(shell find "$(ROOT)/Lab$(LAB)" \
	\( -name docs -o -name bin -o -name obj \) -prune -o \
	\( -name '*.cs' -o -name '*.csproj' -o -name '*.xaml' -o -name '*.xml' -o -name '*.png' \) -print)
BUILD_SOURCES := $(wildcard $(ROOT)/tooling/Android/*) $(ROOT)/tooling/Dockerfile.android $(ROOT)/tooling/Dockerfile.android.dockerignore

.PHONY: build tablet run launch
build:
	$(DOCKER) build --platform linux/amd64 --target apk --build-arg LAB=$(LAB) --build-arg ANDROID_RID=$(ANDROID_RID) \
		-f "$(ROOT)/tooling/Dockerfile.android" --output "type=local,dest=$(APK_DIR)" "$(ROOT)"

tablet:
	sh "$(ROOT)/tooling/tablet.sh" "$(ANDROID_SDK)" "$(ADB)" "$(PORT)" "$(ROOT)/build/android/tablet"

$(APK): $(APP_SOURCES) $(BUILD_SOURCES)
	+$(MAKE) build

run: $(APK)
	+$(MAKE) launch

launch: $(if $(SERIAL),,tablet)
	test -f "$(APK)" || { echo 'Сначала выполните make build.' >&2; exit 1; }
	"$(ADB)" -s "$(DEVICE)" install -r "$(APK)"
	"$(ADB)" -s "$(DEVICE)" shell am start -n "$(APP_ID)/university.labs.MainActivity"
