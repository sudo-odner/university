LAB := 4
DATA_DIR := data/lab4
include ../tooling/console.mk

.PHONY: demo
demo: build
	mkdir -p "$(ROOT)/data/lab4-demo"
	printf '1\n6\n10\ndemo.json\n11\ndemo.json\n0\n' | \
		$(DOCKER) run --rm -i -v "$(ROOT)/data/lab4-demo:/data" $(IMAGE)
