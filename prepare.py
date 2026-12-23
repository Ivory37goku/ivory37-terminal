from base64 import b64encode
from hashlib import md5, sha256

# dpkg exige MD5 en .md5sums. La integridad del ZIP se verifica por SHA-256.
from pathlib import Path
import re
from shutil import copyfile
from zipfile import ZipFile, ZIP_DEFLATED

PREFIX = "data/data/com.ivry37/files/usr/"


def adapt(data):
    data = re.sub(rb'com\.termux(?!\.dev)', b'com.ivry37', data)
    if b'/data/data/com.termux/' in data:
        raise ValueError('Ruta de Termux sin adaptar')
    return data


def package_versions(status):
    for block in status.decode().split('\n\n'):
        fields = dict(line.split(': ', 1) for line in block.splitlines()
                      if ': ' in line and not line.startswith(' '))
        if 'Package' in fields:
            yield fields['Package'], fields['Version']


def manifest(data, original, adapted):
    for line in data.decode().splitlines():
        digest, path = line.split('  ', 1)
        if not path.startswith(PREFIX):
            raise ValueError(path)
        key = path[len(PREFIX):]
        if original[key] != digest:
            raise ValueError('Suma de origen incorrecta para ' + key)
        yield f'{adapted[key]}  {path}\n'


def prepare():
    with ZipFile('original.zip') as source, ZipFile('assets/bootstrap.zip','w',ZIP_DEFLATED) as out:
        versions = dict(package_versions(source.read('var/lib/dpkg/status')))
        original, adapted, manifests = {}, {}, {}
        for name in source.namelist():
            raw = source.read(name)
            data = adapt(raw)
            if name.startswith('var/lib/dpkg/info/') and name.endswith('.md5sums'):
                manifests[name] = data
                continue
            original[name] = md5(raw, usedforsecurity=False).hexdigest()
            adapted[name] = md5(data, usedforsecurity=False).hexdigest()
            out.writestr(name, data)
        # Match the exact, pre-1.19 metadata. Never trust installed payloads as a baseline.
        with open('assets/ivory-sums.tsv', 'w', encoding='ascii') as migration:
            for name, old in manifests.items():
                new = ''.join(manifest(old, original, adapted)).encode()
                out.writestr(name, new)
                if old != new:
                    package = Path(name).name[:-len('.md5sums')]
                    print(package, versions[package], sha256(old).hexdigest(),
                          b64encode(new).decode(), sep='\t', file=migration)
        out.write('ivory-dpkg','bin/ivory-dpkg')
        out.write('assets/99ivory','etc/apt/apt.conf.d/99ivory')
        out.write('assets/reparar-ubuntu','bin/reparar-ubuntu')
    digest = sha256(Path('assets/bootstrap.zip').read_bytes()).hexdigest()
    Path('out').mkdir(exist_ok=True)
    Path('out/bootstrap.sha256').write_text(digest + '  assets/bootstrap.zip\n')
    copyfile('ivory-dpkg','assets/ivory-dpkg')


if __name__ == '__main__':
    prepare()
