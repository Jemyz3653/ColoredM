#!/usr/bin/env python3
"""Test a locally supplied resource pack using Fabric's actual client class transformer.

Provide the original Minecraft client JAR and its runtime dependencies, including
Fabric Loader and extracted Fabric API modules, in --classpath. No GPU is needed:
the test exits at preLaunch, after exercising model resources and CPU sprite loading.
"""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
for name in ('java-home', 'classpath', 'minecraft-jar', 'mod-jar', 'fabric-api', 'resource-pack'):
    parser.add_argument('--' + name, required=True)
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
jdk = Path(args.java_home).resolve()
classpath = os.pathsep.join(str(Path(p).resolve()) for p in args.classpath.split(os.pathsep))
inputs = {key: Path(getattr(args, key.replace('-', '_'))).resolve() for key in ('minecraft-jar', 'mod-jar', 'fabric-api', 'resource-pack')}
with tempfile.TemporaryDirectory(prefix='coloredm-compat-') as work:
    work = Path(work)
    classes = work / 'classes'
    classes.mkdir()
    subprocess.run([str(jdk / 'bin/javac'), '-proc:none', '--release', '25', '-cp', classpath + os.pathsep + str(inputs['mod-jar']), '-d', str(classes), *map(str, (root / 'src/test/java').rglob('*.java'))], check=True)
    mods = work / 'mods'
    mods.mkdir()
    for key in ('mod-jar', 'fabric-api'):
        shutil.copy(inputs[key], mods / inputs[key].name)
    with zipfile.ZipFile(mods / 'compat-tests.jar', 'w') as archive:
        for path in classes.rglob('*.class'):
            archive.write(path, path.relative_to(classes).as_posix())
        archive.writestr('fabric.mod.json', json.dumps({'schemaVersion': 1, 'id': 'coloredm_compat_tests', 'version': '1.0.0', 'environment': 'client', 'entrypoints': {'preLaunch': ['test.coloredm.CompatPreLaunch']}, 'depends': {'coloredm': '*'}}))
    subprocess.run([str(jdk / 'bin/java'), '-Xmx1G', '--enable-native-access=ALL-UNNAMED', '-Dfabric.gameVersion=26.4', '-Dtest.vanilla=' + str(inputs['minecraft-jar']), '-Dtest.mod=' + str(inputs['mod-jar']), '-Dtest.forager=' + str(inputs['resource-pack']), '-cp', classpath, 'net.fabricmc.loader.impl.launch.knot.KnotClient', '--gameDir', str(work), '--version', '26.4', '--accessToken', '0'], cwd=work, check=True, timeout=120)
