# Lucky Syndrome — direction before prototyping

วันที่ 9 ธันวาคม 2026 • งาน pre-production ไม่ใช่แอป Android ที่ติดตั้งได้

## สิ่งที่ต้องรู้สึก
ตื่นขึ้นมาในชีวิตปกติ แต่ได้รับระบบมหาโชคระดับ 777: เทพหลายองค์ส่งข่าวดีมาตลอดวัน ทุกชิ้นมีที่มา ทุกเหตุการณ์มีเรื่องราว และเหตุการณ์สำคัญที่ผ่านไปแล้วไม่ย้อนมาซ้ำ

## ภาษาภาพ
- สีหลัก: obsidian lacquer #100D0A, deep red #461B18, imperial gold #E9C77D, warm ivory #FFF2D5, jade #0D5749, harbor #092930
- Typography: Noto Serif Thai สำหรับหัวเรื่องคล้ายนิยาย; Noto Sans Thai สำหรับรายการและปุ่ม; Georgia สำหรับตัวเลขพิธีการ 777 และยอดรางวัลขนาดใหญ่
- หน้าจอ: ภาพโลกแฟนตาซีแนวตั้งด้านบน → สถานะผู้ถูกเลือก → ของขวัญที่เปิดได้ → รายการโชค → navigation ในระยะนิ้วโป้ง
- ข้อความและปุ่มต้องมีพื้นหลังทึบพออ่านชัด หลีกเลี่ยงวางย่อหน้าทับภาพละเอียด
- จุดเด่นคือพิธีเปิดท้องพระคลัง ไม่ใช้การ์ดทุกชิ้นเป็นกล่องเหมือน dashboard ธุรกิจ

## Three composition studies (before final selection)
```
Imperial                  Jade                       Harbour
title + seal              title + moon               city + signal
palace illustration       lotus illustration         dragon skyline
777 + chosen status       balance + patron           patron message feed
daily imperial edict      daily blessing             narrative dispatch
recent fortune            treasury entries           event ticket
bottom navigation         bottom navigation          bottom navigation
```

ภาพประกอบ 3 ทิศทางเป็นวัตถุดิบกลางสำหรับทีมที่ชนะ ไม่ใช่การกำหนดผลการแข่งขันล่วงหน้า

## Review against brief
เลือกทอง/รักดำ/หยกจากวัสดุวัดและงานช่างจีน ไม่ใช่ gradient dashboard ทั่วไป; ให้ภาพประตูวังและมังกรเป็นจุดจำหลัก; ส่วน UI เบาลงเพื่ออ่าน noti ได้ทั้งวัน เลข 777 เป็นค่าคงที่ของเนื้อเรื่อง ไม่ใช่คะแนนขึ้นลงหรือสัญญาผลลัพธ์จริง

## Prototype boundary
เว็บพรีวิวใช้เพื่อเทียบ 3 แนวทาง ดู notification, animation, event log และ resource library เท่านั้น ไม่ส่ง push จริง ไม่มีธนาคาร ไม่มีการโอนเงิน และไม่เชื่อมบัญชีใด ๆ การแจ้งเตือนจริงใน Android จะใช้ระบบ native และมีข้อจำกัดตาม docs/research.md
