# Lucky Syndrome — แผนพัฒนาเสนอ

สถานะ: เตรียมทรัพยากรและต้นแบบก่อนพัฒนาแอปจริง วันที่ 9 ธันวาคม 2026. แนะนำ **native Android: Kotlin + Jetpack Compose + Room + DataStore + WorkManager** เพราะเป้าหมายหลักคือ Samsung S26 Ultra และงานแกนคือ notification/งานเบื้องหลัง/animation ไม่ใช่เว็บเดสก์ท็อป

## ข้อเสนอที่ตัดสินใจได้จากงานออกแบบ

ยืนยันใช้ทั้ง 3 ดีไซน์เป็นธีมสลับได้ในแอปเดียว โดย Imperial Fortune เป็นค่าเริ่มต้น พร้อม Jade Lotus Treasury และ Kowloon Afterglow. เก็บ themeId ใน DataStore; เปลี่ยนธีมโดยรักษา ledger/event history เดิมและไม่ให้รางวัลซ้ำ. สร้าง local-only รุ่นแรกเพื่อให้ใช้งาน offline และไม่ต้องมีบัญชี; เก็บคอนเทนต์แบบ curated เพื่อควบคุมความหลากหลายและ one-shot narrative ได้แน่นอน เพิ่ม FCM เฉพาะเมื่อมีเหตุผลต้องบริหารคอนเทนต์จาก server จริง

## โครงสร้างระบบ

```mermaid
flowchart TD
  A[Bundled content + asset manifest] --> B[Event eligibility and daily planner]
  P[Profile / frequency / quiet hours] --> B
  B --> C[(Room: plan, occurrence, ledger, seen keys)]
  C --> D[Durable notification outbox]
  D --> E[WorkManager reconciliation]
  E --> F[Android notification channels]
  F --> G[Deep link to event detail]
  C --> H[Compose home / log / inventory]
  H --> G
  G --> I[Cinematic renderer + reduced motion]
```

โมดูลเสนอ: `core/model`, `core/database`, `core/content`, `core/notifications`, `core/designsystem`, `feature/home`, `feature/event`, `feature/log`, `feature/patrons`, `feature/settings`. แยก domain engine เป็น pure Kotlin เพื่อทดสอบเวลา/seed/selection โดยไม่ต้องเปิด UI. ใช้ dependency versions stable ที่ตรวจอีกครั้งในวันที่ scaffold ไม่ล็อกเลขเวอร์ชันจากความจำ

## Data model และการให้รางวัลครั้งเดียว

| ตาราง/record | ฟิลด์หลักและ invariant |
|---|---|
| Profile | profileId, nickname, luckLevel=777, timezone, createdAt |
| EventTemplate | templateId, contentVersion, uniqueKey, category, patronId, rarity, reward, repeatPolicy, cooldownDays, prerequisites |
| DailyPlan | planId, profileId, logicalDate, zoneId, scheduleRevision; unique(profileId, logicalDate) |
| PlannedSlot | slotId, planId, type, scheduledAtUtc, occurrenceId; unique(planId, slotOrdinal) |
| EventOccurrence | occurrenceId, templateId, narrativeSnapshot, rewardSnapshot, plannedAtUtc, occurredAtUtc, readAt, renderedVariables |
| SeenOnce | profileId, uniqueKey; unique(profileId, uniqueKey) |
| RewardLedger | entryId, occurrenceId, rewardIndex, amountMinor, assetId; unique(occurrenceId, rewardIndex) |
| ActiveBuff | buffId, occurrenceId, startsAtUtc, expiresAtUtc, stackPolicy |
| NotificationOutbox | occurrenceId, notificationId, channel, plannedAtUtc, state, attemptCount |

เงินจำลองใช้จำนวนเต็มหน่วยสตางค์แบบ 64-bit; ตรวจ overflow และเพดาน catalog. `reward.amount` ใน catalog ปัจจุบันเป็นจำนวนเต็มหน่วยบาทจำลอง ดังนั้น importer ต้องตรวจ `unit` แล้วคูณ 100 แบบ checked arithmetic ก่อนเก็บ `amountMinor`; ไม่คูณซ้ำเมื่ออ่าน occurrence snapshot. ไม่ใช้ float คำนวณยอดสะสม. ทรัพย์สิน/หุ้นสมมติเป็นรายการ inventory ไม่บวกเป็นมูลค่าเงินจริงโดยปริยาย

**Transaction เดียว:** ยืนยัน slot ยังไม่ materialized → ตรวจ/insert SeenOnce แบบ unique สำหรับ once → insert occurrence snapshot → insert ledger และ inventory/buff → insert outbox → mark slot materialized. หาก conflict ให้เลือก candidate ใหม่หรืออ่าน occurrence เดิม ไม่ credit ซ้ำ. UI คำนวณยอดจาก ledger; ถ้า cache ยอดต้อง update ใน transaction เดียวกันและตรวจเทียบได้

