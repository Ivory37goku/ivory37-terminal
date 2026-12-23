"""Verify every transformed checksum, migration guard and a real synthetic .deb."""
import hashlib
import os
from pathlib import Path
import subprocess as sp
import tempfile
import zipfile

prefix='data/data/com.ivry37/files/usr/'
with tempfile.TemporaryDirectory() as work:
    tmp=Path(work)
    db=tmp/'db'
    (db/'info').mkdir(parents=True)
    with zipfile.ZipFile('assets/bootstrap.zip') as archive, zipfile.ZipFile('original.zip') as original:
        checked=0
        (db/'status').write_bytes(archive.read('var/lib/dpkg/status'))
        for name in archive.namelist():
            if not name.endswith('.md5sums'):
                continue
            for line in archive.read(name).decode().splitlines():
                digest, path=line.split('  ',1)
                assert path.startswith(prefix)
                assert hashlib.md5(archive.read(path[len(prefix):]), usedforsecurity=False).hexdigest()==digest,path
                checked+=1
            old=original.read(name).replace(b'com.termux',b'com.ivry37')
            (db/'info'/Path(name).name).write_bytes(old)
        assert checked>3000
        print(f'{checked} sumas del entorno base verificadas')
        # Exercise the production Java implementation with Android assets supplied by a stub.
        (tmp/'AssetManager.java').write_text('''package android.content.res;
            public class AssetManager {
                public java.io.InputStream open(String path)throws java.io.IOException {
                    return new java.io.FileInputStream("assets/"+path);
                }
            }''')
        (tmp/'Migrate.java').write_text('''package com.ivry37;
            public class Migrate {
                public static void main(String[] args)throws Exception {
                    BootstrapSums.migrate(new java.io.File(args[0]),new android.content.res.AssetManager());
                }
            }''')
        sp.run(['javac','--release','8','-d',tmp,tmp/'AssetManager.java',tmp/'Migrate.java','BootstrapSums.java'],check=True)
        usr=tmp/'usr'
        (usr/'var/lib').mkdir(parents=True)
        db=db.rename(usr/'var/lib/dpkg')
        custom=db/'info/apt.md5sums'
        custom.write_bytes(b'local changes')
        for _ in range(2):
            sp.run(['java','-cp',tmp,'com.ivry37.Migrate',usr],check=True)
        assert custom.read_bytes()==b'local changes'
        for meta in (db/'info').glob('*.md5sums'):
            if meta!=custom:
                assert meta.read_bytes()==archive.read('var/lib/dpkg/info/'+meta.name),meta
    tree=tmp/'package'
    (tree/'DEBIAN').mkdir(parents=True)
    (tree/"DEBIAN").chmod(0o755)
    (tree/'DEBIAN/control').write_text('Package: example\nVersion: 1\nArchitecture: all\nMaintainer: Test <test@example.com>\nDescription: Example\n')
    path='data/data/com.termux/files/usr/bin/test script'
    payload=tree/path
    payload.parent.mkdir(parents=True)
    payload.write_bytes(b'#!/data/data/com.termux/files/usr/bin/bash\n')
    (tree/'DEBIAN/md5sums').write_text(hashlib.md5(payload.read_bytes(), usedforsecurity=False).hexdigest()+'  '+path+'\n')
    sp.run(['dpkg-deb','--root-owner-group','-b',tree,tmp/'example.deb'],check=True)
    # Stub dpkg to unpack into a throwaway folder. Never install on the host.
    fake=tmp/'dpkg'
    fake.write_text('#!/bin/bash\nexec dpkg-deb -R "$2" "$TMPDIR/result"\n')
    fake.chmod(0o700)
    env=dict(os.environ,TMPDIR=work,PATH=work+':'+os.environ['PATH'])
    sp.run(['bash','ivory-dpkg','--unpack',tmp/'example.deb'],env=env,check=True)
    sp.run(['md5sum','-c','DEBIAN/md5sums'],cwd=tmp/'result',check=True)
    assert (tmp/'result'/prefix/'bin/test script').read_bytes().startswith(b'#!/data/data/com.ivry37/')
