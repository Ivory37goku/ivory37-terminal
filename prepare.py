from zipfile import ZipFile, ZIP_DEFLATED
import re
with ZipFile('original.zip') as source, ZipFile('assets/bootstrap.zip','w',ZIP_DEFLATED) as out:
    for name in source.namelist():
        data=source.read(name)
        data=re.sub(rb'com\.termux(?!\.dev)',b'com.ivry37',data)
        assert b'/data/data/com.termux/' not in data
        out.writestr(name,data)
    out.write('ivory-dpkg','bin/ivory-dpkg')
    out.write('assets/99ivory','etc/apt/apt.conf.d/99ivory')
    out.write('assets/reparar-ubuntu','bin/reparar-ubuntu')
from shutil import copyfile
copyfile('ivory-dpkg','assets/ivory-dpkg')
