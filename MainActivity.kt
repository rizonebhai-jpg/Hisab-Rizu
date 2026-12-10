package com.hisabrizu.app

import android.os.Bundle
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF102B50)
private val Blue = Color(0xFF1769AA)
private val Pale = Color(0xFFEAF3FC)
private val Green = Color(0xFF168653)
private val Red = Color(0xFFC44B4B)

data class Entry(val title: String, val amount: Double, val type: String, val category: String, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HisabRizuApp() }
    }
}

@Composable
fun HisabRizuApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hisab_rizu", Context.MODE_PRIVATE) }
    var password by remember { mutableStateOf(prefs.getString("password", "") ?: "") }
    var isLoggedIn by remember { mutableStateOf(password.isEmpty()) }
    var loginInput by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var language by remember { mutableStateOf(prefs.getString("language", "bn") ?: "bn") }
    var entries by remember { mutableStateOf(loadEntries(prefs)) }
    var budget by remember { mutableStateOf(prefs.getString("budget", "") ?: "") }
    var showAdd by remember { mutableStateOf(false) }
    var addType by remember { mutableStateOf("expense") }
    var showBudget by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    val bn = language == "bn"
    val income = entries.filter { it.type == "income" }.sumOf { it.amount }
    val expense = entries.filter { it.type == "expense" }.sumOf { it.amount }
    val savings = (income - expense).coerceAtLeast(0.0)
    val currency = if (bn) "৳" else "BDT "

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, secondary = Green, background = Color(0xFFF5F8FC))) {
        if (!isLoggedIn) {
            LoginScreen(bn, loginInput, { loginInput = it }, password, {
                if (it == password) isLoggedIn = true else Toast.makeText(context, if (bn) "পাসওয়ার্ড সঠিক নয়" else "Incorrect password", Toast.LENGTH_SHORT).show()
            })
        } else {
            Scaffold(
                topBar = {
                    TopAppBarSimple(
                        title = "Hisab Rizu",
                        languageLabel = if (bn) "EN" else "বাংলা",
                        onLanguage = {
                            language = if (bn) "en" else "bn"
                            prefs.edit().putString("language", language).apply()
                        },
                        onLock = { isLoggedIn = false }
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(onClick = { showAdd = true }, containerColor = Blue, contentColor = Color.White) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                },
                containerColor = Color(0xFFF5F8FC)
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        BalanceCard(
                            balance = income - expense, income = income, expense = expense,
                            currency = currency,
                            labels = if (bn) listOf("মোট ব্যালেন্স", "আয়", "ব্যয়") else listOf("TOTAL BALANCE", "INCOME", "EXPENSE")
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActionTile(if (bn) "বাজেট" else "Budget", Icons.Default.AccountBalanceWallet, Modifier.weight(1f)) { showBudget = true }
                            ActionTile(if (bn) "রিপোর্ট" else "Reports", Icons.Default.BarChart, Modifier.weight(1f)) { showReport = true }
                            ActionTile(if (bn) "পাসওয়ার্ড" else "Password", Icons.Default.Lock, Modifier.weight(1f)) { showPassword = true }
                        }
                    }
                    item {
                        Text(if (bn) "সঞ্চয়ের হিসাব" else "Savings", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Navy)
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(currency + money(savings), color = Green, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text(if (bn) "আয় থেকে ব্যয় বাদ দিয়ে" else "Income minus expenses", color = Color.Gray)
                            }
                        }
                    }
                    item { Text(if (bn) "সাম্প্রতিক লেনদেন" else "Recent transactions", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Navy) }
                    if (entries.isEmpty()) {
                        item { Text(if (bn) "এখনো কোনো লেনদেন যোগ করা হয়নি। + চাপ দিয়ে শুরু করো।" else "No transactions yet. Tap + to add one.", color = Color.Gray) }
                    } else {
                        items(entries.reversed()) { entry -> EntryRow(entry, currency) }
                    }
                    item {
                        Text(if (bn) "ডেটা এই ফোনেই সংরক্ষিত থাকে। নিয়মিত PDF রিপোর্ট ব্যাকআপ রাখো।" else "Your data is stored on this device. Export PDF reports regularly.", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showAdd) AddEntryDialog(bn, addType, { addType = it }, onDismiss = { showAdd = false }) { entry ->
        entries = entries + entry
        saveEntries(prefs, entries)
        showAdd = false
    }
    if (showBudget) BudgetDialog(bn, budget, { showBudget = false }) { value ->
        budget = value; prefs.edit().putString("budget", value).apply(); showBudget = false
    }
    if (showPassword) PasswordDialog(bn, newPassword, { newPassword = it }, { showPassword = false }) { value ->
        password = value; prefs.edit().putString("password", value).apply(); newPassword = ""; showPassword = false
        Toast.makeText(context, if (bn) "পাসওয়ার্ড সেট হয়েছে" else "Password saved", Toast.LENGTH_SHORT).show()
    }
    if (showReport) ReportDialog(bn, entries, budget, currency, { showReport = false }) {
        exportPdf(context, entries, income, expense, budget, bn)
        showReport = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarSimple(title: String, languageLabel: String, onLanguage: () -> Unit, onLock: () -> Unit) {
    TopAppBar(
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        actions = {
            TextButton(onClick = onLanguage) { Text(languageLabel, color = Color.White, fontWeight = FontWeight.Bold) }
            IconButton(onClick = onLock) { Icon(Icons.Default.Lock, null, tint = Color.White) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy)
    )
}

@Composable
fun LoginScreen(bn: Boolean, value: String, onValue: (String) -> Unit, password: String, onLogin: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Navy).padding(26.dp), verticalArrangement = Arrangement.Center) {
        Text("Hisab Rizu", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(if (bn) "আপনার ব্যক্তিগত হিসাব" else "Your personal finance", color = Color(0xFFBBD5EF))
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(value, onValue, label = { Text(if (bn) "পাসওয়ার্ড" else "Password") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedLabelColor = Color.White, unfocusedLabelColor = Color.LightGray))
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onLogin(value) }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "লগইন" else "Login") }
        if (password.isEmpty()) Text(if (bn) "প্রথমবার প্রবেশের পর পাসওয়ার্ড সেট করো।" else "Set a password after entering the app.", color = Color.White)
    }
}

@Composable
fun BalanceCard(balance: Double, income: Double, expense: Double, currency: String, labels: List<String>) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Navy)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(labels[0], color = Color(0xFFBBD5EF), fontSize = 13.sp)
            Text(currency + money(balance), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text(labels[1], color = Color(0xFF9DE0B6)); Text(currency + money(income), color = Color.White, fontWeight = FontWeight.SemiBold) }
                Column(horizontalAlignment = Alignment.End) { Text(labels[2], color = Color(0xFFFFB9B9)); Text(currency + money(expense), color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun ActionTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Blue)
            Spacer(Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = Navy)
        }
    }
}

