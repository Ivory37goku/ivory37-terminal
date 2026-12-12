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
    mock('dpkg', '''
echo "$*" >> "$D/dpkg-events"
if [[ $1 == --audit ]]; then
    if [[ $FAIL == audit ]]; then echo 'unfinished'; fi
    exit 0
fi
if [[ $FAIL == busy && ! -e $D/retry ]]; then
    touch "$D/retry"
    echo 'dpkg frontend lock was locked by another process'
    exit 2
fi
if [[ $FAIL == broken && ! -e $D/fixed ]]; then exit 1; fi
if [[ $FAIL == fatal ]]; then exit 2; fi
exit 0
''')
    mock('sleep','exit 0')
    mock('dpkg-query', '''
if [[ $2 == *Status-Abbrev* ]]; then
    if [[ $FAIL == repair || $FAIL == offline ]]; then
        printf 'iUR\tnode-negotiator\t0.6.3\nii \tgit\t1.0\n'
    fi
    exit 0
fi
if [[ $3 == npm && ! -f $D/installed ]]; then exit 1; fi
echo installed
''')
    mock('apt-get', '''
echo "$*" >> "$D/calls"
if [[ $* == *download* ]]; then
    if [[ $FAIL == offline ]]; then exit 100; fi
    touch node-negotiator.deb
    exit 0
fi
if [[ $* == *update* ]]; then exit 0; fi
if [[ $FAIL == yes ]]; then exit 100; fi
if [[ $* == *--fix-broken* ]]; then touch "$D/fixed"; fi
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
    assert run('fatal').returncode==2
    assert run('busy').returncode==0 and (root/'retry').exists()
    assert run('audit').returncode!=0
    assert run('broken').returncode==0 and (root/'fixed').exists()
    assert '--no-remove' in (root/'calls').read_text().splitlines()[-1]
    assert (root/'dpkg-events').read_text().startswith('--force-confold --configure -a')
    events=root/'dpkg-events'
    events.write_text('')
    assert run('offline').returncode==100 and not events.read_text()
    assert run('repair').returncode==0
    assert (root/'calls').read_text().splitlines()[-1].endswith(' download node-negotiator=0.6.3')
    assert events.read_text().splitlines()[:2]==[
        '--force-confold --unpack ./node-negotiator.deb','--force-confold --configure -a']
print('Plan de instalación y reintento verificados')
