package com.wadialnile.cards

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.SecureRandom

private val Navy = Color(0xFF174F8F)
private val Blue = Color(0xFF2F70B7)
private val Gold = Color(0xFFB78A3D)
private val Pale = Color(0xFFF3F6FB)
private val Red = Color(0xFFB64D4D)

data class RouterItem(val id: Long, val name: String, val host: String, val port: String, val username: String, val version: String, val method: String)
data class Voucher(val username: String, val password: String, val profile: String, val duration: String, val price: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WadiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WadiApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("home") }
    var role by remember { mutableStateOf("المدير") }
    var routers by remember { mutableStateOf(loadRouters(context)) }
    var vouchers by remember { mutableStateOf(emptyList<Voucher>()) }
    var notice by remember { mutableStateOf("مرحباً بك في WADI ALNILE CARDS") }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { writeVoucherPdf(it, vouchers) }
        }.onSuccess { notice = "تم حفظ ملف PDF." }.onFailure { notice = "فشل حفظ PDF: ${it.message}" }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Gold, background = Pale, surface = Color.White)) {
        Scaffold(
            containerColor = Pale,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("WADI ALNILE CARDS", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text("أمانة وثقة • ${if (role == "المدير") "لوحة المدير" else "بوابة العميل"}", color = Color.White.copy(alpha = .82f), fontSize = 11.sp)
                        }
                    },
                    actions = {
                        TextButton(onClick = { role = if (role == "المدير") "العميل" else "المدير" }) {
                            Text(if (role == "المدير") "عرض العميل" else "عرض المدير", color = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    val entries = listOf(
                        Triple("home", "الرئيسية", Icons.Default.Dashboard),
                        Triple("cards", "الكروت", Icons.Default.CreditCard),
                        Triple("routers", "الراوترات", Icons.Default.Router),
                        Triple("radar", "الرادار", Icons.Default.Radar),
                        Triple("account", "حسابي", Icons.Default.Person)
                    )
                    entries.forEach { (key, label, icon) ->
                        NavigationBarItem(selected = tab == key, onClick = { tab = key }, icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
            }
        ) { pad ->
            when (tab) {
                "home" -> Dashboard(Modifier.padding(pad), role, routers.size, vouchers.size, notice,
                    { tab = "cards" }, { tab = "routers" }, { tab = "radar" }, { tab = "account" })
                "cards" -> CardsPage(Modifier.padding(pad), routers, vouchers, { vouchers = it; notice = "تم إنشاء ${it.size} كرت محلياً فقط؛ لم يتم رفعه إلى الراوتر." },
                    { pdfLauncher.launch("WadiNile-Cards.pdf") }, { printVouchers(context, vouchers); notice = "أُرسلت المهمة إلى خدمة الطباعة في أندرويد." })
                "routers" -> RoutersPage(Modifier.padding(pad), routers, { routers = it; saveRouters(context, it); notice = "تم حفظ قائمة الراوترات على الهاتف." }, { notice = it })
                "radar" -> RadarPage(Modifier.padding(pad), routers)
                else -> AccountPage(Modifier.padding(pad), role, { role = it }, { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/23560050041"))) })
            }
        }
    }
}

@Composable
private fun Dashboard(modifier: Modifier, role: String, routerCount: Int, cardCount: Int, notice: String,
                      cards: () -> Unit, routers: () -> Unit, radar: () -> Unit, account: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("مرحباً بك في وادي النيل", color = Color.White.copy(.8f))
                    Text(if (role == "المدير") "إدارة شبكاتك من مكان واحد" else "تابع بطاقاتك وخدماتك", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("WADI ALNILE • HOTSPOT MANAGEMENT", color = Color.White.copy(.8f), fontSize = 11.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Metric("الراوترات المسجلة", routerCount.toString(), Icons.Default.Router, Modifier.weight(1f))
                Metric("كروت الدفعة", cardCount.toString(), Icons.Default.ConfirmationNumber, Modifier.weight(1f))
            }
        }
        item { SectionHeading("الوصول السريع") }
        item { QuickTile("توليد وطباعة الكروت", "Hotspot • PDF • طباعة", Icons.Default.Print, cards) }
        item { QuickTile("إدارة الراوترات", "إضافة الفروع وإعدادات الاتصال", Icons.Default.SettingsEthernet, routers) }
        item { QuickTile("الرادار", "اكتشاف ومراقبة أجهزة الشبكة", Icons.Default.Radar, radar) }
        item { QuickTile("الحساب والاشتراك", "الصلاحيات والتجديد والدعم", Icons.Default.VerifiedUser, account) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E4))) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = Gold)
                    Spacer(Modifier.width(8.dp))
                    Text("حالة الربط: الواجهات جاهزة، والاتصال الفعلي بالسيرفر والراوتر قيد التطوير.", fontSize = 12.sp)
                }
            }
        }
        item { Text(notice, color = Navy, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable private fun Metric(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier = modifier) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, tint = Blue); Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Navy); Text(label, fontSize = 11.sp)
    } }
}
@Composable private fun SectionHeading(t: String) { Text(t, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Navy) }
@Composable private fun QuickTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { action() }, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0xFFE6EFFA), shape = RoundedCornerShape(12.dp)) { Icon(icon, null, Modifier.padding(12.dp), tint = Navy) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, fontSize = 11.sp, color = Color.Gray) }
            Icon(Icons.Default.ChevronLeft, null)
        }
    }
}