@Composable
fun EntryRow(entry: Entry, currency: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (entry.type == "income") Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = if (entry.type == "income") Green else Red)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(entry.title, fontWeight = FontWeight.SemiBold, color = Navy)
                Text("${entry.category} • ${entry.date}", color = Color.Gray, fontSize = 12.sp)
            }
            Text((if (entry.type == "income") "+" else "−") + currency + money(entry.amount), color = if (entry.type == "income") Green else Red, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AddEntryDialog(bn: Boolean, type: String, onType: (String) -> Unit, onDismiss: () -> Unit, onSave: (Entry) -> Unit) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (bn) "অন্যান্য" else "Other") }
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (bn) "লেনদেন যোগ করো" else "Add transaction") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == "income", onClick = { onType("income") }, label = { Text(if (bn) "আয়" else "Income") })
                FilterChip(selected = type == "expense", onClick = { onType("expense") }, label = { Text(if (bn) "ব্যয়" else "Expense") })
            }
            OutlinedTextField(title, { title = it }, label = { Text(if (bn) "বিবরণ" else "Description") }, singleLine = true)
            OutlinedTextField(amount, { amount = it }, label = { Text(if (bn) "পরিমাণ (টাকা)" else "Amount (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            OutlinedTextField(category, { category = it }, label = { Text(if (bn) "ক্যাটাগরি" else "Category") }, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = {
        val a = amount.toDoubleOrNull()
        if (title.isNotBlank() && a != null && a > 0) onSave(Entry(title.trim(), a, type, category.trim(), date))
    }) { Text(if (bn) "সংরক্ষণ" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (bn) "বাতিল" else "Cancel") } })
}

