"""Simula la actualización de las seis fichas sin credenciales ni red."""
import json
import os
from pathlib import Path
import runpy
import tempfile
from unittest.mock import patch

source = Path('tools/ivory37_build/estable.py').resolve()
for name in ['gestion-clientes','ivory37-control-laboral','PY','creaciones','ivory37-terminal','ivory37-iptv']:
    repo = 'Ivory37goku/' + name
    release = dict(tag_name='v2.0.2', draft=False, prerelease=False, published_at='2026-01-01T00:00:00Z', assets=[])
    for ext in ['apk','exe','deb','rpm','AppImage']:
        filename = 'prueba.' + ext
        release['assets'].append(dict(name=filename, size=1, state='uploaded', digest='sha256:'+'1'*64,
            browser_download_url=f'https://github.com/{repo}/releases/download/v2.0.2/{filename}'))
    root = Path.cwd()
    with tempfile.TemporaryDirectory() as tmp, patch.dict(os.environ, GITHUB_REPOSITORY=repo):
        try:
            os.chdir(tmp)
            Path('README.md').write_text('# Python Ivory · 2.0.1\n<!-- inicio estable -->\n<!-- fin estable -->')
            full = name not in ('gestion-clientes','ivory37-control-laboral')
            if full:
                Path('descargas').mkdir()
                Path('descargas/catalogo.json').write_text(json.dumps(dict(repository=repo,releases=[])))
            with patch('subprocess.check_output',return_value=json.dumps(release)):
                runpy.run_path(str(source))
            readme = Path('README.md').read_text()
            assert readme.count('/download/v2.0.2/') == 5
            assert readme.startswith('# Python Ivory · 2.0.2') == (name == 'PY')
            assert Path('descargas/SHA256SUMS').exists() == full
        finally:
            os.chdir(root)
print('6 fichas verificadas')
