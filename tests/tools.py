"""Verify the installation plan without changing the host's packages."""
from pathlib import Path
import tempfile
import subprocess
import os

with tempfile.TemporaryDirectory() as tmp:
    root = Path(tmp)
    def mock(name, script):
        p=root/name
        p.write_text('#!/bin/bash\n'+script)
        p.chmod(0o700)
    mock('dpkg-query', '''
if [[ $3 == npm && ! -f $D/installed ]]; then exit 1; fi
echo installed
''')
    mock('apt-get', '''
echo "$*" >> "$D/calls"
if [[ $* == *update* ]]; then exit 0; fi
if [[ $FAIL == yes ]]; then exit 100; fi
touch "$D/installed"
''')
    for exe in 'git curl wget nano python3 pip3 node npm gcc g++ make'.split():
        mock(exe,'exit 0')
    source=Path('assets/dev-tools').read_text().replace('/tmp/ivory-tools.lock',str(root/'lock'))
    def run(fail):
        return subprocess.run(['bash','-s'],input=source,text=True,capture_output=True,
            env=dict(os.environ,D=tmp,FAIL=fail,PATH=tmp+':'+os.environ['PATH']))
    failure=run('yes')
    assert failure.returncode==100 and 'Herramientas verificadas' not in failure.stdout
    assert run('no').returncode==0
    calls=(root/'calls').read_text().splitlines()
    assert len(calls)==4 and calls[-1].endswith(' install npm') and '--no-remove' in calls[-1]
    result=run('no')
    assert result.returncode==0 and 'No se harán descargas' in result.stdout
    assert (root/'calls').read_text().splitlines()==calls
print('Plan de instalación y reintento verificados')