Notification delivery เป็น side effect หลัง commit: process ตายหลัง post แต่ก่อน mark sent อาจ retry ได้ จึงใช้ stable notification ID จาก occurrence และ `onlyAlertOnce` ตามความเหมาะสมเพื่อ replace รายการเดิม. **Exactly-once รับรองที่ ledger ภายในฐานข้อมูลของ profile ไม่รับรอง banner OS exactly-once.** การ replay animation หรือแตะ notification ซ้ำไม่เรียก grant reward

## การเลือกเรื่องและตารางรายวัน

1. สร้าง DailyPlan สำหรับวันปัจจุบันและ lookahead 7 วันโดย seed ที่บันทึกไว้ ไม่สุ่มเวลาใหม่ทุกครั้งที่เปิดแอป
2. บันทึก slot 6 เงินเข้า + 1 เรื่องเล่า + 1 พร ตามค่าเริ่มต้น ให้ช่วงเงียบและ gap 45 นาทีมาก่อนความถี่
3. ใช้ eligibility filter: once/seen, cooldown, prerequisite, recent category, recent patron แล้ว normalize rarity weights
4. จะ reserve one-shot ล่วงหน้าต้องมี reservation constraint ป้องกันเลือก template เดียวกันหลายวัน; ทางเลือกที่ง่ายกว่าคือวาง slot ก่อนและเลือกเรื่องเมื่อ materialize ตามลำดับเวลา
5. สุ่ม `{sender}` เป็น `XX` + เลข 4 หลักในเครื่องและบันทึกค่าจริงลง snapshot. ข้อความจากเทพใช้ patron display name แทนเลขบัญชี ไม่สร้างเลขบัญชีจริง
6. เมื่อ queue มาสายให้เคารพ quiet hours และไม่ส่งเป็นพายุ: รวมรายการ overdue เป็น summary หนึ่งใบ แล้วเก็บรายละเอียดครบใน log
7. ถ้า app ไม่ได้ทำงานหลายวัน ให้ reconcile ไม่เกิน 30 วันล่าสุดด้วย daily summary ต่อวัน; วันเก่ากว่านั้นแสดงช่วงเวลาที่ไม่ได้จำลองและไม่แอบสร้าง history ว่าได้ส่งแล้ว. เพดานนี้แก้ได้จาก product setting ในอนาคต
8. หลังเปลี่ยนความถี่/ช่วงเวลา ให้ยกเลิกและสร้างเฉพาะ future slots; occurrence ที่ materialize แล้วคงเดิม

**Timezone:** ใช้ Asia/Bangkok เป็นค่าเริ่มต้นตามผู้ใช้แต่ให้แก้ได้ เก็บ instant เป็น UTC และเก็บ logical date + zone ของแผนแยก. เปลี่ยน timezone แล้ว recompute เฉพาะ future slots, ไม่ให้เครดิตวันเดิมซ้ำ; มี guard ตาม plan key และวันล่าสุดที่แจก story. ทดสอบเปลี่ยน date ย้อนหน้า/หลัง และ zone ที่มี DST แม้ Bangkok ไม่มี DST

**Reboot/update/offline:** WorkManager ใช้ unique work ชื่อที่ stable; เรียก idempotent reconcile เมื่อ launch, reboot/เวลาเปลี่ยนตามกลไก Android ที่รองรับ และหลังอัปเดตแอป. Offline ยังสุ่มจาก bundled content ได้. Force-stop ต้องเปิดแอปกลับมาก่อนซ่อมตาราง; ไม่ใช้ foreground service ค้างหรือปลุกถี่เพื่อฝืนข้อจำกัด OS

## Local notifications กับ remote push

| ทางเลือก | เหมาะกับงานนี้ | ข้อแลกเปลี่ยน |
|---|---|---|
| Local + WorkManager | แนะนำ MVP; offline; ไม่มี server/บัญชี; content และเวลาอยู่ในเครื่อง | เวลาอาจเลื่อนจาก Doze/restrictions; ต้อง reconcile และสรุปค้าง |
| Local + inexact AlarmManager | พิจารณาเฉพาะถ้า prototype บนอุปกรณ์พบว่าช่วยช่วงเวลาที่ผู้ใช้เลือก | ยังคงไม่ตรงเวลาเสมอ ต้อง reschedule หลัง reboot; เพิ่มงานทดสอบ |
| FCM + server scheduler | รุ่นถัดไปเมื่อมี content campaigns / sync หลายเครื่อง | ต้อง network, token management, privacy, costs, idempotency server/client; ไม่รับประกัน banner |
| Exact alarms / foreground service ตลอดวัน | ไม่ใช้ในขอบเขตนี้ | ไม่มีความจำเป็นที่เป็นนาฬิกาปลุกตรงเวลา; เพิ่ม permission/แบตเตอรี่/ภาระ policy |

