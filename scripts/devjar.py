#!/usr/bin/env python3
"""usage: devjar.py <in.jar> <out.jar>
Copies a mod jar without the Fabric-Loom-Version manifest line (also in its nested jars), so that a Loom older
than the one the mod was built with accepts it as a compile/dev dependency. Used for the Immersive Portals fork build
(versions/1.20.1-ipu6). The copy is only compiled against and is never shipped."""
import io, re, sys, zipfile

def convert(data: bytes) -> bytes:
    zin = zipfile.ZipFile(io.BytesIO(data)); buf = io.BytesIO()
    with zipfile.ZipFile(buf, 'w', zipfile.ZIP_DEFLATED) as zout:
        for it in zin.infolist():
            d = zin.read(it.filename)
            if it.filename == 'META-INF/MANIFEST.MF':
                d = re.sub(rb'Fabric-Loom-Version: [^\r\n]*\r?\n', b'', d)
            elif it.filename.endswith('.jar'):
                d = convert(d)
            zout.writestr(it, d)
    return buf.getvalue()

open(sys.argv[2], 'wb').write(convert(open(sys.argv[1], 'rb').read()))
