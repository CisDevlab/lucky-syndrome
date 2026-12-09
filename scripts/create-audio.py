"""Original synthesized preview cues. No samples or third-party recordings."""
import math, wave, struct
from pathlib import Path
OUT=Path(__file__).resolve().parents[1]/'assets'/'audio'
OUT.mkdir(parents=True,exist_ok=True)
RATE=44100
cues={
 'fortune-chime':(.9,[(0,880,.22),(.14,1320,.20),(.28,1760,.15)]),
 'lotus-bell':(1.5,[(0,523.25,.20),(.20,783.99,.15),(.4,1046.5,.12)]),
 'treasury-reveal':(2.4,[(0,261.63,.20),(.27,392,.16),(.5,523.25,.18),(.8,783.99,.13),(1.1,1046.5,.12)])}
for name,(duration,notes) in cues.items():
 data=[]
 for i in range(int(RATE*duration)):
  t=i/RATE; sample=0
  for start,freq,amp in notes:
   elapsed=t-start
   if elapsed>=0:
    envelope=min(1,elapsed/.009)*math.exp(-elapsed*4.4)
    sample+=amp*envelope*(math.sin(2*math.pi*freq*elapsed)+.25*math.sin(2*math.pi*freq*2.76*elapsed))
  sample*=min(1,(duration-t)/.04)
  data.append(struct.pack('<h',int(max(-.9,min(.9,sample))*32767)))
 with wave.open(str(OUT/f'{name}.wav'),'wb') as out:
  out.setnchannels(1);out.setsampwidth(2);out.setframerate(RATE);out.writeframes(b''.join(data))
 print(name,duration)