@Composable
private fun CardsPage(modifier: Modifier, routers: List<RouterItem>, vouchers: List<Voucher>, onGenerate: (List<Voucher>) -> Unit, onPdf: () -> Unit, onPrint: () -> Unit) {
    var target by remember { mutableStateOf(routers.firstOrNull()?.name ?: "") }
    var count by remember { mutableStateOf("10") }
    var profile by remember { mutableStateOf("default") }
    var duration by remember { mutableStateOf("1d") }
    var price by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SectionHeading("توليد كروت Hotspot")
        if (routers.isEmpty()) Text("لم تتم إضافة راوتر بعد. يمكنك إعداد الكروت محلياً، لكن ربطها براوتر يتطلب اتصالاً آمناً.")
        else {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded, { expanded = it }) {
                OutlinedTextField(target, {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(), label = { Text("الراوتر المستهدف") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) })
                ExposedDropdownMenu(expanded, { expanded = false }) { routers.forEach { r -> DropdownMenuItem(text = { Text(r.name) }, onClick = { target = r.name; expanded = false }) } }
            }
        }
        OutlinedTextField(count, { count = it.filter(Char::isDigit).take(3) }, label = { Text("عدد الكروت (1–500)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(profile, { profile = it }, label = { Text("Hotspot Profile") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(duration, { duration = it }, label = { Text("المدة (مثال 1d أو 3h)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(price, { price = it }, label = { Text("السعر (اختياري)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onGenerate(makeVouchers((count.toIntOrNull() ?: 1).coerceIn(1, 500), profile, duration, price)) },
            enabled = count.toIntOrNull() in 1..500, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AutoAwesome, null); Text("إنشاء الكروت") }
        if (vouchers.isNotEmpty()) {
            Text("عدد الكروت: ${vouchers.size} • الراوتر: ${target.ifBlank { "غير محدد" }}", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPdf, modifier = Modifier.weight(1f)) { Icon(Icons.Default.PictureAsPdf, null); Text("PDF") }
                Button(onClick = onPrint, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Print, null); Text("طباعة") }
            }
            LazyColumn(Modifier.weight(1f)) { items(vouchers.take(30)) { v ->
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text("USER: ${v.username}", fontWeight = FontWeight.Bold); Text("PASS: ${v.password}", fontSize = 12.sp); Text("${v.profile} • ${v.duration}", fontSize = 11.sp) }
                        Text(v.price)
                    }
                }
            } }
        }
    }
}

