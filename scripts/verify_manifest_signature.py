#!/usr/bin/env python3
"""Optional local verifier for a generated content manifest."""
import argparse, base64, json, subprocess, tempfile
from pathlib import Path

p=argparse.ArgumentParser()
p.add_argument('manifest')
p.add_argument('--public-key', default='android/app/src/main/assets/update/content-public-key.der.b64')
a=p.parse_args()
m=json.loads(Path(a.manifest).read_text(encoding='utf-8'))
notes=' '.join(m['releaseNotes'].replace('\n',' ').replace('\r',' ').split())
fields=[str(m['schemaVersion']),m['channel'],m['contentVersion'],str(m['minimumAppVersionCode']),m['packageUrl'],m['sha256'],str(m['sizeBytes']),notes]
payload='\n'.join(fields).encode()
key=base64.b64decode(Path(a.public_key).read_text().strip())
sig=base64.b64decode(m['signature'])
with tempfile.TemporaryDirectory() as d:
    pub=Path(d)/'pub.der'; pub.write_bytes(key)
    pay=Path(d)/'payload'; pay.write_bytes(payload)
    signature=Path(d)/'sig'; signature.write_bytes(sig)
    # Convert the embedded X.509 DER public key to PEM for OpenSSL CLI.
    pem=Path(d)/'pub.pem'
    subprocess.run(['openssl','pkey','-pubin','-inform','DER','-in',str(pub),'-out',str(pem)],check=True)
    subprocess.run(['openssl','dgst','-sha256','-verify',str(pem),'-signature',str(signature),str(pay)],check=True)
print('Manifest signature verified.')
