import subprocess
lines=subprocess.check_output(['readelf','-Ws','proot/src/loader/loader'],text=True).splitlines()
sym={row[-1]:int(row[1],16) for row in map(str.split,lines) if len(row)>7 and row[0].endswith(':') and row[0][0].isdigit()}
open('proot/src/loader/loader-info.c','w').write('#include <unistd.h>\nconst ssize_t offset_to_pokedata_workaround=%d;\n'%(sym['pokedata_workaround']-sym['_start']))