@Composable
private fun RoutersPage(modifier: Modifier, routers: List<RouterItem>, onChange: (List<RouterItem>) -> Unit, notice: (String) -> Unit) {
    var name by remember { mutableStateOf("") }; var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8729") }; var username by remember { mutableStateOf("wadi-api") }
    var version by remember { mutableStateOf("RouterOS v7") }; var method by remember { mutableStateOf("WireGuard VPN") }
    var versionOpen by remember { mutableStateOf(false) }; var methodOpen by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading("إدارة عدة راوترات")
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("اسم الفرع") })
        OutlinedTextField(host, { host = it }, Modifier.fillMaxWidth(), label = { Text("IP داخلي أو DNS عبر VPN") })
        OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(), label = { Text("API-SSL Port (8729)") })
        OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("اسم مستخدم API محدود الصلاحيات") })
        ExposedDropdownMenuBox(versionOpen, { versionOpen = it }) {
            OutlinedTextField(version, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("إصدار RouterOS") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(versionOpen) })
            ExposedDropdownMenu(versionOpen, { versionOpen = false }) { listOf("RouterOS v6", "RouterOS v7").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { version = it; versionOpen = false }) } }
        }
        ExposedDropdownMenuBox(methodOpen, { methodOpen = it }) {
            OutlinedTextField(method, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("طريقة الاتصال") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(methodOpen) })
            ExposedDropdownMenu(methodOpen, { methodOpen = false }) { listOf("WireGuard VPN", "سيرفر مركزي").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { method = it; methodOpen = false }) } }
        }
        Button(onClick = {
            if (name.isBlank() || host.isBlank() || port.toIntOrNull() == null) notice("أكمل الاسم والعنوان والمنفذ.")
            else { onChange(routers + RouterItem(System.currentTimeMillis(), name.trim(), host.trim(), port, username.trim(), version, method)); name = ""; host = ""; notice("تم حفظ تعريف الراوتر محلياً؛ لم يتم اختباره أو الاتصال به.") }
        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("إضافة راوتر") }
        Text("الفروع المسجلة (${routers.size})", fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f)) { items(routers) { r ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(r.name, fontWeight = FontWeight.Bold); Text("${r.host}:${r.port} • ${r.version}", fontSize = 11.sp); Text("${r.method} • غير متصل (لم يربط بعد)", color = Red, fontSize = 11.sp) }
                    IconButton(onClick = { onChange(routers.filterNot { it.id == r.id }) }) { Icon(Icons.Default.Delete, null, tint = Red) }
                }
            }
        } }
        Text("أمان: لا تفتح API مباشرة على الإنترنت. استخدم VPN وAPI-SSL، وأنشئ مستخدماً بصلاحيات أقل ما يمكن.", fontSize = 11.sp, color = Red)
    }
}

@Composable
private fun RadarPage(modifier: Modifier, routers: List<RouterItem>) {
    var scanning by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("رادار الشبكة")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Radar, null, tint = Blue, modifier = Modifier.size(62.dp))
                Text("اكتشاف ومراقبة الأجهزة", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("واجهة الرادار جاهزة؛ الفحص الحي يحتاج أذونات الشبكة وخدمة Backend متصلة بالراوتر.", fontSize = 12.sp)
                Button(onClick = { scanning = !scanning }) { Text(if (scanning) "إيقاف المعاينة" else "بدء معاينة الرادار") }
                if (scanning) Text("وضع المعاينة فقط — لا يجري فحصاً فعلياً.")
            }
        }
        Text("الراوترات المعرفة: ${routers.size}")
        routers.forEach { r -> ListItem(headlineContent = { Text(r.name) }, supportingContent = { Text("${r.host} • حالة الاتصال غير متاحة حتى ربط الخدمة") }, leadingContent = { Icon(Icons.Default.Router, null) }) }
        SectionHeading("وظائف الرادار المخطط لها")
        Text("• اكتشاف أجهزة الشبكة المحلية\n• عرض عملاء Hotspot المتصلين\n• حالة كل جهاز وإشارة الاتصال\n• البحث عن IP وMAC واسم الجهاز\n• سجل الأحداث والتنبيهات")
    }
}

