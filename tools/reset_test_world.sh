#!/bin/sh
# Recreates run/saves/ccftest (flat world from the sibling mod's test world) with tools/test_datapack installed.
cd "$(dirname "$0")/.." || exit 1
R=run/saves/ccftest
rm -rf $R; mkdir -p $R/datapacks
cp ../createmorehearts-1.20.1/run/saves/cmhtest/level.dat $R/
python - <<'PY'
import nbtlib
from nbtlib import String, List
f = nbtlib.load('run/saves/ccftest/level.dat'); d = f['Data']
d['LevelName'] = String('ccftest')
d['DataPacks']['Enabled'] = List[String]([String('vanilla'), String('fabric'), String('file/ccftest'), String('create:dynamic_data')])
f.save()
PY
cp -r tools/test_datapack $R/datapacks/ccftest
