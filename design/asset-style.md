# Lucky Syndrome · Vector asset and visual material guide

## ขอบเขตชุดไฟล์

ชุดนี้เป็น SVG ต้นฉบับ 19 ชิ้นที่สร้างสำหรับโปรเจกต์ ไม่มีไฟล์จากธนาคารจริงหรือวัดจริง ดู [manifest](../assets/vector/manifest.json) สำหรับ ID, viewBox, หน้าที่และ provenance. สิทธิ์เผยแพร่ต่อให้เจ้าของโปรเจกต์กำหนด; ไม่อ้างว่าทรัพยากรบุคคลที่สามเป็น public domain.

ภาพ wallpaper และภาพฉากเป็นคนละชั้นกับชุดเวกเตอร์นี้ เวกเตอร์ใช้กับเครื่องหมาย UI, reward object, กรอบและ ornament; ไม่ใช้แทนภาพ painterly ที่ต้องการความอลังการ.

## Visual materials

| Material | Tokens | งานที่ใช้ |
|---|---|---|
| Gold bevel | `#FFF0BB`, `#EBC56D`, `#AC7534`, `#F1D28B` | เหรียญ ขอบทรัพย์สิน ปุ่มรับพร |
| Jade | `#79B99C`, `#2F7860`, `#124637` | บัว เครื่องราง guardian, treasury |
| Scarlet lacquer | `#B13639`, `#621322` | อั่งเปา ตรารับรอง event |
| Old ink | `#21190E`, `#181C21` | เงาตรา ประตูพื้นหลัง |
| Pearl paper | `#F2DFB3`, `#FFF0B7` | ใบสาส์น แสงขอบ |

Gradient เป็น objectBoundingBox diagonal เพื่อให้ export ทุกรูปทรงคงน้ำหนักแสงเดียวกัน. เส้นหลัก 1.5–2 units ต่อ viewBox 64; เส้น 3 units ใช้กับ silhouette สำคัญ. ไม่ใช้ emoji เป็น reward หลัก.

## รายการและการนำไปใช้

| ไฟล์ | ขนาดต้นฉบับ | การใช้ |
|---|---:|---|
| brand-seal.svg | 64×64 | logo / ตรา LV777 / app icon source |
| notification-mark.svg | 24×24 | Android small icon สีขาว alpha โปร่งใส |
| ingot.svg | 64×64 | เงินเข้าเสมือน |
| fortune-coin.svg | 64×64 | currency / daily gift |
| lotus.svg | 64×64 | พรเมตตา / ท้องพระคลังบัวหยก |
| scroll.svg | 64×64 | เนื้อเรื่อง / decree / event log |
| red-envelope.svg | 64×64 | daily reward / เปิดของขวัญ |
| treasure-chest.svg | 64×64 | คลังของขวัญ / collection |
| jade-pendant.svg | 64×64 | status buff / lucky charm |
| villa.svg | 64×64 | property award ใน simulation |
| stock-certificate.svg | 64×64 | หุ้นสมมติ / inheritance |
| blessing-star.svg | 64×64 | rarity / particles / reveal burst |
| guardian-seal.svg | 64×64 | ผู้พิทักษ์สมมติ ไม่ใช่ตราเทพจริง |
| cloud-ornament.svg | 256×96 | divider / title frame |
| dragon-ornament.svg | 256×176 | ornament รอบฉากรางวัล |
| blessing-frame.svg | 320×480 | กรอบรางวัล portrait โปร่งใส |
| heavenly-gate.svg | 256×256 | ประตูสวรรค์ / reveal artwork |
| divine-eye.svg | 64×64 | สถานะเทพกำลังเฝ้ามอง |
| lantern.svg | 64×64 | ภาพเมือง Hong Kong / festival skin |

## Production integration

- ไฟล์ทั้งหมดมี SVG title ที่อ่านได้. เมื่อ `<img>` เป็นเพียงตกแต่งให้ใช้ `alt=""`; เมื่อสื่อสารข้อมูลให้แปล alt ตาม context แทนใช้ชื่ออังกฤษในไฟล์อย่างเดียว.
- Inline SVG หลายไฟล์ใน DOM เดียวต้อง prefix IDs ของ `gold`, `jade`, `red`, `title` ต่อ instance. ใช้ `<img src>` แยกเอกสารจะไม่ชนกัน. Android Compose สามารถแปลงเป็น VectorDrawable หรือใช้ asset pipeline ที่รองรับ SVG ก่อน shipping.
- ไอคอน 64 ใช้ขนาดแสดงผล 32–64dp. ต่ำกว่า 28dp ให้ใช้ silhouette ลดรายละเอียด. Brand seal ควรอย่างน้อย 40dp; small notification icon เป็นอีกไฟล์หนึ่งโดยเฉพาะ.
- `notification-mark.svg` ใช้ white fill ทั้งหมดบน transparent canvas. Export PNG 24, 36, 48, 72, 96px สำหรับ density buckets ตาม pipeline Android. สี accent และรูปแบบหัวข้อขึ้นกับ Android/One UI; SVG นี้ไม่ใช่ permission ให้ตกแต่ง notification system ทั้งพื้นที่.
- App launcher adaptive icon ต้องทำ foreground/background layers และตรวจ safe zone อีกครั้ง. `brand-seal.svg` เป็น master artwork ไม่ใช่ adaptive icon package ที่ build แล้ว.
- กรอบ portrait ต้องรักษาสัดส่วน 2:3; หากใช้กับการ์ดยืดสูง ให้แยกมุม+ขอบเป็น 9-slice แทนยืดตราประดับ.
- Hero gate เป็น single SVG เพื่อ preview. การทำ hinge จริงให้แยก left door / right door / frame เป็น layers ก่อนนำเข้าระบบ animation. สเปกนี้ไม่อ้างว่าได้ส่ง Rive/Lottie rig แล้ว.
- SVG ไม่มี font, external link, remote resource หรือ raster embed จึงย้ายเข้า native asset pipeline ได้โดยไม่ต้องโหลดเน็ต.

## Motion material rules

Gold glint เคลื่อนตามขอบครั้งเดียวหลังรับพร ไม่วนทุกการ์ด. เหรียญใช้ rotation 10°–15° บนแกน Z กับ scale 0.92→1.0; ไม่ spin ต่อเนื่องระหว่างอ่านยอด. Lotus reveal แยกกลีบจากจุดฐานกลางและเปิดทีละคู่ภายใน 1.1 วินาที. Envelope มี seal→flap→scroll sequence รวมไม่เกิน 1.5 วินาที. Mythic gate ใช้ 1.8–2.4 วินาทีและมีปุ่มข้ามที่กดได้ทันที.

เมื่อ reduce motion เปิดอยู่ ให้เปลี่ยนเป็น fade 120–180ms และแสดง reward final state ทันที; ไม่ลดข้อมูลหรือรางวัล. OS notification ไม่มี animation เหล่านี้—เมื่อแตะ notification จึง deep link เข้า replay ในแอพ.

## Samsung layout handoff

ใช้ dp และ safe insets จริงจากเครื่องในการพัฒนา ไม่กำหนด layout ตามจำนวน hardware pixels. ภาพ wallpaper crop แบบ cover โดยมีจุดสนใจอยู่กลาง 60% เพื่อปรับหลายความละเอียด. คุม hit target อย่างน้อย 48×48dp; ข้อความไทยขยายได้และไม่ฝังลง SVG. สัดส่วน preview ต้องระบุเป็น design viewport ไม่อ้างว่าเป็น logical density ของ Galaxy S26 Ultra ที่วัดจากเครื่องแล้ว.
