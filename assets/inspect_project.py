"""Read source as data. Never import or execute the selected project."""
import ast, json, os, sys, pathlib, importlib.metadata as meta
from importlib.machinery import PathFinder

CATALOG = {
    'requests':'requests','bs4':'beautifulsoup4','PIL':'Pillow','yaml':'PyYAML',
    'cv2':'opencv-python-headless','flask':'Flask','numpy':'numpy','pandas':'pandas',
    'httpx':'httpx','rich':'rich','openpyxl':'openpyxl','tqdm':'tqdm','aiohttp':'aiohttp',
    'fastapi':'fastapi','uvicorn':'uvicorn','matplotlib':'matplotlib','scipy':'scipy',
    'dotenv':'python-dotenv','sklearn':'scikit-learn','dateutil':'python-dateutil',
    'xlsxwriter':'XlsxWriter','reportlab':'reportlab','pypdf':'pypdf','pytest':'pytest',
    'click':'click','pydantic':'pydantic','paramiko':'paramiko','jinja2':'Jinja2',
    'django':'Django','sqlalchemy':'SQLAlchemy','lxml':'lxml','plotly':'plotly'
}

def inspect(path):
    path=pathlib.Path(path)
    if path.stat().st_size>262144:
        raise ValueError('Archivo de más de 256 KiB')
    raw=path.read_bytes()
    info=dict(version=sys.version.split()[0],prefix=sys.prefix, warnings=[],missing=[],unknown=[],ok=[],standard=[],local=[],line=0)
    if b'\r\n' in raw:info['warnings'].append('Finales de línea de Windows (CRLF). Python puede leerlos.')
    if b'\\Users\\' in raw or b'C:/' in raw:info['warnings'].append('Comprueba las rutas de Windows.')
    try:
        tree=ast.parse(raw,filename=str(path))
        compile(tree,str(path),'exec')
    except SyntaxError as e:
        info.update(error=type(e).__name__+' · '+e.msg,line=e.lineno or 1)
        return info
    imports=set()
    for node in ast.walk(tree):
        if isinstance(node,ast.Import):
            imports.update(x.name.split('.')[0] for x in node.names)
        if isinstance(node,ast.ImportFrom) and node.level==0 and node.module:
            imports.add(node.module.split('.')[0])
    for name in sorted(imports):
        if name in ('win32api','winreg','msvcrt','winsound','win32com'):
            info['warnings'].append(name+' requiere Windows.')
        if name in ('tkinter','PyQt5','PyQt6','kivy'):info['warnings'].append(name+' puede necesitar un servidor gráfico.')
        if (path.parent/(name+'.py')).exists() or (path.parent/name).is_dir():info['local'].append(name)
        elif name in sys.builtin_module_names or PathFinder.find_spec(name) is not None:
            info['standard' if name in sys.stdlib_module_names else 'ok'].append(name)
        elif name in CATALOG:info['missing'].append(CATALOG[name])
        else:info['unknown'].append(name)
    return info

if __name__=='__main__':
    try:
        data=inspect(sys.argv[1]) if len(sys.argv)>1 else dict(version=sys.version.split()[0],prefix=sys.prefix,packages=sorted(set(d.metadata['Name']+' '+d.version for d in meta.distributions() if d.metadata['Name']),key=str.lower))
    except Exception as exc:data=dict(error=str(exc)[:300])
    print('IVORY_RESULT='+json.dumps(data,ensure_ascii=True))
