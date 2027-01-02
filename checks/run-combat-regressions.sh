#!/usr/bin/env bash
# Run with JDK 17 and Python 3. No Forge download needed.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/combat-checks
javac --release 17 -d build/combat-checks \
    src/main/java/com/igorsusq/galacticlightsabers/entity/BlasterCycle.java checks/BlasterCycleTest.java
java -ea -cp build/combat-checks com.igorsusq.galacticlightsabers.entity.BlasterCycleTest
javac --release 17 -d build/combat-checks src/main/java/com/igorsusq/galacticlightsabers/client/{BladeFxMath,TrailStyle,TrailHistory}.java checks/TrailHistoryTest.java
java -ea -cp build/combat-checks com.igorsusq.galacticlightsabers.client.TrailHistoryTest
python3 checks/CombatAssets.py