@Composable
fun BudgetDialog(bn: Boolean, current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(current) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (bn) "মাসিক বাজেট" else "Monthly budget") }, text = {
        OutlinedTextField(value, { value = it }, label = { Text(if (bn) "বাজেট (টাকা)" else "Budget (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }, confirmButton = { TextButton(onClick = { if (value.toDoubleOrNull() != null) onSave(value) }) { Text(if (bn) "সেভ" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (bn) "বাতিল" else "Cancel") } })
}

@Composable
fun PasswordDialog(bn: Boolean, value: String, onValue: (String) -> Unit, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (bn) "পাসওয়ার্ড সেট করো" else "Set password") }, text = {
        OutlinedTextField(value, onValue, label = { Text(if (bn) "নতুন পাসওয়ার্ড" else "New password") }, visualTransformation = PasswordVisualTransformation())
    }, confirmButton = { TextButton(onClick = { if (value.length >= 4) onSave(value) }) { Text(if (bn) "সেভ" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (bn) "বাতিল" else "Cancel") } })
}

@Composable
fun ReportDialog(bn: Boolean, entries: List<Entry>, budget: String, currency: String, onDismiss: () -> Unit, onPdf: () -> Unit) {
    val inc = entries.filter { it.type == "income" }.sumOf { it.amount }
    val exp = entries.filter { it.type == "expense" }.sumOf { it.amount }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (bn) "রিপোর্ট সারাংশ" else "Report summary") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text((if (bn) "মোট আয়: " else "Income: ") + currency + money(inc))
            Text((if (bn) "মোট ব্যয়: " else "Expense: ") + currency + money(exp))
            Text((if (bn) "সঞ্চয়: " else "Savings: ") + currency + money(inc-exp))
            Text((if (bn) "মাসিক বাজেট: " else "Monthly budget: ") + (budget.ifBlank { "—" }))
            Text(if (bn) "PDF রিপোর্ট ফোনে সেভ করার জন্য নিচের বোতাম চাপো।" else "Tap below to save a PDF report on your phone.")
        }
    }, confirmButton = { TextButton(onClick = onPdf) { Text(if (bn) "PDF ডাউনলোড" else "Export PDF") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (bn) "বন্ধ" else "Close") } })
}

fun loadEntries(prefs: android.content.SharedPreferences): List<Entry> {
    return try {
        val arr = JSONArray(prefs.getString("entries", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Entry(o.getString("title"), o.getDouble("amount"), o.getString("type"), o.getString("category"), o.getString("date"))
        }
    } catch (_: Exception) { emptyList() }
}

fun saveEntries(prefs: android.content.SharedPreferences, entries: List<Entry>) {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(JSONObject().put("title", e.title).put("amount", e.amount).put("type", e.type).put("category", e.category).put("date", e.date))
    }
    prefs.edit().putString("entries", arr.toString()).apply()
}

fun exportPdf(context: Context, entries: List<Entry>, income: Double, expense: Double, budget: String, bn: Boolean) {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas = page.canvas
    val paint = Paint().apply { textSize = 18f; color = android.graphics.Color.rgb(16,43,80); isAntiAlias = true }
    canvas.drawText("Hisab Rizu - Finance Report", 40f, 55f, paint)
    paint.textSize = 12f
    paint.color = android.graphics.Color.DKGRAY
    canvas.drawText("Generated: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()), 40f, 82f, paint)
    canvas.drawText("Income: BDT " + money(income), 40f, 120f, paint)
    canvas.drawText("Expense: BDT " + money(expense), 40f, 145f, paint)
    canvas.drawText("Savings: BDT " + money(income-expense), 40f, 170f, paint)
    canvas.drawText("Monthly budget: " + budget.ifBlank { "Not set" }, 40f, 195f, paint)
    var y = 240f
    canvas.drawText("Transactions", 40f, y, paint); y += 24f
    entries.takeLast(24).forEach { e ->
        if (y > 800f) return@forEach
        canvas.drawText("${e.date} | ${e.title.take(22)} | ${e.type} | BDT ${money(e.amount)}", 40f, y, paint)
        y += 22f
    }
    doc.finishPage(page)
    try {
        val filename = "HisabRizu-${System.currentTimeMillis()}.pdf"
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, filename)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
        } else {
            val file = java.io.File(context.getExternalFilesDir(null), filename)
            java.io.FileOutputStream(file).use { doc.writeTo(it) }
        }
        Toast.makeText(context, "PDF exported", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "PDF export failed: ${e.message}", Toast.LENGTH_LONG).show()
    } finally { doc.close() }
}

fun money(value: Double): String = String.format(Locale.US, "%,.2f", value)
