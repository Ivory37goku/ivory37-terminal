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
if [[ $* == *--reinstall* ]]; then touch "$D/pip-repaired"; fi
if [[ $* == *update* ]]; then exit 0; fi
if [[ $FAIL == yes ]]; then exit 100; fi
if [[ $* == *--fix-broken* ]]; then touch "$D/fixed"; fi
touch "$D/installed"
''')
    for exe in 'git curl wget nano python3 pip3 node npm gcc g++ make'.split():
        mock(exe,'exit 0')
    mock('python3', """
if [[ $FAIL == pip && ! -f $D/pip-repaired ]]; then exit 1; fi
exit 0
""")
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
    assert run('pip').returncode==0
    assert (root/'pip-repaired').exists()
    assert '--reinstall install python3-pip' in (root/'calls').read_text()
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

# Use a fake PRoot process to exercise actual wrapper exit codes and log rotation.
with tempfile.TemporaryDirectory() as tmp:
    base=Path(tmp)/'ivory'
    root=base/'noble'
    prefix=Path(tmp)/'usr'
    for folder in [root/'usr/bin',root/'etc',prefix]:
        folder.mkdir(parents=True)
    for exe in [root/'usr/bin/bash',root/'usr/bin/apt-get',base/'resolve']:
        exe.write_text('#!/bin/bash\nexit 0\n')
        exe.chmod(0o700)
    for f in [root/'etc/hosts',base/'resolv.conf',base/'dev-tools',base/'python-env']:
        f.touch()
    proot=base/'proot'
    proot.write_text('''#!/bin/bash
if [[ ${!#} == -s ]]; then
    if [[ -f $HOME/second ]]; then echo "failed pip"; exit 42; fi
    if [[ $FAIL == apt ]]; then echo "failed apt"; exit 100; fi
    touch "$HOME/second"
fi
exit 0
''')
    proot.chmod(0o700)
    def use(mode,fail):
        return subprocess.run(['bash','assets/ubuntu',mode],text=True,capture_output=True,
            env=dict(os.environ,HOME=tmp,PREFIX=str(prefix),FAIL=fail))
    log=Path(tmp)/'ivory-ubuntu-error.log'
    for fail,code in [('apt',100),('pip',42)]:
        result=use('--tools',fail)
        assert result.returncode==code, result
        assert (base/'tools-state').read_text().endswith(' error\n')
        assert use('--check','').returncode==0
        assert 'failed '+fail in log.read_text()
print('Errores de APT y pip conservados')
