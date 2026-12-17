.DEFAULT_GOAL := run
ROOT := $(abspath $(dir $(lastword $(MAKEFILE_LIST)))/..)
DOCKER ?= docker
IMAGE := cs-lab$(LAB)
TTY := $(shell test -t 0 && printf '%s' -t)
ARGS ?=

.PHONY: build run
build:
	$(DOCKER) build --build-arg LAB=$(LAB) -t $(IMAGE) "$(ROOT)"

run: build
	$(if $(DATA_DIR),mkdir -p "$(ROOT)/$(DATA_DIR)")
	$(DOCKER) run --rm -i $(TTY) $(if $(DATA_DIR),-v "$(ROOT)/$(DATA_DIR):/data") $(IMAGE) $(ARGS)
