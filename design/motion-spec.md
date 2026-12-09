# Motion direction · โชคมาถึง ไม่ใช่แค่ตัวเลขเพิ่ม

## หลักร่วม

ให้ความอลังการตามชั้นของเหตุการณ์: เงินเข้าธรรมดาสั้นและอ่านได้ทันที; เรื่องตำนานมีฉากพิธีเต็ม; เมื่อเปิดดูย้อนหลังเล่นซ้ำได้โดยไม่ให้รางวัลซ้ำ. รางวัลลง ledger ก่อน motion และปุ่มข้าม/ปิดมีตั้งแต่เริ่ม. เสียงต้องเปิดโดยผู้ใช้. ไม่มีภาพกะพริบถี่ ไม่มี negative pressure เมื่อไม่ได้กลับเข้าแอป

## Storyboards ที่ส่งมอบ

| ลำดับ | เหตุการณ์ | จังหวะ proposed native | ภาพ/เสียง |
|---|---|---|---|
| Imperial money receipt | เงินเข้า | แถวขึ้น 160ms → ตราซอง 200ms → settle จบ480ms | ingot / red-envelope; fortune-chime |
| Imperial legendary | เปิดคลัง | seal220 → door650 → receipt350 → hold380 =1600ms | imperial-treasury, brand-seal, treasure-chest; treasury-reveal |
| Imperial one-shot chapter | มรดก | แสงประตู → ภาพรางวัล → ชื่อบท; ≤1.6s | villa/stock-certificate; deep link บทเดิม |
| Jade daily transfer | รับทรัพย์ | ขอบหยกไหล420ms; ตัวเลขสุดท้ายอ่านได้ตั้งแต่ต้น | jade-pendant, ingot |
| Jade lotus opening | กวนอิมเปิดคลัง | กลีบบัว220 → แสง430 → หยก450 → ฝุ่น700 =1800ms | jade-sanctuary, lotus; lotus-bell |
| Jade guardian | พรคุ้มครอง | guardian door400 → seal300 → settle400 =1100ms | guardian-seal / warm gold |
| Harbour dispatch | สาส์นใหม่ | skyline300 → การ์ด180 → ยอด180 =660ms | fortune-harbour, lantern |
| Harbour legendary | มังกรส่งทรัพย์ | golden trace500 → spotlight450 → letter450 =1400ms | dragon-ornament, scroll |
| Buff arrival | สถานะใหม่ | patron ray450 → rune350 → label180 =980ms | blessing-star; แยก777จาก expiry |
| Collection completion | ครบชุดฟรี | item slot350 → fan unfold550 → golden hold600 =1500ms | 8 items จาก inventory ไม่มีค่าจ่ายเพื่อสุ่ม |
| History replay | อ่านย้อนหลัง | crossfade120ms; full replay เป็นปุ่มรอง | snapshot เดิม ไม่มี grant ใหม่ |
| Reduced motion | ทุกประเภท | fade0–150ms / static reward | ไม่มี particle, parallax, spinning, count-up |

เวลาเป็น **เป้าหมายออกแบบ** สำหรับ native; ยังไม่มีการวัด frame time บน S26 Ultra จริง

## สิ่งที่รันได้แล้วในเว็บพรีวิว

- Imperial: ประตูสองซีกแยกออก เผยวงแหวนและสมบัติ
- Jade: aura สีหยกและวงกลีบบัวขยาย เผยพร
- Harbour: เส้นแสงกวาดผ่านฉากเมืองและวงตราทอง
- Common/uncommon: reveal ขนาดย่อ 480ms และไม่เปิดประตูใหญ่
- อนุภาค one-shot สูงสุด 16, ไม่มี idle loop; sound cues 3 ไฟล์; reduce-motion switch และ OS media query
- toast รูปแบบ notification เลื่อนเข้าภายใน mock phone; **ไม่ใช่ Android system animation**

ฉากไม่เท่ากับ final native rig: ภาพเป็นแผ่นเดียว, ไม่มี skeletal animation/Rive/Lottie, ไม่ได้ทำ morph หรือ dragon character rig. แผน native ทำ 2.5D layering ก่อนพิจารณา 3D; ใช้ Compose animation และ render layer ที่เหมาะสมหลังทดสอบ profiler

## Performance และการอ่าน

- อุปกรณ์รองรับสูงสุด120Hz แต่เริ่ม acceptance ที่60fps stable (frame budget16.7ms); high mode120Hz budget8.3ms เป็นเป้าหมายที่ต้องวัด
- ลด particle ตาม battery saver/thermal state; offscreen/background หยุด drawing/audio
- scale text200% ต้องยังเห็นรางวัลและปุ่มปิด; motion ไม่เป็นวิธีเดียวที่สื่อว่ารับของแล้ว
- ใช้ transform/opacity เป็นหลักใน preview; gold bloom ไม่ครอบข้อความอ่านจริง; ไม่มี autoplay sound
- จำนวนเงินอ่านได้ตลอด ไม่บังคับรอ count-up หลายล้านหรือแอนิเมชันจบ

## Haptic proposal

เงินเข้าใช้ tick เดี่ยว; rare ใช้ soft double; legendary ใช้ ramp สั้นครั้งเดียวที่ stamp. เคารพ system haptic setting และ user toggle; พรีวิวเว็บยังไม่ส่ง haptic. กำหนด waveform/amplitude ตาม API ที่เครื่องรองรับใน device spike
