"""Run both PTY startup commands against mock guest and recovery executables."""
from pathlib import Path
import re
import subprocess
import tempfile

source = Path("pty.rs").read_text()
commands = re.findall(r's!\("(ubuntu[^"]*exec bash --login -i)"\)', source)
assert len(commands) == 2
with tempfile.TemporaryDirectory() as folder:
    for name, body in (("ubuntu", 'echo "guest:$*"\nexit "$CODE"'),
                       ("bash", 'echo "recovery:$*"')):
        p = Path(folder) / name
        p.write_text("#!/bin/sh\n" + body + "\n")
        p.chmod(0o700)
    for command, args in zip(commands, ("--tools", "")):
        for code in (0, 1, 127):
            result = subprocess.run(["/bin/bash", "-c", command],
                                    env={"PATH":folder, "CODE":str(code)},
                                    text=True, capture_output=True, timeout=5, check=True)
            assert result.stdout.splitlines() == ["guest:"+args, "recovery:--login -i"]
print("Inicio normal, instalación y recuperación comprobados")
