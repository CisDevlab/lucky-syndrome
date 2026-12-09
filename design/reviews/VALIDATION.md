# Validation record

ตรวจวันที่ 9 ธันวาคม 2026. เป็นการตรวจพรีวิวเว็บและไฟล์ทรัพยากรในเครื่อง ไม่ใช่ Android/Samsung hardware testing

## ที่ตรวจผ่าน

- `python3 scripts/validate-resources.py`: catalog 137 เรื่อง, 10 patrons, 12 patterns; IDs/uniqueKey ไม่ซ้ำ, once/cooldown, reference, follow-up cycle, INH-001→MET-001 delay24h, currency integer/หน่วยจำลอง, simulation copy
- SVG19 ไฟล์ parse XML และ viewBox ตรง manifest; WAV3 ไฟล์ format/duration ถูกต้อง; fonts3 พร้อม OFL; local links ใน HTML ครบ
- Tournament16 entries/16 matches (รวม bronze), top3 และผลรวมคะแนนตรงข้อมูล
- `node --check preview/app.js`: JavaScript syntax ผ่าน
- Browser functional assertions18 ข้อ: daily credit12m; claimซ้ำไม่ได้; replayไม่เพิ่มยอด; prerequisiteล็อก; inheritanceครั้งแรกถูกต้อง; onceถูกตัดออก; followupยังล็อกวันเดิม; ปลดล็อกวันถัดไป; due followupได้ก่อน; moneyเพิ่มยอด; sender resolveแล้ว; ค้นlogพบ; empty search; jade layout; hide balanceไม่เปิดเผยยอดในtext; harbour layout; reduced motion; ไม่มีภาพที่โหลดเสร็จแล้วเสีย
- Browserเพิ่มเติม6 assertions: ที่360pxไม่overflow; reward dialogอยู่ในจอ; asset panel19; tournament16teams/16matches; planเปิดได้
- Library: 137 event cards /12 notification cards; filterหุ้นสมมติ12เรื่อง; ที่360pxไม่overflow
- Responsive: ตรวจ1440×1120, 412×915 ทั้ง3ธีม และ360×800. ดู screenshotsด้วยสายตา: hierarchy/ภาพ/ไทย/ปุ่มหลัก; ไม่มี horizontal page overflow

## สิ่งที่พบและแก้ก่อนส่ง

1. Story pool ใช้ชื่อหมวดไม่ตรง catalog (`patron_gift`/`encounter`) → เปลี่ยนเป็น `gift`/`meeting`
2. Preview eligibility ไม่ตรวจ prerequisite → เพิ่ม prerequisite และ delay24hตามวันจำลอง, ให้ followupที่ถึงกำหนดมาก่อนมรดกใหม่
3. Catalogมี `uncommon` แต่labelไม่ครบ → เติม label และทำ compact animation สำหรับcommon/uncommon
4. Filterหุ้นใช้ `stocks` แต่catalogคือ `stock` → แก้ทั้งgalleryและicon mapper
5. หน้ามือถือซ่อนscope note → เพิ่มข้อความพรีวิว/ไม่ส่งจริงใต้เครื่องที่ยังอยู่ในหน้าmobile
6. Library favicon404 → เพิ่มlocal SVG favicon
7. จำนวนเงินเข้าที่เสนอไม่ตรงdocs → ปรับพรีวิวเป็น6–10/วัน และdocsdefault6

## ภาพตรวจ

- `desktop-final.png`: พรีวิวเต็ม
- `finalist-imperial.png`, `finalist-jade.png`, `finalist-harbour.png`: ภาพหน้าจอแต่ละแบบ
- `three-finalists.png`: แผ่นเทียบสามแนวทาง
- `mobile-imperial.png`, `mobile-jade.png`, `mobile-harbour.png`: 412px preview

## ยังไม่ได้ทดสอบ/ยังไม่ใช่ production

- Android system notifications, background delivery, reboot/Doze/force-stop, permission/channels, APK install
- 60/120fps, thermal/battery, native haptics, TalkBack และfont scale200%บนเครื่องจริง
- LocalStorage ไม่มีDB transaction/concurrency/multi-device guarantee; daily/cooldownในพรีวิวเป็นวันจำลอง ไม่ใช่เวลาครบ24hจริง
- Buff expiry/stacking, category pacing, complete chapter-grouping, cloud/backup, native lock-screen privacy เป็นข้อกำหนดในเอกสาร ยังไม่ทำครบในพรีวิว
- คะแนนทัวร์นาเมนต์เป็นการตัดสินด้านดีไซน์ของเอเจนต์ ไม่ใช่ usability scoreจากผู้ใช้จริง

เกณฑ์ทดสอบnativeก่อนส่งมอบระบุไว้ใน docs/development-plan.md; งานนี้ไม่มีการส่งpushจริงหรือเพิ่มยอดเงินจริง

## Revision: ธีมในแอปและถ้อยคำ push · 9 ธันวาคม 2026

- เพิ่มปุ่ม “ธีม” ใน header แอป เปิดตัวเลือกครบ3ธีม; เลือกแล้วปิดหน้าต่างและบันทึก preference
- Browser ตรวจสลับเป็น jade แล้ว reload: คืนธีม jade ถูกต้อง; ยอดเงิน จำนวนประวัติ และวันจำลองเท่าเดิม
- ตรวจ push copy ทั้ง137 events และ12 patterns: ไม่มี “บาทจำลอง” หรือ “เหตุการณ์จำลอง”; หน่วยใน reward/ledger ไม่ถูกแก้
- History notification snapshots รุ่นเก่าปรับถ้อยคำเมื่อเปิดใหม่ โดยไม่ลบ occurrence หรือเพิ่มยอด
- เปลี่ยนข้อกำหนด notification copy ใน resource validator ตามคำขอใหม่; สร้าง gallery และ ZIP ใหม่
- ภาพ theme-switcher.png และ desktop-final.png เป็นฉบับหลังแก้; ภาพเปรียบเทียบทัวร์นาเมนต์อื่นเก็บเป็น snapshot ของรอบออกแบบเดิม
