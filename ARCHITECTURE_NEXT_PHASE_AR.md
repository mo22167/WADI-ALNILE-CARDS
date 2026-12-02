# مخطط المرحلة التالية

## خدمات الخادم
- Authentication & RBAC: مدير عام، مدير فرع، عميل.
- Router Registry: ربط كل راوتر بفرع ونفق VPN.
- MikroTik Adapter: RouterOS v6/v7 عبر API-SSL.
- Voucher Service: توليد دفعات وإنشاء/تعطيل Hotspot users ومزامنة الحالة.
- Radar Service: Hotspot active، DHCP leases، ARP، interfaces، system health.
- Billing & License: trial 3 days، تفعيل يدوي، اشتراك شهري/سنوي.
- Audit & Reports: سجل العمليات، المبيعات، الإيرادات، النسخ الاحتياطي.
- Notification Service: تنبيهات انقطاع الراوتر وانخفاض مخزون الكروت.

## الأمان
- لا تستخدم كلمة مرور admin الافتراضية.
- لا تفتح TCP/8728 أو 8729 للعامة.
- WireGuard أو شبكة خاصة بين الخادم والراوتر.
- API-SSL، شهادات موثوقة، ومستخدم RouterOS بصلاحيات دقيقة.
- تشفير أسرار الاتصال، وتسجيل كل أمر إداري.
- عزل بيانات العملاء والفروع على مستوى الخادم.

## قرارات مطلوبة قبل تنفيذ الربط الحقيقي
- نوع VPS ونظام تشغيله.
- عدد الراوترات والفروع المتوقع.
- موديلات RouterOS v6/v7 الفعلية.
- موديل الطابعة الحرارية: 58mm أو 80mm، Bluetooth أو Wi-Fi/USB.
- هل يوجد Hotspot Profile موحد أم تختلف البروفايلات بين الفروع؟
