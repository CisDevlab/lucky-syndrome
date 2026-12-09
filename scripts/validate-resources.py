"""Validate the handoff's data/asset references without installing dependencies."""
import json, re, wave, hashlib
from pathlib import Path
from collections import Counter
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
read=lambda p:json.loads((ROOT/p).read_text())
events=read('content/events.json');patrons=read('content/patrons.json');patterns=read('content/notification-patterns.json');tournament=read('design/tournament/results.json')
assert len(events)==137 and len(patrons)==10 and len(patterns)==12
assert len({e['id'] for e in events})==len(events)
assert len({e['uniqueKey'] for e in events})==len(events)
ids={e['id'] for e in events};patron_ids={p['id'] for p in patrons}
by_id={e['id']:e for e in events}
for e in events:
 assert e['patronId'] in patron_ids,e['id']
 assert e['repeatPolicy'] in ['once','cooldown']
 assert e['cooldownDays']==0 if e['repeatPolicy']=='once' else e['cooldownDays']>0
 assert not any(term in e['notification']['title']+e['notification']['body'] for term in ('บาทจำลอง','เหตุการณ์จำลอง')),e['id']
 assert '{sender}' not in e['notification']['body'] or e['category']=='money'
 for ref in e.get('followUpIds',[])+e.get('prerequisiteEventIds',[]):assert ref in ids,(e['id'],ref)
 if e['reward']['type']=='currency':
  assert isinstance(e['reward']['amount'],int) and e['reward']['amount']>0
  assert e['reward']['unit']=='บาทจำลอง'
 assert not re.search(r'KPLUS|K PLUS|กสิกร',e['notification']['title']+e['notification']['body'])
def visit(id,path):
 assert id not in path,('Followup cycle',id)
 for ref in by_id[id].get('followUpIds',[]):visit(ref,path+[id])
for id in ids:visit(id,[])
assert by_id['MET-001']['prerequisiteEventIds']==['INH-001']
assert by_id['MET-001']['followUpDelayHours']==24
assert by_id['MET-001']['reward']['type']=='story'
for p in patterns:assert p['osAnimation'] is False and not any(term in p['title']+p['body']+p['privacyBody'] for term in ('บาทจำลอง','เหตุการณ์จำลอง'))
manifest=read('assets/vector/manifest.json')
assert len(manifest['assets'])==19
for a in manifest['assets']:
 path=ROOT/a['path'];assert path.exists(),path
 svg=ET.parse(path).getroot();assert svg.attrib['viewBox']==a['viewBox']
assert len(tournament['teams'])==16
assert sum(len(r['matches']) for r in tournament['rounds'])==16
assert sorted(t['place'] for t in tournament['teams'] if t['place'])==[1,2,3]
for team in tournament['teams']:
 assert sum(team['initialComponents'])==team['initialScore']
 if team['finalComponents']:assert sum(team['finalComponents'])==team['score']
for n,duration in [('fortune-chime',.9),('lotus-bell',1.5),('treasury-reveal',2.4)]:
 with wave.open(str(ROOT/f'assets/audio/{n}.wav')) as f:
  assert f.getnchannels()==1 and f.getsampwidth()==2 and f.getframerate()==44100
  assert abs(f.getnframes()/f.getframerate()-duration)<.01
for html in (ROOT/'preview').glob('*.html'):
 for link in re.findall(r'(?:src|href)="([^"]+)"',html.read_text()):
  if link.startswith(('http','data:','#')):continue
  path=(html.parent/link.split('#')[0].split('?')[0]).resolve()
  assert path.exists(),(html.name,link)
assert len(list((ROOT/'assets/fonts').glob('*.ttf')))==3
assert 'SIL OPEN FONT LICENSE' in (ROOT/'assets/fonts/OFL.txt').read_text()
print('PASS: 137 events / 10 patrons / 12 notification patterns')
print('PASS: IDs, once/cooldown, followups, 24-hour inheritance prerequisite, currency, notification copy')
print('PASS: 19 SVGs, 3 WAV cues, 3 TTFs + OFL, all static HTML local links')
print('PASS: 16 teams / 16 matches / scores / top 3')
print('Categories:',dict(Counter(e['category'] for e in events)))
