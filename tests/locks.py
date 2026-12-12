import fcntl
import os
import pathlib
import subprocess
import tempfile

with tempfile.TemporaryDirectory() as tmp:
    path = pathlib.Path(tmp) / 'lock'
    binary = pathlib.Path(tmp) / 'check'
    subprocess.run(['cc','-DHOST_TEST','-Wall','-Werror','apt_lock.c','-o',binary],check=True)
    def owner():
        return int(subprocess.check_output([binary,path]))
    assert owner()==0 and not path.exists()
    with path.open('w') as stream:
        stream.write('unchanged')
        stream.flush()
        fcntl.lockf(stream,fcntl.LOCK_EX)
        assert owner()==os.getpid()
        assert owner()==os.getpid()
    assert owner()==0 and path.read_text()=='unchanged'
    path.rename(path.with_suffix('.orig'))
    path.symlink_to(path.with_suffix('.orig'))
    assert owner()==-1
print('Lock checks OK')
with tempfile.TemporaryDirectory() as tmp:
    path=pathlib.Path(tmp)/'tools.lock'
    binary=pathlib.Path(tmp)/'check'
    subprocess.run(['cc','-DHOST_TEST','-Wall','-Werror','apt_lock.c','-o',binary],check=True)
    def busy():
        return int(subprocess.check_output([binary,path,'tools']))
    assert busy()==0 and not path.exists()
    with path.open('w') as stream:
        fcntl.flock(stream,fcntl.LOCK_EX)
        assert busy()==1
    assert busy()==0
