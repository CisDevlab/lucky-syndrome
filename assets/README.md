# Asset handoff

ทรัพยากรชุด pre-production วันที่ 9 ธันวาคม 2026. พร้อมใช้ในพรีวิวและเป็นต้นฉบับพัฒนา; ไม่ได้หมายถึงผ่าน pipeline Android ทุกไฟล์แล้ว

| กลุ่ม | จำนวน | ไฟล์ / สถานะ |
|---|---:|---|
| Fantasy key art | 3 PNG | art/imperial-treasury.png, jade-sanctuary.png, fortune-harbour.png |
| Web delivery | 3 WebP | แปลงจาก PNG ด้วย Pillow quality 88; ไม่ใช่ภาพใหม่อีก 3 ภาพ |
| Editable vector | 19 SVG | vector/manifest.json ระบุหน้าที่, viewBox, provenance รายชิ้น |
| Original audio | 3 WAV | fortune-chime 0.9s, lotus-bell 1.5s, treasury-reveal 2.4s; mono PCM16 44.1kHz |
| Font | 3 TTF | NotoSansThai Regular/Bold, NotoSerifThai Regular |
| License | 1 OFL | fonts/OFL.txt |
| Prompts | 1 JSON | art/prompts.json มี prompt เต็มแต่ละภาพ; built-in image_gen |
| Package manifest | 1 JSON | manifest.json มีขนาด/hash/dimensions ใช้ตรวจไฟล์ |

## Art provenance และขนาด

ภาพทั้งหมดสร้างใหม่สำหรับ Lucky Syndrome ผ่าน **built-in Imagegen**, ไม่ใช้ CLI/API key, ไม่ใช้ภาพวัดหรือโลโก้ธนาคาร. ต้นฉบับถูกคัดลอกเข้า repository แล้ว ไม่พึ่งไฟล์ในพื้นที่ชั่วคราวของเครื่อง

- Imperial Treasury: **910 × 1727** pixels
- Jade Sanctuary: **1024 × 1536** pixels
- Fortune Harbour: **941 × 1672** pixels

นี่คือขนาดที่ได้จริง ไม่ใช่ wallpaper native 1440×3120. S26 Ultra wallpaper export เป็นงานระยะ 0: ตรวจ crop ด้วย safe area ด้านบน/ล่างก่อน upscale/export; อย่า stretch จนภาพผิดสัดส่วน. แต่ละภาพไม่มีข้อความฝัง จึงวาง UI/ภาษาไทยเป็น layer ที่แก้ไขได้. พรีวิวใช้ object-fit: cover และ scrim ช่วยความอ่านง่าย

สำหรับ production แยกฉาก foreground/midground/background ด้วยงานภาพเพิ่มเติมก่อนทำ parallax จริง. แอนิเมชันประตูในพรีวิวเป็น CSS compositor ของต้นฉบับภาพเดียว ไม่ใช่ multi-layer asset rig

## Vector

สร้าง SVG ใหม่ด้วยโค้ดเพื่อให้แก้ไขและตรวจ diff ได้ จึงไม่จำเป็นต้องเปิด VectorCraft. เปิด SVG เหล่านี้ต่อใน VectorCraft, Figma, Illustrator หรือ Inkscape ได้. ไม่มีการอ้างว่าใช้แอปเหล่านั้นสร้างแล้ว

- `brand-seal.svg`: icon/talisman หลัก
- `notification-mark.svg`: ขาวล้วน พื้นโปร่งใส viewBox 24×24; แปลง Android small icon และตรวจพื้นที่ safe icon อีกครั้ง
- รายการอื่น: sycee ingot, coin, lotus, scroll, dragon, cloud, guardian, star, envelope, villa, chest, pendant, decorative frame, gate, eye, lantern, certificate

SVG ที่มี gradients/filters อาจแปลงเป็น VectorDrawable ไม่ตรงทุกส่วน; ต้องมี Android vector/raster fallback. นำหลาย SVG เข้า inline ต้อง prefix defs IDs; พรีวิวใช้ img จึงไม่ชนกัน

## Font provenance

ดาวน์โหลดไฟล์จาก repository ทางการ `notofonts/noto-fonts`:

- [NotoSansThai Regular](https://github.com/notofonts/noto-fonts/blob/main/hinted/ttf/NotoSansThai/NotoSansThai-Regular.ttf)
- [NotoSansThai Bold](https://github.com/notofonts/noto-fonts/blob/main/hinted/ttf/NotoSansThai/NotoSansThai-Bold.ttf)
- [NotoSerifThai Regular](https://github.com/notofonts/noto-fonts/blob/main/hinted/ttf/NotoSerifThai/NotoSerifThai-Regular.ttf)
- [SIL OFL license จาก Noto Thai](https://github.com/notofonts/thai/blob/main/OFL.txt)

ใช้ตาม SIL Open Font License; เก็บ OFL ใน distributable. พรีวิวใช้ Georgia ของระบบเฉพาะ Latin/numerals ไม่ได้บรรจุไฟล์ proprietary Georgia; Android ควรเลือก serif ที่ license อนุญาตและ vendor ก่อน release. Noto Serif Thai ในชุดนี้มี Regular เท่านั้น ไม่อ้างว่ามีน้ำหนัก 600/700 พร้อมแล้ว

## Audio

สร้างด้วย `scripts/create-audio.py` โดยสังเคราะห์ sine partials และ envelope ไม่ใช้ sample ภายนอก. เสียงไฟล์พร้อม preview ไม่ใช่เสียงผ่าน mastering บนลำโพง S26 แล้ว. ระยะ production ให้เทียบความดังทั้งชุด, ตรวจ clipping/comfort, export OGG และให้เสียงเป็น opt-in แยกจาก setting ของ OS channel

## สิทธิ์/ข้อจำกัด

SVG และ audio เป็นงานสร้างใหม่ในโครงการ; เจ้าของโปรเจกต์กำหนด redistribution license. Generated art ใช้ภายใต้ข้อกำหนดของบริการสร้างภาพ ไม่อ้างเป็น public domain หรือรับรอง exclusivity. ข้อความ catalog เป็นงานแต่งใหม่; ข้อมูลวัฒนธรรมอ้าง source ใน docs/research.md. ไม่ได้คัดลอกงานภาพจากวัดหรือ KPLUS
