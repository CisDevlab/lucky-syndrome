"""Publish the editorial tournament decisions made after each studio revision."""
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
names=['พระราชโองการมหาโชค','ท้องพระคลังหยก','ค่ำคืนมงคล','พงศาวดารบัวทอง','ตลาดสวรรค์ 777','ตราประทับดาราชะตา','ท้องพระคลังบัวหยก','สวรรค์เกาลูน','ราชสำนักอั่งเปา','บัญชีทองสวรรค์','ตราผู้พิทักษ์ประตูรัตติกาล','หอราชโองการ','สำนักทะเบียนยมโลก','เทพกำลังติดตามคุณ','ตลาดหยกเหนือเมฆ','โรงมหรสพมังกรทอง']
initial=[[29,21,18,14,8],[24,24,17,13,9],[28,20,16,13,8],[23,21,19,12,9],[26,20,16,13,7],[27,20,17,14,7],[27,24,17,14,9],[29,22,18,13,8],[28,21,16,14,7],[22,25,16,11,9],[25,19,17,13,7],[28,20,19,13,8],[24,20,18,13,7],[24,24,18,13,8],[25,20,16,12,7],[28,19,18,13,6]]
last={1:97,7:96,8:95,12:94,9:89,13:87,14:91,16:88}
places={1:1,7:2,8:3}
final_components={1:[30,24,20,14,9],7:[28,25,19,14,10],8:[30,24,19,14,8],12:[29,23,20,14,8]}
teams=[{'id':f'T{i:02d}','name':n,'initialScore':sum(initial[i-1]),'initialComponents':initial[i-1],'score':last.get(i,sum(initial[i-1])),'finalComponents':final_components.get(i),'place':places.get(i),'eliminated':'ชิงที่สาม' if i==12 else 'รอบ 8 ทีม' if i in [9,13,14,16] else 'รอบ 16 ทีม' if i not in places else None} for i,n in enumerate(names,1)]
def match(a,b,w,sa,sb,reason,adopted):return {'a':f'T{a:02d}','b':f'T{b:02d}','winner':f'T{w:02d}','scoreA':sa,'scoreB':sb,'reason':reason,'adopted':adopted}
rounds=[{'name':'รอบ 16 ทีม','matches':[
match(1,10,1,90,83,'วังทองตรง brief เกมมหาโชคกว่า แต่ T10 อ่านเงินเข้าเหนือกว่า','T01 รับ receipt สีงาช้าง ยอด/ผู้ส่ง/เวลา และ deep link ประวัติ'),
match(2,7,7,87,91,'บัวหยกมีภาพจำและพิธีที่ชัดกว่าบัญชีล้วน','T07 รับ treasury readability และ lock-screen privacy'),
match(3,8,8,85,90,'T08 เปลี่ยนเมืองฮ่องกงเป็นสาส์นจากเทพได้ชัดกว่า','T08 รับเส้นทางเมืองเป็น event timeline'),
match(4,12,12,84,88,'หอราชโองการรักษาความอลังการได้มากกว่าเล่มนิยาย','T12 รับ chapter archive และภาพรางวัลจาก T04'),
match(5,9,9,82,86,'อั่งเปามี focal action ที่ชัดกว่าตลาดหลายแผง','T09 รับชุดสะสมฟรีและรับทั้งหมด'),
match(6,14,14,85,87,'ฟีดเทพตอบการรับข่าวหลายครั้งได้ดีกว่าวงสเตตัส','T14 รับตรา777คงที่แยกจาก buff'),
match(11,13,13,81,82,'ทะเบียนยมโลกมีพื้นที่เรื่องเล่ามากกว่า gate skin','T13 รับประตูโทนอุ่นและถ้อยคำคุ้มครอง'),
match(15,16,16,80,84,'โรงมหรสพมีเอกลักษณ์ HK และบทนิยายเด่นกว่า','T16 รับ gallery วัตถุและประวัติที่มา') ]},
{'name':'รอบ 8 ทีม · หลังปรับแบบ R1','matches':[
match(1,9,1,94,89,'T01 ผสาน spectacle กับ receipt ได้สมดุลกว่า','ตราซองแดงขนาดเล็กและชั้นสะสมแบบเลือกเปิด'),
match(7,13,7,94,87,'T07 ใช้งานซ้ำทั้งวันได้สบายกว่าโดยยังมีพิธีใหญ่','ประตูผู้พิทักษ์อบอุ่นเป็น rare skin'),
match(8,14,8,93,91,'T08 มีภาพจำฮ่องกงเด่นกว่าและทำ feed ได้ใกล้กัน','ช่องสาส์นตามเทพและแยก777จากพรหมดอายุ'),
match(12,16,12,92,88,'หอเก็บเรื่องย้อนอ่านง่ายกว่าโปสเตอร์และม่าน','ม่านเฉพาะเรื่อง once พร้อม prop thumbnails') ]},
{'name':'รอบรองชนะเลิศ · หลังปรับแบบ R2','matches':[
match(1,12,1,96,94,'T01 รับเงินถี่ได้กระชับกว่าและพิธีตำนานสั้นกว่า','chapter snapshot และ provenance ของ T12 โดยหน้าแรกยังสั้น'),
match(7,8,7,96,95,'T07 อ่านต่อเนื่องง่ายกว่า ส่วน T08 ชนะด้านกลิ่นอายฮ่องกง','ตราประจำเทพและข้อความสั้น 3 ใบบนหน้าแรก') ]},
{'name':'ชิงอันดับสาม','matches':[match(8,12,8,95,94,'สวรรค์เกาลูนเป็นทางเลือกที่ต่างจากวังทอง และตรง notification-first กว่า','ไม่มีการปรับระหว่างรอบหลังแพ้; หลังชนะเก็บ chapter view เป็น backlog') ]},
{'name':'รอบชิงชนะเลิศ · หลังปรับแบบ R3','matches':[match(1,7,1,97,96,'โจทย์ให้น้ำหนักเกมทองอลังการและระบบ light novel; T01 ชัดกว่าเล็กน้อย ขณะที่ T07 เหมาะกับใช้ทั้งวันมากที่สุด','เก็บ balance privacy และจังหวะนุ่มจาก T07 เป็น shared design system ไม่เปลี่ยนธีมหลัก') ]}]
for i,t in enumerate(teams):assert sum(initial[i])==t['initialScore']
for t in teams:
 if t['finalComponents']:assert sum(t['finalComponents'])==t['score']
