# Lucky Syndrome — บันทึกข้อเท็จจริงและข้อจำกัด

ตรวจสอบ 9 ธันวาคม 2026 (Asia/Bangkok) เอกสารนี้แยกข้อมูลจากแหล่งทางการกับข้อเสนอออกแบบ ไม่ถือว่าทดสอบบนอุปกรณ์จริงแล้ว

## อุปกรณ์เป้าหมาย

Samsung ระบุ Galaxy S26 Ultra ว่าหน้าจอ Dynamic AMOLED 2X ขนาดเต็มกรอบ 6.9 นิ้ว (บริเวณมุมโค้ง 6.7 นิ้ว), 3120 × 1440 พิกเซล, refresh rate สูงสุด 120 Hz และขนาดเครื่อง 163.6 × 78.1 × 7.9 มม. ข้อมูลนี้มาจากหน้าสเปกของ Samsung ไม่ได้ใช้ข่าวลือรุ่นก่อนเปิดตัว [Samsung Business UK — Galaxy S26 Ultra specifications](https://www.samsung.com/uk/business/smartphones/galaxy-s/galaxy-s26-ultra-sky-blue-256gb-sm-s948blbdeub/)

**ข้อเสนอออกแบบ:** วอลล์เปเปอร์แนวตั้งอัตราส่วน 6:13; layout ใช้ dp/insets จริง ไม่ใช้ 1440px เป็นความกว้าง UI โดยตรง; ทดสอบ mock ที่ 412×892 และ 360×780 logical pixels เป็นเพียงกรอบ preview ไม่อ้างว่าเป็น density setting ตายตัวของเครื่องผู้ใช้ ต้องตรวจ Android/One UI, display resolution, screen zoom, font scale บน S26 Ultra เครื่องจริงตอนเริ่มพัฒนา

## การแจ้งเตือน Android

| เรื่อง | ข้อมูลที่ยืนยันได้ | ผลต่อการออกแบบ |
|---|---|---|
| สิทธิ์แจ้งเตือน | Android 13+ ใช้ `POST_NOTIFICATIONS` runtime permission | ขอดูตัวอย่างก่อน แล้วให้ผู้ใช้เปิดรับพร; ปฏิเสธแล้วยังอ่าน log ได้ |
| Channels | Android 8+ แยกการแจ้งเตือนตาม channel; ผู้ใช้ควบคุมเสียง/การแสดงผล และแอปเปลี่ยน behavior ของ channel ที่สร้างแล้วไม่ได้ตามใจ | แยกเงินเข้า, เรื่องพิเศษ, พร และสรุป; ปุ่มไป system settings |
| ดีไซน์ system tray | Android 12+ ครอบ custom notification ด้วย standard template; พื้นที่จำกัดและแตกต่างตาม OS | ใช้ชื่อ/ไอคอน Lucky Syndrome, BigText/BigPicture; ย้ายแอนิเมชันเต็มจอไปในแอป |
| เบื้องหลัง | Doze เลื่อน jobs/network/standard alarms; WorkManager ไม่ใช่นาฬิกาปลุกตรงเวลา | แจ้งเป็นช่วงเวลา, บันทึกเรื่องในฐานข้อมูลก่อนส่ง, catch-up แบบสรุป |
| WorkManager | Periodic work มีขั้นต่ำ 15 นาที และเวลาเกิดจริงขึ้นกับ constraints/การประหยัดพลังงาน | ใช้เพื่อ reconcile ไม่ตั้ง loop ทุกนาทีหรืออ้างตรงนาที |
| Exact alarms | ต้องมีเหตุผล user-facing ที่ต้องตรงเวลาและสิทธิ์ที่เหมาะสม; Google จำกัด use cases บางแบบ | แอปพรสุ่มไม่ขอ exact-alarm permission ใน MVP |
| FCM | การได้รับ message ไม่เท่ากับ banner ปรากฏ; offline, Doze และ inactive device ทำให้ช้า/หายได้ | แยกสถานะ planned / posted / opened, ห้ามแสดง “ส่งถึงแน่นอน” |

แหล่งทางการ: [Notification permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission), [Notification channels](https://developer.android.com/develop/ui/compose/notifications/channels), [Custom notification layout](https://developer.android.com/develop/ui/views/notifications/custom-notification), [Doze and App Standby](https://developer.android.com/training/monitoring-device-state/doze-standby), [Work requests](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work), [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms), [Firebase delivery explanation](https://firebase.blog/posts/2024/07/understand-fcm-delivery-rates)

**การตัดสินใจทางเทคนิคจากข้อมูลข้างต้น:** local notifications เป็นแกนรุ่นแรก ใช้ WorkManager + durable queue และการซ่อมตารางเมื่อเปิดแอป หากเพิ่ม FCM ในอนาคต ต้องยังใช้ event ID เดียวกันทั้งใน cloud และเครื่อง การรับประกันเป็น “เรื่องที่ถูกสร้างแล้วจะไม่ถูกให้รางวัลซ้ำ” ไม่ใช่ “ระบบปฏิบัติการจะแสดง push ทุกครั้งตรงเวลา” Force-stop, ปิดเครื่อง, ปิด permission หรือ channel เป็นสถานะที่ต้องอธิบายในหน้าตรวจการแจ้งเตือน

## Lin Fa Kung และเทพอุปถัมภ์

Chinese Temples Committee ระบุ Lin Fa Kung ที่ Tai Hang สร้างเพื่อบูชา Kwun Yum (Guan Yin) และเชื่อมโยงกับ Tai Hang Fire Dragon Dance. จึงรองรับทิศทางดอกบัว กวนอิม และมังกรไฟในงานภาพ แต่ไม่ใช่หลักฐานว่าเทพสายนรกที่ชื่อผู้ใช้ระบุเป็นเทพประจำวัด [Chinese Temples Committee — Lin Fa Kung](https://www.ctc.org.hk/en/temple/%E5%A4%A7%E5%9D%91%E8%93%AE%E8%8A%B1%E5%AE%AE/)

Home Affairs Department ยืนยันประเพณียืมเงินจากท้องพระคลังกวนอิมที่วัดนี้ในวันที่ 26 เดือน 1 ตามปฏิทินจันทรคติจีน เป็นข้อมูลประเพณี ไม่ใช่คำยืนยันผลทางการเงิน แอปดัดแปลงเป็น “พรเปิดคลังเมตตา” และเงินจำลองเท่านั้น [Hong Kong Fun in 18 Districts — Lin Fa Temple](https://www.gohk.gov.hk/en/spots/spot_detail.php?spot=Lin+Fa+Temple,+Tai+Hang)

### ผลค้นเพิ่มเติม: ยืนยันเทพโชคลาภฝ่ายหยินในวัดได้แล้ว

หน้า QR ทางการของ Chinese Temples Committee สำหรับวัดระบุ **陰財神 — “Yim” Choi Sun** และเรียกอีกชื่อว่า **白無常 — Bai Wu Chang** โดยอธิบายบทบาทในคติยมโลกและการถูกนับถือด้านโชคลาภจากข้อความบนหมวก **一見發財**. นี่เป็นหลักฐานทางการว่าที่วัดมีองค์เทพสายยมโลก/โชคลาภฝ่ายหยินจริง ไม่ได้มีเฉพาะกวนอิม [CTC — Kwun Yum and Yim Choi Sun](https://www.ctc.org.hk/qr_code/%E8%A7%80%E9%9F%B3%E5%8F%8A%E9%99%B0%E8%B2%A1%E7%A5%9E/)

บทสัมภาษณ์ผู้ดูแลวัดที่ CTC เผยแพร่ยืนยันตำแหน่งองค์陰財神และเสือขาวข้างกวนอิม รวมถึงการมีแท่นไท้ส่วยด้านบน. จึงใช้เทพโชคลาภฝ่ายหยินเป็นแรงบันดาลใจที่มีแหล่งอ้างอิงได้ [CTC — Oral history of Lin Fa Kung](https://www.ctc.org.hk/%E5%A4%A7%E5%9D%91%E8%93%AE%E8%8A%B1%E5%AE%AE/)

**ส่วนที่ยังต้องแยก:** สื่อไทยใช้ชื่อ “ฮ่าวจื่อเอี๊ยะ” และเชื่อมกับวัดหลินฟ้า [Sanook — ฮ่าวจื่อเอี๊ยะ](https://www.sanook.com/horoscope/213517/). แต่แหล่ง CTC ที่ตรวจไม่ใช้ชื่อไทยหรืออักษร 孝子爺 ดังนั้นการจับคู่ชื่อไทยกับ Yim Choi Sun เป็น **ข้อสันนิษฐานที่มีบริบทสนับสนุน ไม่ใช่การยืนยันชื่อพ้องจากวัด**. ห้ามแทนชื่อด้วย Hau Wong (侯王) หรือพระกษิติครรภ์ (地藏王) โดยเดา

**การใช้ในแอป:** ใช้ patron ID `yim-choi-sun` และชื่อ “เทพโชคลาภสายนรก” (Yim Choi Sun) เป็นชื่ออ้างอิงหลัก พร้อมหมายเหตุในหน้าข้อมูลว่า “ชื่อฮ่าวจื่อเอี๊ยะพบในแหล่งภาษาไทย; ความเทียบตรงของชื่อยังไม่ได้รับการยืนยันจากวัด”. แค็ตตาล็อกสุดท้ายเปลี่ยนจาก placeholder `underworld-guardian` มาใช้ `yim-choi-sun` ที่มีแหล่งอ้างอิง แสดงบทพูดและการมอบเงินว่าเป็นเรื่องแต่งใน Lucky Syndrome ไม่อ้างว่ามาจากวัดจริง

ข้อเท็จจริงทางวัฒนธรรมอื่นของเทพแต่ละองค์เป็นรายการให้ผู้ตรวจเนื้อหาตรวจเพิ่มเติมก่อนเผยแพร่ บทสนทนา บุคลิก รางวัล และการเฝ้ามองผู้เล่นเป็น fiction ของ Lucky Syndrome ทั้งหมด ไม่อ้างคำสอนหรือการรับรองจากวัด

## ยังต้องตรวจบนเครื่องจริง

- Heads-up notification, lock screen privacy, expanded picture, สี accent และการจัดกลุ่มใน One UI เวอร์ชันที่ผู้ใช้ติดตั้ง
- โหมดประหยัดแบตเตอรี่, restricted/deep sleeping app, permission denied, DND, หลัง reboot และหลัง force-stop
- 120Hz rendering, ไทย 200% font scale, TalkBack, จอ landscape, gesture bar และ camera cutout
- ระบบ export/import และคืนข้อมูลหลัง reinstall: one-shot ใช้กับ profile เดิมที่มี backup; การลบข้อมูลโดยไม่มี backup ไม่สามารถรักษาประวัติไม่ซ้ำได้

ไม่มีการติดตั้ง APK, ส่ง notification จริง หรือทดสอบสมรรถนะเครื่อง Samsung ในขั้นเตรียมแบบนี้
