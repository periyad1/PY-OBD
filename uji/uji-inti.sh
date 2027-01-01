#!/bin/bash
# Uji mesin OBD. Argumen opsional: port TCP ELM327-emulator.
cd "$(dirname "$0")/.."; T=$(mktemp -d)
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 -d "$T" java/id/periyadi/pyobd/inti/*.java uji/java/IntiTest.java && java -cp "$T" id.periyadi.pyobd.inti.IntiTest "$@"