out={'method':'Editorial concept tournament by root agent, 16 entries authored by 3 studio agents; not independent human teams or user testing. Revisions read before next-round judgments.','date':'2026-12-09','rubric':[{'criterion':'ภาพจำทองมงคล / HK / ตรง brief','max':30},{'criterion':'แจ้งเตือนและอ่านซ้ำระหว่างวัน','max':25},{'criterion':'light novel และเหตุการณ์ไม่ซ้ำ','max':20},{'criterion':'แอนิเมชันและความเป็นไปได้','max':15},{'criterion':'การอ่าน/เข้าถึง/ใช้มือเดียว','max':10}],'teams':teams,'rounds':rounds}
(ROOT/'design/tournament/results.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
lines=['# Lucky Syndrome — Tournament 16 → 3','', 'วันที่ 9 ธันวาคม 2026 · รอบแนวคิดและ refinement ก่อนพัฒนาแอปจริง','', '## วิธีแข่งขันและข้อจำกัด','',out['method'],'','ใช้ 3 สตูดิโอเอเจนต์สร้างข้อเสนอแยกกัน 16 ทีมแนวคิด: A ดูแล T01–T06, B ดูแล T07–T11, C ดูแล T12–T16. ผู้กำกับงานอ่านแบบและตัดสินคู่แข่งขัน จากนั้นส่งผลกลับให้สตูดิโอปรับผู้ชนะก่อนประเมินรอบถัดไปจริง. ไม่ใช่เอเจนต์อิสระ 16 ตัว ไม่มีผู้ใช้จริงหรือกรรมการมนุษย์ 16 ทีม. คะแนนเป็นเครื่องมือจัดอันดับตาม brief ไม่ใช่ความน่าจะเป็นสำเร็จหรือผล benchmark. ความต่าง 1–2 คะแนนควรใช้เป็นเหตุผลอภิปราย ไม่ใช่ความแม่นยำเชิงสถิติ.','', '16 ชุดรอบแรกเป็น design briefs; 3 อันดับสุดท้ายถูกทำเป็น interactive preview. ความสามารถบางข้อใน refinement เช่น native privacy, archive chapter grouping, expiry และ 3D gallery เป็นข้อกำหนด production ยังไม่ได้ทำทั้งหมดในเว็บพรีวิว.','', '## เกณฑ์ 100 คะแนน','']
lines += [f"- {r['criterion']}: {r['max']}" for r in out['rubric']]
lines += ['', '## ผู้เข้าร่วมและคะแนน', '', '| ทีม | แนวคิด | รอบแรก | คะแนนล่าสุด | ผล |','|---|---|---:|---:|---|']
for t in teams:lines.append(f"| {t['id']} | {t['name']} | {t['initialScore']} | {t['score']} | {'อันดับ '+str(t['place']) if t['place'] else t['eliminated']} |")
for r in rounds:
 lines+=['',f"## {r['name']}",'','| คู่ / คะแนน | ผู้ชนะ | เหตุผล | แนวคิดที่นำไปใช้ |','|---|---|---|---|']
 for m in r['matches']:lines.append(f"| {m['a']} {m['scoreA']} : {m['scoreB']} {m['b']} | {m['winner']} | {m['reason']} | {m['adopted']} |")
lines+=['','## บันทึกที่ตรวจสอบได้','','- [Studio A initial](studio-a.md) → [R1/R2/R3](studio-a-revisions.md)','- [Studio B initial](studio-b.md) → [R1/R2/R3](studio-b-revisions.md)','- [Studio C initial](studio-c.md) → [R1/R2](studio-c-revisions.md)','- [Machine-readable scores](results.json) รวม components รอบแรก และรอบสุดท้ายของ top 4','','## ข้อเสนอหลังแข่ง','','ใช้ **T01 Imperial Fortune** เป็นแกน MVP. เก็บ **T07 Jade Lotus Treasury** เป็น skin สงบและ **T08 Kowloon Afterglow** เป็น skin ฮ่องกงร่วมสมัย; ทั้งสามใช้ event/ledger/notification engine เดียว. การคัด 3 แบบไม่ต้องสร้าง 3 แอป.','', 'หลังรอบชิงไม่มีการแก้คะแนนย้อนหลังจากการยืมไอเดียครั้งสุดท้าย. สกรีนช็อตและพรีวิวเป็นการทำภาพให้ทิศทางที่เลือกเห็นจริง ไม่ใช่หลักฐานว่า native notification หรือ 120fps ผ่านการทดสอบแล้ว.']
(ROOT/'design/tournament/TOURNAMENT.md').write_text('\n'.join(lines)+'\n')
print('16 teams,',sum(len(r['matches']) for r in rounds),'matches, 3 finalists')
