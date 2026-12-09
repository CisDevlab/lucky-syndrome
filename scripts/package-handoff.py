"""Build a portable pre-production archive and asset integrity manifest."""
from pathlib import Path
import hashlib,json,zipfile,struct
ROOT=Path(__file__).resolve().parents[1]
entries=[]
for p in sorted((ROOT/'assets').rglob('*')):
 if not p.is_file() or p.name in ['manifest.json','.DS_Store'] and p.parent==ROOT/'assets':continue
 data=p.read_bytes();row={'path':str(p.relative_to(ROOT)),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
 if p.suffix=='.png':row['dimensions']=list(struct.unpack('>II',data[16:24]))
 entries.append(row)
(ROOT/'assets/manifest.json').write_text(json.dumps({'date':'2026-12-09','files':entries,'provenance':'See assets/README.md and assets/art/prompts.json; all project-bound originals copied into workspace.'},ensure_ascii=False,indent=2)+'\n')
out=ROOT/'output';out.mkdir(exist_ok=True)
archive=out/'lucky-syndrome-design-kit.zip'
with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for folder in ['assets','content','design','docs','preview','scripts']:
  for p in sorted((ROOT/folder).rglob('*')):
   if p.is_file() and not any(x in ['__pycache__','.DS_Store'] for x in p.parts):z.write(p,Path('lucky-syndrome')/p.relative_to(ROOT))
 z.write(ROOT/'README.md','lucky-syndrome/README.md')
print(archive)
print(f'{archive.stat().st_size/1024/1024:.1f} MiB')