@Composable
private fun AccountPage(modifier: Modifier, role: String, onRole: (String) -> Unit, support: () -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("الحساب والصلاحيات")
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("نوع العرض الحالي: $role", fontWeight = FontWeight.Bold)
            Text("تبديل العرض هنا للمعاينة فقط؛ تسجيل الدخول والتحقق من صلاحية المدير يجب أن يتم على الخادم.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onRole("المدير") }, modifier = Modifier.weight(1f)) { Text("المدير") }
                Button(onClick = { onRole("العميل") }, modifier = Modifier.weight(1f)) { Text("العميل") }
            }
        } }
        SectionHeading("الاشتراكات")
        Text("تجربة مجانية 3 أيام • تجديد شهري أو سنوي • تفعيل يدوي بواسطة المدير (يحتاج خادم تراخيص).")
        Text("وسائل الدعم: +23560050041\n60050041m@gmail.com")
        Button(onClick = support, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Chat, null); Text("التواصل عبر واتساب") }
        Text("النسخ الاحتياطي، الرسائل، التقارير المالية، الحظر، والتحكم السريع ستُربط بخدمات النظام في مراحل التطوير التالية.", fontSize = 12.sp)
    }
}

private fun makeVouchers(n: Int, profile: String, duration: String, price: String): List<Voucher> {
    val random = SecureRandom(); val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    fun token() = (1..6).map { chars[random.nextInt(chars.length)] }.joinToString("")
    return (1..n).map { Voucher("WN${token()}", token(), profile.ifBlank { "default" }, duration.ifBlank { "1d" }, price) }
}
private fun loadRouters(c: Context): List<RouterItem> = runCatching {
    val a = JSONArray(c.getSharedPreferences("wadi", Context.MODE_PRIVATE).getString("routers", "[]"))
    (0 until a.length()).map { i -> a.getJSONObject(i).let { RouterItem(it.getLong("id"), it.getString("name"), it.getString("host"), it.getString("port"), it.getString("username"), it.getString("version"), it.getString("method")) } }
}.getOrDefault(emptyList())
private fun saveRouters(c: Context, list: List<RouterItem>) {
    val a = JSONArray()
    list.forEach { r -> a.put(JSONObject().put("id", r.id).put("name", r.name).put("host", r.host).put("port", r.port).put("username", r.username).put("version", r.version).put("method", r.method)) }
    c.getSharedPreferences("wadi", Context.MODE_PRIVATE).edit().putString("routers", a.toString()).apply()
}
private fun writeVoucherPdf(out: OutputStream, vouchers: List<Voucher>) {
    val doc = PdfDocument(); val perPage = 8; val pages = ((vouchers.size + perPage - 1) / perPage).coerceAtLeast(1)
    val heading = Paint().apply { textSize = 18f; isFakeBoldText = true }; val body = Paint().apply { textSize = 12f }
    for (p in 0 until pages) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, p + 1).create()); val canvas = page.canvas
        canvas.drawText("WADI ALNILE CARDS - HOTSPOT VOUCHERS", 30f, 38f, heading)
        vouchers.drop(p * perPage).take(perPage).forEachIndexed { i, v ->
            val y = 75f + i * 92f
            canvas.drawRoundRect(25f, y, 570f, y + 78f, 8f, 8f, Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1.2f })
            canvas.drawText("USERNAME: ${v.username}", 40f, y + 25f, heading)
            canvas.drawText("PASSWORD: ${v.password}", 40f, y + 49f, body)
            canvas.drawText("Profile: ${v.profile}   Time: ${v.duration}   Price: ${v.price}", 280f, y + 49f, body)
        }
        doc.finishPage(page)
    }
    doc.writeTo(out); doc.close()
}
private fun printVouchers(context: Context, vouchers: List<Voucher>) {
    if (vouchers.isEmpty()) return
    val file = File(context.cacheDir, "wadi-vouchers-print.pdf")
    FileOutputStream(file).use { writeVoucherPdf(it, vouchers) }
    val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    manager.print("WADI ALNILE CARDS", object : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancellationSignal?.isCanceled == true) callback.onLayoutCancelled() else callback.onLayoutFinished(PrintDocumentInfo.Builder("WadiNile-Cards.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), true)
        }
        override fun onWrite(pages: Array<out android.print.PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?, callback: WriteResultCallback) {
            runCatching { file.inputStream().use { input -> FileOutputStream(destination.fileDescriptor).use { input.copyTo(it) } }; callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES)) }
                .onFailure { callback.onWriteFailed(it.message) }
        }
    }, null)
}