Android ต้องขอ notification permission และสร้าง channels; custom tray ถูก OS กำกับ. ให้ “สวยจัดเต็ม” ที่ artwork ของ expanded notification และหน้าเปิดรางวัลในแอปเป็นหลัก. อ้างอิงข้อเท็จจริงและลิงก์ต้นทางใน [research.md](research.md). FCM priority ต้องเลือกตามรูปแบบ message และเอกสารปัจจุบัน ไม่ใช้ high priority เพื่อฝืนข้อจำกัดทุกข่าวดี [Firebase message priority](https://firebase.google.com/docs/cloud-messaging/android-message-priority)

## แผนส่งมอบและเวลาโดยประมาณ

สมมติทีม 1 Android developer เต็มเวลา + designer/content reviewer ราวครึ่งเวลา, ได้เครื่อง S26 Ultra สำหรับทดสอบ, ไม่มี backend/login/payment. ประเมิน **6–8 สัปดาห์** หลังเลือกทิศทางและตรวจ resource; ไม่ใช่วันส่งมอบที่รับรองและยังไม่เริ่มนับจากงานเสนอแบบนี้

| ระยะ | เวลา | ส่งมอบ / เกณฑ์ผ่าน |
|---|---:|---|
| 0. Asset & device spike | 3–4 วัน | ยืนยันตัวเลือกธีมทั้งสาม; ตรวจ font/license; แยก wallpaper layers; ส่ง notification จริง 4 แบบบน S26 Ultra และทดสอบ Doze; ข้อจำกัด One UI ถูกบันทึก |
| 1. Foundation | 4–5 วัน | Compose shell, typography/insets, Room migrations, DataStore, content importer; build ติดตั้งเครื่องได้ |
| 2. Event + ledger | 5–6 วัน | seed replay, once/cooldown/prerequisite, inventory/buffs, log; retry ไม่ให้รางวัลซ้ำ; migration ไม่ reset one-shot |
| 3. Daily notification loop | 5–6 วัน | permission UX, channels, durable outbox, quiet hours, local plan, reschedule, deep links; ทดสอบ overnight/reboot/denied |
| 4. Finalist skin + motion | 6–8 วัน | champion polished + สอง skin บน components เดิม, 4 reward reveals, sound original, reduced motion; profiler ผ่านเป้าหมาย |
| 5. Content + reliability | 4–5 วัน | ตรวจภาษาไทย/ชื่อเทพ, audit template duplicates, export/import, 200% text/TalkBack; burn-in 72 ชม. บนเครื่องจริง |
| 6. Release candidate | 3–4 วัน | signed internal APK, changelog, privacy data description, reproducible build instructions, backup restore rehearsal |

ผู้ใช้ยืนยันให้รวมทั้งสามธีมในขอบเขต จึงไม่เลื่อนสอง skin ออกจาก MVP. Backend/FCM, cloud backup, AI content, Play public launch เป็น separate estimate หลังจบ device spike

## ชุดตรวจรับที่ต้องผ่าน

**Domain/data:** สุ่มอย่างน้อย 10,000 occurrences ด้วย seed คงที่แล้ว once key ไม่ซ้ำ; cooldown และ prerequisites ถูกต้อง; คลังหมดมี fallback; retry 100 ครั้งต่อ occurrence มียอดเพิ่มครั้งเดียว; commit ล้มเหลว rollback ทุกตาราง; amount overflow ถูกปฏิเสธ; migration/backup restore รักษา SeenOnce

**เวลา/เบื้องหลัง:** เปลี่ยน timezone และ clock ย้อน, ข้ามเที่ยงคืน, reboot, offline 48 ชม., Doze, restricted battery, force-stop แล้ว reopen; quiet hours ไม่มีการตั้งใจ post; การ catch-up ไม่พ่นหลาย heads-up; วันมี story slot เสมอเมื่อ pool พร้อม; แยกเวลาที่วางแผนกับเวลาที่ทำจริงใน debug log

**Notification:** grant/deny/revoke, ปิดเพียง money channel, DND, lock-screen privacy, collapsed/expanded/head-up, Thai ยาว, grouped summary, แตะจาก killed process ไปเรื่องถูกใบ, กดซ้ำไม่ได้เงินซ้ำ, ชื่อแอป Lucky Syndrome มองเห็น และ push ไม่มีคำว่า “บาทจำลอง”/“เหตุการณ์จำลอง”

**ภาพและการเข้าถึง:** 360/412/expanded widths, actual S26 resolution settings, portrait/landscape, 200% text, TalkBack, reduce motion, battery saver; particle หยุดเมื่อ background; p95 frame time วัดด้วย profiler ในโหมดภาพแต่ละระดับ ไม่รับรอง 120fps จาก mock HTML

## Resource readiness ก่อนเริ่ม implementation

- SVG ต้นฉบับและ manifest มีใน `assets/vector/`; ขั้น production ตรวจการแปลง VectorDrawable หรือ raster fallback สำหรับ gradients/filters ที่ไม่รองรับ
- ภาพสร้างด้วย Imagegen 3 ธีมมีทั้ง PNG ต้นฉบับและ WebP ใน `assets/art/`; ก่อน production ตรวจ crop/safe area บนเครื่องจริง และสร้าง size variants ตาม density
- Font ไทยบรรจุแล้วใน `assets/fonts/`: Noto Sans Thai Regular/Bold, Noto Serif Thai Regular พร้อม OFL.txt. ก่อน implementation ตรวจ glyph ภาษาไทย/Latin ที่ใช้จริงและเลือกใช้เฉพาะน้ำหนักที่มีไฟล์ หรือเพิ่ม 600/700 พร้อม license โดยไม่ synthesize น้ำหนักโดยไม่ตั้งใจ
- เสียงสังเคราะห์ต้นฉบับ 3 WAV มีใน `assets/audio/` พร้อมสคริปต์ `scripts/create-audio.py`: fortune-chime 0.9s, lotus-bell 1.5s, treasury-reveal 2.4s. พร้อมใช้สาธิต; ก่อน release ปรับ loudness/tails, ทดสอบลำโพงเครื่องและหูฟัง, เพิ่ม cue ที่ต้องการให้ครบ 4–6 และตรวจ provenance ใน manifest
- Content JSON validate schema, unique IDs/keys, all patron references, notification copy, cooldown และ follow-up references
- ยืนยันเทพโชคลาภฝ่ายหยินใน Lin Fa Kung แล้วตาม CTC: `yim-choi-sun` / 陰財神 / Yim Choi Sun (白無常). ชื่อไทย “ฮ่าวจื่อเอี๊ยะ” มีแหล่งไทยรองรับแต่ความเทียบตรงของ alias ยังไม่ใช่คำยืนยันจากวัด; ตรวจชื่อก่อน release และใช้ชื่อองค์เทพจากแหล่งทางการในแค็ตตาล็อกสุดท้าย
- ไม่รวม API keys หรือบัญชีจริง; ไม่ต้องมี credentials สำหรับ local MVP

## ความเสี่ยงหลักและวิธีตัดสิน

1. **ข่าวดีไม่ขึ้นตอนเครื่องหลับ:** device spike ก่อนลงทุน animation เต็ม; หากยอมรับช่วงเวลายืดหยุ่นไม่ได้ ต้องทบทวน product promise แทนสัญญา delivery ที่ OS ทำไม่ได้
2. **ทองเยอะจนอ่านไม่ออก:** backdrop ทึบสำหรับข้อความ, ใช้ทองสว่างเฉพาะระดับหัวข้อและขอบ; contrast audit ทุก skin
3. **คอนเทนต์ดูซ้ำแม้ ID ต่าง:** ตรวจ premise ด้วยคน; จำกัด patron/category ติดกัน; เติมเป็น story arcs ไม่ใช่เปลี่ยนตัวเลขอย่างเดียว
4. **วัฒนธรรมคลาดเคลื่อน:** แยก myth-inspired fiction และประวัติจาก source; ไม่ยืนยันองค์เทพ/วัดที่ยังไม่ทราบ
5. **assets หนัก/เครื่องร้อน:** 2.5D layering, capped particles, pause offscreen, ลดเอฟเฟกต์ตามโหมด; วัดจริงก่อนเพิ่ม real-time 3D

ขั้นถัดไปที่เสนอ: เก็บทั้งสามธีมตามที่ยืนยัน แล้วเริ่มระยะ 0 ด้วย notification spike บน S26 Ultra; งานชุดปัจจุบันยังเป็นการเตรียมแบบและแผน ไม่มี production Android app หรือ server ถูก deploy

ข้อกำหนด copy ที่อัปเดต: push ทุกชนิดใช้ “บาท” โดยไม่มีข้อความ “เหตุการณ์จำลอง”; ไม่แก้ reward.unit ของ ledger ตาม display copy. Theme IDs คงที่: imperial / jade / harbour.
