# Lucky Syndrome · ระบบมหาโชค 777

ชุดงานออกแบบและเตรียมพัฒนาแอปจำลองสำหรับ Samsung Galaxy S26 Ultra — ภาษาไทย, โลกนิยายที่เทพหลายองค์ส่งพรและทรัพย์ให้คุณระหว่างวัน

**สถานะ: pre-production พร้อม interactive design preview; ยังไม่มี APK หรือ push notification จริง**

## เริ่มดูงาน

จากโฟลเดอร์นี้:

```sh
python3 -m http.server 7777 --bind 127.0.0.1
```

- เปิด [พรีวิว 3 ดีไซน์](http://127.0.0.1:7777/preview/)
- เปิด [การแจ้งเตือน 12 แบบและคลัง 137 เรื่อง](http://127.0.0.1:7777/preview/library.html)
- เปิด [ภาพเทียบ 3 ผู้เข้ารอบ](http://127.0.0.1:7777/preview/comparison.html)

พรีวิวไม่ต้องติดตั้ง npm packages และไม่เรียก API ภายนอก. ฟอนต์ ภาพ เสียง และข้อมูลอยู่ในโปรเจกต์ทั้งหมด. ต้องเปิดผ่าน HTTP เพราะโหลด JSON ด้วย fetch; ดับเบิลคลิก index.html ผ่าน file:// อาจไม่ทำงาน. Localhost ของคอมพิวเตอร์ไม่ใช่ localhost ของโทรศัพท์; การเปิดบนโทรศัพท์ต้องใช้ server ที่เข้าถึงได้บนเครือข่ายเดียวกันหรือ deploy preview ภายหลัง

## 3 แบบที่คัดแล้ว

| อันดับ | ทีม | ทิศทาง | เหมาะกับ |
|---|---|---|---|
| 1 | T01 · Imperial Fortune | พระราชโองการมหาโชค / วังรักดำทองคำ | ธีมหลัก อลังการแบบเกมและระบบนิยาย |
| 2 | T07 · Jade Lotus Treasury | ท้องพระคลังบัวหยก / หยกและทอง | การอ่านเงินเข้าและรับพรตลอดวัน |
| 3 | T08 · Kowloon Afterglow | สวรรค์เกาลูน / มังกรเหนืออ่าวฮ่องกง | บุคลิกเมืองฮ่องกงและสาส์นจากเหล่าเทพ |

16 **ทีมแนวคิด** สร้างโดยเอเจนต์ 3 สตูดิโอ; มีรอบ 16/8/4, ชิงที่สามและรอบชิง พร้อม refinement ของผู้ชนะก่อนรอบถัดไป. เป็นการประเมินของเอเจนต์ ไม่ใช่ user research หรือเอเจนต์อิสระ 16 ตัว. [รายงานและคะแนนทุกคู่](design/tournament/TOURNAMENT.md)

## สิ่งที่ทดลองได้

- สลับ 3 ธีมจากปุ่มตรา “ธีม” มุมขวาบนในแอป และจดจำธีมเมื่อเปิดใหม่ โดยเก็บยอด/ประวัติเดิม
- ทดลองการแจ้งเงินเข้า พรจากเทพ และเหตุการณ์; แตะเพื่ออ่านเรื่องราว
- ของขวัญประจำวัน 12 ล้านบาทจำลอง; ป้องกันรับซ้ำในวันจำลองเดียวกัน
- มรดกวิลล่า/หุ้น/ที่ดินเกิดครั้งเดียว; วันจำลองถัดไปปลดล็อกตอนนัดหมาย
- ท้องพระคลัง, ผู้ส่งพร 10 องค์, พงศาวดารค้นหาและกรองได้
- ซ่อนยอดในธีมหยก, เปิดเสียง 3 แบบ, ลด motion; ข้อมูลพรีวิวเก็บใน localStorage ของ browser นี้
- คลังแอสเซ็ต, คะแนนทัวร์นาเมนต์, แผนพัฒนา และแกลเลอรี 137 เหตุการณ์

หน้าพรีวิวเริ่มด้วยยอดและรายการตัวอย่างเพื่อดูเลย์เอาต์. การทดลองวันถัดไปเป็นการเร่งเวลาของ demo ไม่ใช่นาฬิกาจริง. ไม่มี background scheduler, Android permission, Room, native privacy หรือ push service ในพรีวิว. ไม่ควรใช้ localStorage engine นี้แทน production ledger. ล้างข้อมูล browser จะรีเซ็ตประวัติ demo

## ทรัพยากรที่ส่งมอบ

- ภาพ fantasy ต้นฉบับจาก Imagegen **3 PNG + 3 WebP** พร้อม prompts และ provenance
- SVG ต้นฉบับ **19 ชิ้น** พร้อม manifest
- เสียงสังเคราะห์ต้นฉบับ **3 WAV** พร้อมสคริปต์สร้าง
- ฟอนต์ไทย **3 ไฟล์** พร้อม SIL OFL
- เหตุการณ์ **137 เรื่อง**, ผู้ส่งพร **10 องค์**, notification patterns **12 แบบ**, วันตัวอย่าง
- Design tokens, motion contract, tournament decisions, product spec, development plan, research และ validation record

[รายการแอสเซ็ตและสิทธิ์](assets/README.md) · [Motion](design/motion-spec.md) · [Product spec](docs/product-spec.md) · [แผนพัฒนา](docs/development-plan.md) · [Research](docs/research.md) · [ผลตรวจ](design/reviews/VALIDATION.md)

## ข้อเสนอพัฒนา

ผู้ใช้ยืนยันเก็บทั้ง 3 ธีมให้สลับได้ในแอปเดียว. Push ใช้หน่วย “บาท” ไม่มี “บาทจำลอง” หรือ “เหตุการณ์จำลอง”.

ใช้ Kotlin + Jetpack Compose, Room, DataStore, WorkManager; เริ่ม local-first และ notification spike บน S26 Ultra จริง ก่อนทำ visual polish. ประเมิน **6–8 สัปดาห์** สำหรับ Android developer เต็มเวลา 1 คนและ design/content review บางเวลา โดยไม่มี backend/login/payment. แผนเต็มมี scope, milestones, data model, timezone/reboot/catch-up และเกณฑ์ตรวจรับ

Native Android เป็นผู้กำหนดหน้าตา system notification. ภาพเต็มฉากและแอนิเมชันอยู่ในแอป; Doze/force-stop/permission ส่งผลต่อเวลาที่แจ้งเตือนจริง จึงไม่สัญญาว่าจะแสดงตรงนาทีทุกครั้ง

## แอป Android (เริ่มพัฒนาแล้ว)

โค้ดอยู่ใน `android/`: โมดูล `:engine` (Kotlin ล้วน — planner, การเลือกเหตุการณ์, กฎ once/cooldown, เงินสตางค์) และ `:app` (Compose, Room, DataStore, WorkManager, notification). คอนเทนต์ JSON ฟอนต์ เสียง และภาพถูกคัดลอกจากโฟลเดอร์ `content/` และ `assets/` ตอน build จึงไม่มีสำเนาซ้ำ; ไอคอน SVG แปลงเป็น WebP ด้วย `python3 scripts/build-android-icons.py` (ต้องมี rsvg-convert, cwebp, magick)

```sh
cd android
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # JDK 17+
./gradlew :engine:test          # unit tests ของ engine
./gradlew :app:installDebug     # ติดตั้งบน emulator/เครื่องที่ต่อ adb
```

ต้องมี Android SDK platform 37.1 (compileSdk 37 + minor 1 ตามที่ AndroidX รุ่นปัจจุบันต้องการ). ใน debug build หน้า “จังหวะแห่งโชค” มีปุ่ม “Debug · ข่าวดีถัดไปตอนนี้” เพื่อทดสอบโดยไม่ต้องรอเวลา slot จริง

## สร้างข้อมูลและตรวจไฟล์ซ้ำ

```sh
python3 scripts/validate-resources.py
node --check preview/app.js
```

สคริปต์สร้างซ้ำ: `content/build-catalog.py`, `scripts/build-tournament.py`, `scripts/build-gallery.py`, `scripts/create-audio.py`. Catalog generator เป็น source ของ JSON; ถ้าปรับเรื่องให้ปรับที่ source และสร้าง library ใหม่. รัน generator **ก่อน**มีผู้ใช้ production เท่านั้นจนกว่าจะ freeze stable keys/migrations

เทพโชคลาภสายนรกใน Lin Fa Kung ยืนยันได้จาก CTC ว่า **陰財神 / Yim Choi Sun / 白無常**; ชื่อไทย “ฮ่าวจื่อเอี๊ยะ” เก็บเป็นชื่อที่มีบริบทสนับสนุนแต่ยังไม่อ้างเป็นชื่อพ้องทางการจากวัด. บทสนทนาและการมอบทรัพย์ทั้งหมดเป็นเรื่องแต่งในเกม [หลักฐานและรายละเอียด](docs/research.md)
