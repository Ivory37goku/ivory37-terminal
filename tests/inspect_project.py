from pathlib import Path
import tempfile, subprocess, sys, json
with tempfile.TemporaryDirectory() as d:
    p=Path(d)/'app.py'
    def inspect(code):
        p.write_text(code)
        out=subprocess.check_output([sys.executable,'-IS','-c',Path('assets/inspect_project.py').read_text(),str(p)],text=True)
        return json.loads(out.split('IVORY_RESULT=')[1])
    (p.parent/'local.py').write_text('raise RuntimeError')
    r=inspect('import json, sys, requests, local, no_idea\nfrom PIL import Image\nraise Exception()')
    assert set(r['missing'])=={'requests','Pillow'} and r['unknown']==['no_idea']
    assert r['local']==['local'] and 'sys' in r['standard']
    assert inspect('x=1\nif True\n')['line']==2
    assert inspect('import winreg')['warnings']
    assert inspect('return 0')['error']
    print('Análisis sin ejecución verificado')
