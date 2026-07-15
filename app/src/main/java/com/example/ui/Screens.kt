package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color as GColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// --- APP DRAWER SECTIONS ---
enum class DrawerSection(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DASHBOARD("لوحة التحكم", Icons.Default.Dashboard),
    PARTIES("الأطراف والمندوبات", Icons.Default.People),
    ORDERS("الطلبيات والمنتجات", Icons.Default.ShoppingCart),
    PAYMENTS("الحسابات والمدفوعات", Icons.Default.AccountBalanceWallet),
    SHIPMENTS("الشحنات والمطابقة في السعودية", Icons.Default.LocalShipping),
    SORTING("الفرز وتجهيز الشحنات", Icons.Default.Layers),
    DELIVERY("التسليم في اليمن", Icons.Default.CheckCircle),
    REPORTS("التقارير والكشوفات", Icons.Default.Assessment),
    BACKUP("النسخ الاحتياطي والاستعادة", Icons.Default.Backup),
    SETTINGS("الإعدادات", Icons.Default.Settings)
}

// --- SPLASH SCREEN ---
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2000)
        onFinished()
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2A1B28), // Deep rich plum-black matching DarkBackground
                        Color(0xFF1F121E)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_brand_logo),
                contentDescription = "شعار سارة الحاج",
                modifier = Modifier
                    .size(160.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .border(2.dp, Color(0xFFE91E63).copy(alpha = 0.5f), RoundedCornerShape(36.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "سارة الحاج",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "نظام الإدارة الفاخر المتكامل",
                color = Color(0xFFCE93D8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(36.dp))
            CircularProgressIndicator(
                color = Color(0xFFE91E63),
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppNavigation(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }

    // Enforce RTL direction for full Arabic Native layout
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (showSplash) {
            SplashScreen(onFinished = { showSplash = false })
        } else if (!isLoggedIn) {
            LoginScreen(viewModel)
        } else {
            val sectionBackStack = remember { mutableStateListOf<DrawerSection>(DrawerSection.DASHBOARD) }
            var currentSection by remember { mutableStateOf(DrawerSection.DASHBOARD) }
            var showLogoutDialog by remember { mutableStateOf(false) }

            fun navigateToSection(section: DrawerSection) {
                if (currentSection != section) {
                    sectionBackStack.removeAll { it == section }
                    sectionBackStack.add(section)
                    currentSection = section
                }
            }

            // Back button handling: Pop from backstack or close the open navigation drawer
            BackHandler(enabled = sectionBackStack.size > 1 || drawerState.isOpen) {
                if (drawerState.isOpen) {
                    coroutineScope.launch { drawerState.close() }
                } else if (sectionBackStack.size > 1) {
                    sectionBackStack.removeAt(sectionBackStack.lastIndex)
                    currentSection = sectionBackStack.lastOrNull() ?: DrawerSection.DASHBOARD
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(300.dp)
                    ) {
                        // Header (With high-fidelity branding logo "سارة الحاج")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .drawBehind {
                                    // Elegant golden/pink concentric branding shapes
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.08f),
                                        radius = 220f,
                                        center = androidx.compose.ui.geometry.Offset(size.width * 0.95f, size.height * 0.15f)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.04f),
                                        radius = 360f,
                                        center = androidx.compose.ui.geometry.Offset(size.width * 0.8f, size.height * 0.35f)
                                    )
                                }
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_brand_logo),
                                        contentDescription = "شعار سارة الحاج",
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column {
                                        Text(
                                            text = "سارة الحاج",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = "نظام الإدارة المتكامل",
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "حساب الأعمال الرسمي الموثق",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Navigation Items
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            items(DrawerSection.values()) { section ->
                                NavigationDrawerItem(
                                    icon = { Icon(imageVector = section.icon, contentDescription = null) },
                                    label = { Text(text = section.title, fontWeight = FontWeight.SemiBold) },
                                    selected = currentSection == section,
                                    onClick = {
                                        navigateToSection(section)
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        // Logout Item
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        NavigationDrawerItem(
                            icon = { Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            label = { Text(text = "تسجيل الخروج", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                            selected = false,
                            onClick = {
                                showLogoutDialog = true
                                coroutineScope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { 
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_brand_logo),
                                        contentDescription = "شعار سارة الحاج",
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Text(text = currentSection.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                                    Icon(imageVector = Icons.Default.Menu, contentDescription = "القائمة الجانبية")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                titleContentColor = MaterialTheme.colorScheme.onPrimary,
                                navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        when (currentSection) {
                            DrawerSection.DASHBOARD -> DashboardScreen(viewModel, onNavigate = { navigateToSection(it) })
                            DrawerSection.PARTIES -> PartiesScreen(viewModel)
                            DrawerSection.ORDERS -> OrdersScreen(viewModel)
                            DrawerSection.PAYMENTS -> PaymentsScreen(viewModel)
                            DrawerSection.SHIPMENTS -> ShipmentsScreen(viewModel)
                            DrawerSection.SORTING -> SortingScreen(viewModel)
                            DrawerSection.DELIVERY -> DeliveryScreen(viewModel)
                            DrawerSection.REPORTS -> ReportsScreen(viewModel)
                            DrawerSection.BACKUP -> BackupScreen(viewModel)
                            DrawerSection.SETTINGS -> SettingsScreen(viewModel)
                        }
                    }
                }
            }

            if (showLogoutDialog) {
                AlertDialog(
                    onDismissRequest = { showLogoutDialog = false },
                    title = { Text("تأكيد تسجيل الخروج", fontWeight = FontWeight.Bold) },
                    text = { Text("هل أنت متأكد من رغبتك في تسجيل الخروج من حساب سارة الحاج؟") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showLogoutDialog = false
                                viewModel.logout()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("تسجيل الخروج", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLogoutDialog = false }) {
                            Text("إلغاء")
                        }
                    }
                )
            }
        }
    }
}

// --- LOGIN SCREEN ---
@Composable
fun LoginScreen(viewModel: AppViewModel) {
    var passcode by remember { mutableStateOf("") }
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_logo),
                    contentDescription = "شعار سارة الحاج",
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "سارة الحاج",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "نظام إدارة الأعمال والخدمات اللوجستية",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "الرجاء إدخال رمز الدخول الآمن للمتابعة",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = passcode,
                    onValueChange = { if (it.length <= 6) passcode = it },
                    label = { Text("رمز الدخول (Passcode)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passcode_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = Color.LightGray
                    )
                )

                if (loginError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = loginError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.verifyPasscode(passcode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("دخول الحساب", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSecondary)
                }
            }
        }
    }
}

// --- CURRENCY CONVERSION HELPERS ---
fun convertCurrency(amount: Long, from: String, to: String): Long {
    val f = from.uppercase().trim()
    val t = to.uppercase().trim()
    if (f == t) return amount
    
    // Convert from original currency to YER base
    val amountInYer = when (f) {
        "USD" -> amount * 1680.0
        "SAR" -> amount * 445.0
        else -> amount.toDouble() // YER
    }
    
    // Convert from YER base to target currency
    val converted = when (t) {
        "USD" -> amountInYer / 1680.0
        "SAR" -> amountInYer / 445.0
        else -> amountInYer // YER
    }
    
    return converted.toLong()
}

fun getCurrencySymbol(currency: String): String {
    return when (currency.uppercase().trim()) {
        "USD" -> "$"
        "SAR" -> "ر.س"
        else -> "ر.ي"
    }
}

// --- DASHBOARD SCREEN ---
@Composable
fun DashboardScreen(viewModel: AppViewModel, onNavigate: (DrawerSection) -> Unit) {
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    val rawAccounts by viewModel.accounts.collectAsStateWithLifecycle()
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()

    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }
    val accounts = remember(rawAccounts, selectedCurrency) {
        rawAccounts.filter { it.currency == selectedCurrency }
    }

    val totalOrdersCount = orders.size
    val activeOrdersCount = orders.count { it.status != "تم التسليم" && it.status != "ملغي" }
    val totalPartiesCount = parties.size

    val totalSpent = orders.sumOf { it.totalAmount }
    val totalPaid = orders.sumOf { it.paidAmount }
    val totalRemaining = orders.sumOf { it.remainingAmount }

    val totalAccountBalance = accounts.sumOf { it.currentBalance }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_brand_logo),
                        contentDescription = "سارة الحاج",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "أهلاً بكِ يا سارة الحاج 👋",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "إليكِ نظرة عامة شاملة حول أعمالكِ وطلبياتكِ اليوم.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Real-Time Currency Selector Row (Dynamic Control Panel)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "عملة العرض والتقارير الموحدة",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("YER", "USD", "SAR").forEach { currency ->
                            val isSelected = selectedCurrency == currency
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                    )
                                    .clickable { viewModel.selectCurrency(currency) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currency + " (" + getCurrencySymbol(currency) + ")",
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Stat Card (High-fidelity design matching Geometric Balance)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .drawBehind {
                        // Drawing glowing blur shapes like absolute -right-4 -top-4 w-32 h-32 bg-white/10 rounded-full blur-2xl
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = 200f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.1f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = 320f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.8f, size.height * 0.15f)
                        )
                    }
                    .padding(24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "الرصيد الإجمالي الموحد في الحسابات ($selectedCurrency)",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoney(totalAccountBalance) + " " + getCurrencySymbol(selectedCurrency),
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Grid (طلب جديد / دفع مالي)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: New Order
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(DrawerSection.ORDERS) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "طلب جديد",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "تسجيل طلبية جديدة للعميل",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }
                }

                // Card 2: Payment
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(DrawerSection.PAYMENTS) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "دفع مالي",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "تسجيل دفعة نقدية واصلة",
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Visual Custom Canvas Metric Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "مؤشر المدفوعات والديون الإجمالي",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val percentagePaid = if (totalSpent > 0) (totalPaid.toFloat() / totalSpent.toFloat()) else 0f
                    
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(150.dp)) {
                            // Background Circle
                            drawCircle(
                                color = Color.LightGray.copy(alpha = 0.3f),
                                style = Stroke(width = 24f)
                            )
                            // Progress Circle (Rose/Pink Brand Palette)
                            drawArc(
                                color = Color(0xFFE91E63),
                                startAngle = -90f,
                                sweepAngle = percentagePaid * 360f,
                                useCenter = false,
                                style = Stroke(width = 24f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(percentagePaid * 100).toInt()}%",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = "نسبة السداد", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }

        // Summary Statistics Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "الإحصائيات المالية الموحدة للطلبات ($selectedCurrency)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "إجمالي قيمة الطلبات",
                        value = formatMoney(totalSpent) + " " + getCurrencySymbol(selectedCurrency),
                        icon = Icons.Default.MonetizationOn,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "إجمالي المدفوعات",
                        value = formatMoney(totalPaid) + " " + getCurrencySymbol(selectedCurrency),
                        icon = Icons.Default.CheckCircle,
                        color = Color(0xFF4CAF50), // Healthy Emerald Green
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "الديون / المتبقي",
                        value = formatMoney(totalRemaining) + " " + getCurrencySymbol(selectedCurrency),
                        icon = Icons.Default.Warning,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "الطلبيات النشطة",
                        value = "$activeOrdersCount طلب",
                        icon = Icons.Default.ShoppingCart,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Account Balances
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "أرصدة الحسابات المالية الحالية ($selectedCurrency)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (accounts.isEmpty()) {
                        Text(
                            text = "لم يتم إضافة حسابات مالية بعد. يمكنك إضافتها من قسم المدفوعات.",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    } else {
                        accounts.forEach { account ->
                            val convertedBalance = account.currentBalance
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f))
                                            .padding(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = account.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = formatMoney(convertedBalance) + " " + getCurrencySymbol(selectedCurrency),
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 15.sp
                                )
                            }
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.12f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.1f))
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

fun formatMoney(amount: Long): String {
    return String.format(Locale.US, "%,d", amount)
}

// --- PARTIES SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreen(viewModel: AppViewModel) {
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedPartyForEdit by remember { mutableStateOf<Party?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedPartyForDelete by remember { mutableStateOf<Party?>(null) }

    var searchName by remember { mutableStateOf("") }

    val filteredParties = parties.filter {
        it.name.contains(searchName, ignoreCase = true) || it.phone.contains(searchName)
    }

    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة طرف", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchName,
                onValueChange = { searchName = it },
                placeholder = { Text("ابحث عن مندوبة أو زبون بالاسم أو الهاتف...") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            if (filteredParties.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.PeopleOutline, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "لا توجد أطراف مسجلة تطابق البحث", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredParties) { party ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = party.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text(
                                            text = if (party.type == "MANDOUB") "مندوبة أعمال" else "زبون مباشر",
                                            color = if (party.type == "MANDOUB") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            selectedPartyForEdit = party
                                            showEditDialog = true
                                        }) {
                                            Icon(imageVector = Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = {
                                            selectedPartyForDelete = party
                                            showDeleteDialog = true
                                        }) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "رقم الهاتف: ${party.phone}", fontSize = 14.sp)
                                if (!party.phone2.isNullOrBlank()) {
                                    Text(text = "هاتف إضافي: ${party.phone2}", fontSize = 14.sp)
                                }
                                Text(text = "المحافظة/المدينة: ${party.governorate}", fontSize = 14.sp)
                                Text(text = "العنوان بالتفصيل: ${party.address}", fontSize = 14.sp)
                                if (!party.notes.isNullOrBlank()) {
                                    Text(text = "ملاحظات: ${party.notes}", fontSize = 14.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Party Dialog
    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("MANDOUB") } // MANDOUB or CUSTOMER
        var phone by remember { mutableStateOf("") }
        var phone2 by remember { mutableStateOf("") }
        var gov by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة طرف جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, modifier = Modifier.fillMaxWidth())
                    
                    // Type selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "نوع الطرف:")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = type == "MANDOUB", onClick = { type = "MANDOUB" })
                            Text(text = "مندوبة")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = type == "CUSTOMER", onClick = { type = "CUSTOMER" })
                            Text(text = "زبون مباشر")
                        }
                    }

                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone2, onValueChange = { phone2 = it }, label = { Text("رقم إضافي (اختياري)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gov, onValueChange = { gov = it }, label = { Text("المحافظة / المدينة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان بالتفصيل") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank()) {
                            viewModel.addParty(name, type, phone, phone2.takeIf { it.isNotBlank() }, gov, address, notes.takeIf { it.isNotBlank() })
                            showAddDialog = false
                        } else {
                            Toast.makeText(context, "الرجاء كتابة الاسم ورقم الهاتف على الأقل", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("حفظ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Edit Party Dialog
    if (showEditDialog && selectedPartyForEdit != null) {
        val party = selectedPartyForEdit!!
        var name by remember { mutableStateOf(party.name) }
        var type by remember { mutableStateOf(party.type) }
        var phone by remember { mutableStateOf(party.phone) }
        var phone2 by remember { mutableStateOf(party.phone2 ?: "") }
        var gov by remember { mutableStateOf(party.governorate) }
        var address by remember { mutableStateOf(party.address) }
        var notes by remember { mutableStateOf(party.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل بيانات الطرف", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, modifier = Modifier.fillMaxWidth())
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "نوع الطرف:")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = type == "MANDOUB", onClick = { type = "MANDOUB" })
                            Text(text = "مندوبة")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = type == "CUSTOMER", onClick = { type = "CUSTOMER" })
                            Text(text = "زبون مباشر")
                        }
                    }

                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone2, onValueChange = { phone2 = it }, label = { Text("رقم إضافي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gov, onValueChange = { gov = it }, label = { Text("المحافظة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateParty(
                            party.copy(
                                name = name,
                                type = type,
                                phone = phone,
                                phone2 = phone2,
                                governorate = gov,
                                address = address,
                                notes = notes,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("حفظ التعديلات", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Delete/Archive Confirmation Dialog
    if (showDeleteDialog && selectedPartyForDelete != null) {
        val party = selectedPartyForDelete!!
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("تأكيد أرشفة الطرف", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنتِ متأكدة من أرشفة الطرف ( ${party.name} )؟ لا يمكن أرشفة الطرف إذا كان لديه طلبيات نشطة حرصاً على سلامة السجلات المالية التاريخية.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.archiveParty(party.id) { success ->
                            if (success) {
                                Toast.makeText(context, "تمت الأرشفة بنجاح", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "لا يمكن أرشفة هذا الطرف لوجود طلبيات نشطة مرتبطة به!", Toast.LENGTH_LONG).show()
                            }
                        }
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("أرشفة", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

// --- ORDERS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(viewModel: AppViewModel) {
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }
    val parties by viewModel.parties.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedOrderForDetail by remember { mutableStateOf<Order?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var orderToDelete by remember { mutableStateOf<Order?>(null) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var orderToArchive by remember { mutableStateOf<Order?>(null) }

    var showEditProductDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<OrderProduct?>(null) }
    var showDeleteProductDialog by remember { mutableStateOf(false) }
    var productToDelete by remember { mutableStateOf<OrderProduct?>(null) }

    BackHandler(enabled = selectedOrderForDetail != null) {
        selectedOrderForDetail = null
    }

    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            if (parties.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondary
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة طلبية", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (parties.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "الرجاء إضافة أطراف أو مندوبات أولاً قبل البدء بإنشاء الطلبات.", textAlign = TextAlign.Center, color = Color.Gray)
                }
            } else {
                if (orders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "لا توجد طلبيات مسجلة بعد. اضغط على الزر لإضافة أول طلبية.", textAlign = TextAlign.Center, color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(orders) { order ->
                            val party = parties.find { it.id == order.partyId }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOrderForDetail = order },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(text = "طلب رقم #${order.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            val partyTypeSuffix = when (party?.type) {
                                                "CUSTOMER" -> " (زبون)"
                                                "MANDOUB" -> " (مندوبة)"
                                                else -> ""
                                            }
                                            Text(text = "العميل: ${party?.name ?: "غير معروف"}$partyTypeSuffix", color = Color.Gray, fontSize = 14.sp)
                                        }
                                        Badge(
                                            containerColor = getStatusColor(order.status),
                                            contentColor = Color.White,
                                            modifier = Modifier.padding(4.dp)
                                        ) {
                                            Text(text = order.status, modifier = Modifier.padding(4.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "التاريخ: " + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(order.orderDate)))
                                        Text(text = "الإجمالي: ${formatMoney(order.totalAmount)} ${order.baseCurrency}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                orderToArchive = order
                                                showArchiveDialog = true
                                            },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                                        ) {
                                            Text("أرشفة الطلب")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextButton(
                                            onClick = {
                                                orderToDelete = order
                                                showDeleteDialog = true
                                            },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text("حذف نهائي")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Order Dialog
    if (showAddDialog) {
        var selectedPartyId by remember { mutableStateOf(parties.first().id) }
        val currency = selectedCurrency
        var notes by remember { mutableStateOf("") }
        
        // Products to Add
        val productsList = remember { mutableStateListOf<OrderProduct>() }
        
        var showAddProductSubDialog by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إنشاء طلبية جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Party Selector
                    Text(text = "صاحب الطلبية (الطرف):", fontWeight = FontWeight.Bold)
                    ScrollableTabRow(selectedTabIndex = parties.indexOfFirst { it.id == selectedPartyId }.coerceAtLeast(0)) {
                        parties.forEach { party ->
                            Tab(
                                selected = selectedPartyId == party.id,
                                onClick = { selectedPartyId = party.id },
                                text = { Text(party.name) }
                            )
                        }
                    }

                    // Currency (Read-only since it's unified to the control panel)
                    Text(text = "العملة الأساسية للطلب: $selectedCurrency (تلقائية وموحدة)", fontWeight = FontWeight.Bold)

                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات عامة") }, modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "منتجات الطلبية:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Button(onClick = { showAddProductSubDialog = true }) {
                            Text("إضافة منتج")
                        }
                    }

                    if (productsList.isEmpty()) {
                        Text(text = "الرجاء إضافة منتج واحد على الأقل للمتابعة.", color = MaterialTheme.colorScheme.error)
                    } else {
                        productsList.forEachIndexed { index, prod ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = prod.name, fontWeight = FontWeight.Bold)
                                        Text(text = "الفئة: ${prod.category ?: "غير مصنفة"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                        Text(text = "الكمية: ${prod.quantity} | السعر: ${prod.unitPrice} | الإجمالي: ${prod.totalPrice}")
                                        val fields = prod.categoryFields?.deserializeAttributes() ?: emptyMap()
                                        if (fields.isNotEmpty()) {
                                            Text(
                                                text = fields.entries.joinToString(" | ") { "${it.key}: ${it.value}" },
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                    IconButton(onClick = { productsList.removeAt(index) }) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (productsList.isNotEmpty()) {
                            viewModel.createOrder(selectedPartyId, currency, notes.takeIf { it.isNotBlank() }, productsList.toList())
                            showAddDialog = false
                        } else {
                            Toast.makeText(context, "الرجاء إضافة منتج واحد على الأقل للطلبية!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("حفظ الطلبية بالكامل", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء")
                }
            }
        )

        // Add Product Dialog Helper
        if (showAddProductSubDialog) {
            ProductEditorDialog(
                onDismiss = { showAddProductSubDialog = false },
                onSave = { newProduct ->
                    productsList.add(newProduct)
                    showAddProductSubDialog = false
                }
            )
        }
    }

    // Order Detail Screen (Dialog)
    if (selectedOrderForDetail != null) {
        val order = selectedOrderForDetail!!
        val party = parties.find { it.id == order.partyId }
        val products by viewModel.getProductsByOrder(order.id).collectAsStateWithLifecycle(emptyList())

        AlertDialog(
            onDismissRequest = { selectedOrderForDetail = null },
            title = { Text(text = "تفاصيل الطلبية #${order.id}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val partyTypeSuffix = when (party?.type) {
                        "CUSTOMER" -> " (زبون)"
                        "MANDOUB" -> " (مندوبة)"
                        else -> ""
                    }
                    Text(text = "صاحب الطلبية: ${party?.name ?: "غير معروف"}$partyTypeSuffix", fontWeight = FontWeight.Bold)
                    Text(text = "تاريخ الطلب: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(order.orderDate)))
                    Text(text = "الحالة الحالية: ${order.status}", fontWeight = FontWeight.SemiBold, color = getStatusColor(order.status))
                    Text(text = "العملة: ${order.baseCurrency}")
                    if (!order.notes.isNullOrBlank()) {
                        Text(text = "ملاحظات: ${order.notes}", color = Color.Gray)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "المنتجات المشمولة:", fontWeight = FontWeight.Bold)
                    products.forEach { prod ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = prod.name, fontWeight = FontWeight.Bold)
                                if (!prod.category.isNullOrBlank()) {
                                    Text(
                                        text = "الفئة: ${prod.category}",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontSize = 13.sp
                                    )
                                    val fields = prod.categoryFields?.deserializeAttributes() ?: emptyMap()
                                    if (fields.isNotEmpty()) {
                                        val fieldsText = fields.entries.joinToString(" | ") { "${it.key}: ${it.value}" }
                                        Text(text = fieldsText, fontSize = 12.sp, color = Color.Gray)
                                    }
                                }
                                Text(text = "الكمية: ${prod.quantity} | السعر: ${prod.unitPrice} | الإجمالي: ${prod.totalPrice} ${order.baseCurrency}")
                                if (!prod.color.isNullOrBlank()) Text(text = "اللون: ${prod.color}")
                                if (!prod.size.isNullOrBlank()) Text(text = "المقاس: ${prod.size}")
                                if (!prod.sku.isNullOrBlank()) Text(text = "SKU: ${prod.sku}")
                                if (!prod.url.isNullOrBlank()) Text(text = "الرابط: ${prod.url}", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(prod.url))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "الرابط غير صالح", Toast.LENGTH_SHORT).show()
                                    }
                                })
                                Spacer(modifier = Modifier.height(8.dp))
                                // Local Image Selector helper inside product card
                                ProductImageSection(viewModel, prod)

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = {
                                        productToEdit = prod
                                        showEditProductDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "تعديل المنتج",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = {
                                        productToDelete = prod
                                        showDeleteProductDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "حذف المنتج",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Edit Product Dialog inside Details Context
                    if (showEditProductDialog && productToEdit != null) {
                        ProductEditorDialog(
                            initialProduct = productToEdit,
                            onDismiss = { showEditProductDialog = false },
                            onSave = { updatedProduct ->
                                val updatedList = products.map { 
                                    if (it.id == updatedProduct.id) updatedProduct else it 
                                }
                                viewModel.updateOrder(order, updatedList)
                                showEditProductDialog = false
                            }
                        )
                    }

                    // Delete Product Confirmation Dialog inside Details Context
                    if (showDeleteProductDialog && productToDelete != null) {
                        AlertDialog(
                            onDismissRequest = { showDeleteProductDialog = false },
                            title = { Text("حذف المنتج", fontWeight = FontWeight.Bold) },
                            text = { Text("هل أنتِ متأكدة من رغبتكِ في حذف المنتج (${productToDelete!!.name}) من هذه الطلبية؟ سيتم تحديث إجماليات الطلب تلقائياً.") },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val updatedList = products.filter { it.id != productToDelete!!.id }
                                        viewModel.updateOrder(order, updatedList)
                                        showDeleteProductDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("حذف")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteProductDialog = false }) {
                                    Text("إلغاء")
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "إجمالي الطلب: ${formatMoney(order.totalAmount)} ${order.baseCurrency}", fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text(text = "المبلغ المدفوع: ${formatMoney(order.paidAmount)} ${order.baseCurrency}", fontWeight = FontWeight.Black, color = Color(0xFF2DD4BF))
                    Text(text = "المتبقي: ${formatMoney(order.remainingAmount)} ${order.baseCurrency}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "تحديث حالة الطلبية:", fontWeight = FontWeight.Bold)
                    val states = listOf("جديد", "قيد التجهيز", "تم الشراء", "وصل السعودية", "جاهز للشحن", "شحن إلى اليمن", "وصل اليمن", "تم التسليم")
                    ScrollableTabRow(selectedTabIndex = states.indexOf(order.status).coerceAtLeast(0)) {
                        states.forEach { status ->
                            Tab(selected = order.status == status, onClick = {
                                viewModel.updateOrderStatus(order.id, status)
                                selectedOrderForDetail = order.copy(status = status)
                            }) {
                                Text(text = status, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedOrderForDetail = null }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // Confirm Archive Dialog
    if (showArchiveDialog && orderToArchive != null) {
        val order = orderToArchive!!
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("أرشفة الطلبية", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنتِ متأكدة من أرشفة الطلبية رقم #${order.id}؟ لن تتمكن من الأرشفة في حال وجود دفعات مالية مسجلة للطلب حفاظاً على سلامة الدفاتر المالية.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.archiveOrder(order.id) { success ->
                            if (success) {
                                Toast.makeText(context, "تمت الأرشفة بنجاح", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "لا يمكن أرشفة طلبية لديها دفعات مسجلة! يرجى إلغاء الدفعات أولاً.", Toast.LENGTH_LONG).show()
                            }
                        }
                        showArchiveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("تأكيد الأرشفة", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Confirm Delete Dialog (Permanent)
    if (showDeleteDialog && orderToDelete != null) {
        val order = orderToDelete!!
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف الطلبية نهائياً", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنتِ متأكدة من حذف هذه الطلبية بالكامل رقم #${order.id}؟ هذا الإجراء نهائي ولا يمكن التراجع عنه. لن تتمكن من الحذف في حال وجود دفعات مالية مسجلة للطلب حفاظاً على سلامة الدفاتر المالية.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteOrder(order.id) { success ->
                            if (success) {
                                Toast.makeText(context, "تم حذف الطلبية نهائياً بنجاح", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "لا يمكن حذف طلبية لديها دفعات مسجلة! يرجى إلغاء أو حذف الدفعات أولاً.", Toast.LENGTH_LONG).show()
                            }
                        }
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد الحذف النهائي", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ProductImageSection(viewModel: AppViewModel, product: OrderProduct) {
    val context = LocalContext.current
    val images by viewModel.getImagesForProduct(product.id).collectAsStateWithLifecycle(emptyList())

    // File Provider Setup for Camera Photo Capture - stabilized using rememberSaveable
    var cameraPhotoUriStr by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveProductImage(uri, product.id)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val savedUriStr = cameraPhotoUriStr
        if (success && savedUriStr != null) {
            viewModel.saveProductImage(Uri.parse(savedUriStr), product.id)
        }
    }

    fun launchCamera() {
        try {
            val imagesDir = File(context.filesDir, "product_images")
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val file = File(imagesDir, "temp_cam_${UUID.randomUUID()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "com.aistudio.sarahalhaj.app.fileprovider",
                file
            )
            cameraPhotoUriStr = uri.toString()
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "خطأ في تشغيل الكاميرا", Toast.LENGTH_SHORT).show()
        }
    }

    Column {
        Text(text = "الصور المرفقة للمنتج:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { 
                photoPickerLauncher.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                Text("من المعرض")
            }
            Button(onClick = { launchCamera() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                Text("التقاط صورة")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (images.isEmpty()) {
            Text(text = "لا توجد صور للمنتج", color = Color.Gray, fontSize = 12.sp)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                images.forEach { img ->
                    Box(modifier = Modifier.size(80.dp)) {
                        AsyncImage(
                            model = File(img.imagePath),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { viewModel.deleteProductImage(img.id) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.Red, modifier = Modifier.background(Color.White, RoundedCornerShape(12.dp)))
                        }
                    }
                }
            }
        }
    }
}

fun getStatusColor(status: String): Color {
    return when (status) {
        "جديد" -> Color(0xFF38BDF8)
        "قيد التجهيز" -> Color(0xFFF59E0B)
        "تم الشراء" -> Color(0xFF10B981)
        "وصل السعودية" -> Color(0xFF8B5CF6)
        "جاهز للشحن" -> Color(0xFFEC4899)
        "تم الشحن إلى اليمن" -> Color(0xFF6366F1)
        "وصل اليمن" -> Color(0xFF14B8A6)
        "تم التسليم" -> Color(0xFF10B981)
        else -> Color.Gray
    }
}

// --- PAYMENTS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(viewModel: AppViewModel) {
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rawPayments by viewModel.payments.collectAsStateWithLifecycle()
    val rawAccounts by viewModel.accounts.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()

    val accounts = remember(rawAccounts, selectedCurrency) {
        rawAccounts.filter { it.currency == selectedCurrency }
    }
    val payments = remember(rawPayments, selectedCurrency) {
        rawPayments.filter { it.currency == selectedCurrency }
    }
    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddPaymentDialog by remember { mutableStateOf(false) }

    // Account Edit / Delete Dialog States
    var showEditAccountDialog by remember { mutableStateOf(false) }
    var accountToEdit by remember { mutableStateOf<Account?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var accountToDelete by remember { mutableStateOf<Account?>(null) }

    // Payment Deletion Confirmation
    var showCancelPaymentDialog by remember { mutableStateOf(false) }
    var paymentToCancel by remember { mutableStateOf<Payment?>(null) }

    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingActionButton(onClick = { showAddAccountDialog = true }, containerColor = MaterialTheme.colorScheme.tertiary) {
                    Text("إضافة حساب", modifier = Modifier.padding(12.dp), color = Color.White)
                }
                FloatingActionButton(onClick = { showAddPaymentDialog = true }, containerColor = MaterialTheme.colorScheme.secondary) {
                    Text("دفعة مالية", modifier = Modifier.padding(12.dp), color = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "الحسابات النشطة الحالية", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
            
            // Accounts Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                accounts.forEach { acc ->
                    Card(
                        modifier = Modifier.width(200.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = acc.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            accountToEdit = acc
                                            showEditAccountDialog = true
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "تعديل الحساب",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            accountToDelete = acc
                                            showDeleteAccountDialog = true
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "حذف الحساب",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${formatMoney(acc.currentBalance)} ${acc.currency}",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "سجل المدفوعات التاريخي", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

            if (payments.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(text = "لا توجد دفعات مسجلة بعد", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(payments) { payment ->
                        val party = parties.find { it.id == payment.partyId }
                        val account = accounts.find { it.id == payment.accountId }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        val partyTypeSuffix = when (party?.type) {
                                            "CUSTOMER" -> " (زبون)"
                                            "MANDOUB" -> " (مندوبة)"
                                            else -> ""
                                        }
                                        Text(text = "دفعة مالية من: ${party?.name ?: "غير معروف"}$partyTypeSuffix", fontWeight = FontWeight.Bold)
                                        Text(text = "المستلم: ${account?.name ?: "غير معروف"}", color = Color.Gray, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = {
                                        paymentToCancel = payment
                                        showCancelPaymentDialog = true
                                    }) {
                                        Icon(imageVector = Icons.Default.Cancel, contentDescription = "إلغاء العملية", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "المبلغ: ${payment.amount} ${payment.currency}")
                                    Text(text = "التاريخ: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(payment.date)))
                                }
                                if (!payment.reference.isNullOrBlank()) {
                                    Text(text = "رقم المرجع/العملية: ${payment.reference}", fontSize = 13.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Account Dialog
    if (showAddAccountDialog) {
        var accName by remember { mutableStateOf("") }
        val currency = selectedCurrency
        var initialBal by remember { mutableStateOf("0") }

        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            title = { Text("إضافة حساب مالي جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = accName, onValueChange = { accName = it }, label = { Text("اسم الحساب (مثال: كريمي يمني)") }, modifier = Modifier.fillMaxWidth())
                    
                    Text(text = "عملة الحساب: $selectedCurrency (تلقائية وموحدة)", fontWeight = FontWeight.Bold)

                    OutlinedTextField(value = initialBal, onValueChange = { initialBal = it }, label = { Text("الرصيد الافتتاحي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bal = initialBal.toLongOrNull() ?: 0L
                        if (accName.isNotBlank()) {
                            viewModel.addAccount(accName, currency, bal)
                            showAddAccountDialog = false
                        }
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccountDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Edit Account Dialog
    if (showEditAccountDialog && accountToEdit != null) {
        var editName by remember { mutableStateOf(accountToEdit!!.name) }
        var editInitialBal by remember { mutableStateOf(accountToEdit!!.initialBalance.toString()) }

        AlertDialog(
            onDismissRequest = { showEditAccountDialog = false; accountToEdit = null },
            title = { Text("تعديل بيانات الحساب المالي", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("اسم الحساب") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editInitialBal,
                        onValueChange = { editInitialBal = it },
                        label = { Text("الرصيد الافتتاحي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bal = editInitialBal.toLongOrNull() ?: 0L
                        if (editName.isNotBlank()) {
                            val updated = accountToEdit!!.copy(
                                name = editName,
                                initialBalance = bal
                            )
                            viewModel.updateAccount(updated)
                            showEditAccountDialog = false
                            accountToEdit = null
                        }
                    }
                ) {
                    Text("حفظ التغييرات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditAccountDialog = false; accountToEdit = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Delete Account Confirmation Dialog
    if (showDeleteAccountDialog && accountToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false; accountToDelete = null },
            title = { Text("تأكيد حذف الحساب المالي", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من رغبتك في حذف الحساب المالي \"${accountToDelete!!.name}\"؟ لن يتم حذف الحساب إذا كان مرتبطاً بعمليات دفع مسجلة لتجنب حدوث خلل في البيانات.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAccount(accountToDelete!!)
                        showDeleteAccountDialog = false
                        accountToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف الحساب", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false; accountToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Payment Deletion Confirmation Dialog
    if (showCancelPaymentDialog && paymentToCancel != null) {
        AlertDialog(
            onDismissRequest = { showCancelPaymentDialog = false; paymentToCancel = null },
            title = { Text("تأكيد إلغاء العملية المالية", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من رغبتك في إلغاء/حذف هذه الدفعة المالية بقيمة ${paymentToCancel!!.amount} ${paymentToCancel!!.currency}؟ لا يمكن التراجع عن هذه العملية وسيتم إعادة احتساب الأرصدة تلقائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelPayment(paymentToCancel!!.id)
                        showCancelPaymentDialog = false
                        paymentToCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("نعم، إلغاء الدفعة", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelPaymentDialog = false; paymentToCancel = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Add Payment Dialog
    if (showAddPaymentDialog) {
        if (parties.isEmpty() || accounts.isEmpty()) {
            Toast.makeText(context, "الرجاء تسجيل أطراف وحسابات مالية أولاً للمتابعة", Toast.LENGTH_LONG).show()
            showAddPaymentDialog = false
        } else {
            var selectedPartyId by remember { mutableStateOf(parties.first().id) }
            var selectedAccountId by remember { mutableStateOf(accounts.first().id) }
            var orderIdStr by remember { mutableStateOf("") }
            var amountStr by remember { mutableStateOf("") }
            var method by remember { mutableStateOf("كاش") }
            var ref by remember { mutableStateOf("") }
            var notes by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showAddPaymentDialog = false },
                title = { Text("تسجيل دفعة مالية جديدة", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Party Selector
                        Text(text = "الطرف الدافع:", fontWeight = FontWeight.Bold)
                        ScrollableTabRow(selectedTabIndex = parties.indexOfFirst { it.id == selectedPartyId }.coerceAtLeast(0)) {
                            parties.forEach { party ->
                                Tab(selected = selectedPartyId == party.id, onClick = { selectedPartyId = party.id }, text = { Text(party.name) })
                            }
                        }

                        // Account Selector
                        Text(text = "الحساب المستلم المالي:", fontWeight = FontWeight.Bold)
                        ScrollableTabRow(selectedTabIndex = accounts.indexOfFirst { it.id == selectedAccountId }.coerceAtLeast(0)) {
                            accounts.forEach { acc ->
                                Tab(selected = selectedAccountId == acc.id, onClick = { selectedAccountId = acc.id }, text = { Text("${acc.name} (${acc.currency})") })
                            }
                        }

                        OutlinedTextField(value = orderIdStr, onValueChange = { orderIdStr = it }, label = { Text("رقم الطلب المرتبط (اختياري)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        
                        // Active Orders for Selected Party
                        val clientOrders = orders.filter { it.partyId == selectedPartyId && !it.isArchived }
                        if (clientOrders.isNotEmpty()) {
                            Text(text = "طلبات هذا العميل:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                clientOrders.forEach { ord ->
                                    val isSelected = orderIdStr == ord.id.toString()
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            orderIdStr = ord.id.toString()
                                        },
                                        label = {
                                            Text("طلب #${ord.id} (${formatMoney(ord.totalAmount)} ${ord.baseCurrency})")
                                        }
                                    )
                                }
                            }
                        }

                        // Selected Order Preview
                        val associatedOrder = orders.find { it.id == orderIdStr.toLongOrNull() }
                        if (associatedOrder != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(text = "تفاصيل الطلب المرتبط:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "إجمالي مبلغ الطلب: ${formatMoney(associatedOrder.totalAmount)} ${associatedOrder.baseCurrency}", fontSize = 12.sp)
                                    Text(text = "المدفوع حالياً: ${formatMoney(associatedOrder.paidAmount)} ${associatedOrder.baseCurrency}", fontSize = 12.sp)
                                    Text(text = "المتبقي حالياً: ${formatMoney(associatedOrder.remainingAmount)} ${associatedOrder.baseCurrency}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("المبلغ المدفوع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        
                        Text(text = "عملة الدفع: $selectedCurrency (تلقائية وموحدة)", fontWeight = FontWeight.Bold)

                        OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("طريقة الدفع (مثال: كريمي، كاش)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("رقم العملية / المرجع") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amount = amountStr.toLongOrNull() ?: 0L
                            val ordId = orderIdStr.toLongOrNull()
                            if (amount > 0) {
                                viewModel.addPayment(ordId, selectedPartyId, selectedAccountId, amount, selectedCurrency, 1.0, amount, method, ref.takeIf { it.isNotBlank() }, notes.takeIf { it.isNotBlank() })
                                showAddPaymentDialog = false
                            } else {
                                Toast.makeText(context, "الرجاء إدخال مبلغ صحيح", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("حفظ الدفعة", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPaymentDialog = false }) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }
}

// --- SHIPMENTS & MATCHING SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShipmentsScreen(viewModel: AppViewModel) {
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val shipments by viewModel.shipments.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedShipmentForDetail by remember { mutableStateOf<Shipment?>(null) }

    BackHandler(enabled = selectedShipmentForDetail != null) {
        selectedShipmentForDetail = null
    }

    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }, containerColor = MaterialTheme.colorScheme.secondary) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "إنشاء شحنة", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "إدارة الشحنات الواردة إلى السعودية والمطابقة", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

            if (shipments.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "لا توجد شحنات مسجلة بعد", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shipments) { shipment ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedShipmentForDetail = shipment },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "شحنة: ${shipment.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text(text = "رقم الشحنة: ${shipment.shipmentNumber}", color = Color.Gray, fontSize = 12.sp)
                                    }
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(text = shipment.status, modifier = Modifier.padding(4.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "شركة الشحن: ${shipment.shippingCompany}")
                                if (!shipment.trackingNumber.isNullOrBlank()) {
                                    Text(text = "رقم التتبع: ${shipment.trackingNumber}", color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Shipment Dialog
    if (showAddDialog) {
        var sNum by remember { mutableStateOf("") }
        var sName by remember { mutableStateOf("") }
        var sCompany by remember { mutableStateOf("") }
        var sTracking by remember { mutableStateOf("") }
        var sCost by remember { mutableStateOf("0") }
        var sNotes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("تسجيل شحنة واردة جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = sNum, onValueChange = { sNum = it }, label = { Text("رمز أو رقم الشحنة الداخلي الفريد") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("اسم الشحنة التوضيحي") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sCompany, onValueChange = { sCompany = it }, label = { Text("شركة الشحن اللوجيستية") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sTracking, onValueChange = { sTracking = it }, label = { Text("رقم التتبع (Tracking Number)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sCost, onValueChange = { sCost = it }, label = { Text("تكلفة الشحن") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sNotes, onValueChange = { sNotes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cost = sCost.toLongOrNull() ?: 0L
                        if (sNum.isNotBlank() && sName.isNotBlank()) {
                            viewModel.createShipment(sNum, sName, "INBOUND_SA", sCompany, sTracking.takeIf { it.isNotBlank() }, cost, sNotes.takeIf { it.isNotBlank() })
                            showAddDialog = false
                        } else {
                            Toast.makeText(context, "الرجاء تعبئة رمز واسم الشحنة", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("حفظ الشحنة", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Shipment Detail & Matching Interface
    if (selectedShipmentForDetail != null) {
        val shipment = selectedShipmentForDetail!!
        val linkedOrders by viewModel.getOrdersForShipment(shipment.id).collectAsStateWithLifecycle(emptyList())

        var showLinkOrderDialog by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { selectedShipmentForDetail = null },
            title = { Text(text = "تفاصيل شحنة السعودية: ${shipment.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "رقم الشحنة: ${shipment.shipmentNumber}")
                    Text(text = "الحالة: ${shipment.status}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(text = "شركة الشحن: ${shipment.shippingCompany}")
                    if (!shipment.notes.isNullOrBlank()) {
                        Text(text = "ملاحظات: ${shipment.notes}", color = Color.Gray)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "الطلبيات المرتبطة بهذه الشحنة:", fontWeight = FontWeight.Bold)
                        Button(onClick = { showLinkOrderDialog = true }) {
                            Text("ربط طلبية")
                        }
                    }

                    if (linkedOrders.isEmpty()) {
                        Text(text = "لا توجد طلبيات مربوطة بالشحنة حتى الآن.", color = Color.Gray, fontSize = 13.sp)
                    } else {
                        linkedOrders.forEach { link ->
                            val ord = orders.find { it.id == link.orderId }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "طلب رقم #${link.orderId}", fontWeight = FontWeight.Bold)
                                        Text(text = "قيمة الطلب: ${ord?.totalAmount} YER", fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { viewModel.unlinkOrderFromShipment(shipment.id, link.orderId) }) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "إلغاء الربط", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "واجهة مطابقة منتجات الطلبيات للشحنة:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    
                    if (linkedOrders.isEmpty()) {
                        Text(text = "يرجى ربط طلبية واحدة على الأقل لمطابقة المنتجات والمحتويات.", color = Color.Gray, fontSize = 13.sp)
                    } else {
                        // Gather products from all linked orders
                        linkedOrders.forEach { link ->
                            val linkedOrderProducts by viewModel.getProductsByOrder(link.orderId).collectAsStateWithLifecycle(emptyList())
                            Text(text = "طلب رقم #${link.orderId}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            linkedOrderProducts.forEach { prod ->
                                var selectedMatchStatus by remember { mutableStateOf(prod.matchingStatus) }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(text = prod.name, fontWeight = FontWeight.Bold)
                                        Text(text = "الكمية المطلوبة: ${prod.quantity} | لون: ${prod.color ?: "-"} | مقاس: ${prod.size ?: "-"}")
                                        
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = "حالة المطابقة الحالية: $selectedMatchStatus", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        
                                        // Quick match buttons
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf("وصل مطابقاً", "ناقص", "تالف", "لون مختلف", "مقاس مختلف").forEach { status ->
                                                FilterChip(
                                                    selected = selectedMatchStatus == status,
                                                    onClick = {
                                                        selectedMatchStatus = status
                                                        viewModel.saveMatchingResult(prod.id, shipment.id, status, prod.quantity, prod.quantity, "تمت المطابقة تلقائياً", emptyList())
                                                    },
                                                    label = { Text(status) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedShipmentForDetail = null }) {
                    Text("إغلاق")
                }
            }
        )

        // Link Order Dialog Helper
        if (showLinkOrderDialog) {
            val unlinkedOrders = orders.filter { ord ->
                ord.status == "جديد" || ord.status == "قيد التجهيز"
            }

            AlertDialog(
                onDismissRequest = { showLinkOrderDialog = false },
                title = { Text("ربط طلبية بالشحنة", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (unlinkedOrders.isEmpty()) {
                            Text(text = "لا توجد طلبيات نشطة (جديدة أو قيد التجهيز) غير مرتبطة حالياً.", color = Color.Gray)
                        } else {
                            LazyColumn(modifier = Modifier.height(200.dp)) {
                                items(unlinkedOrders) { ord ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.linkOrderToShipment(shipment.id, ord.id) { ok ->
                                                    if (ok) {
                                                        Toast
                                                            .makeText(context, "تم ربط الطلب بنجاح", Toast.LENGTH_SHORT)
                                                            .show()
                                                    } else {
                                                        Toast
                                                            .makeText(context, "الطلب مرتبط بالفعل!", Toast.LENGTH_SHORT)
                                                            .show()
                                                    }
                                                }
                                                showLinkOrderDialog = false
                                            }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "طلب رقم #${ord.id}", fontWeight = FontWeight.Bold)
                                        Text(text = "إجمالي: ${ord.totalAmount} YER")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLinkOrderDialog = false }) {
                        Text("إغلاق")
                    }
                }
            )
        }
    }
}

// --- SORTING SCREEN ---
@Composable
fun SortingScreen(viewModel: AppViewModel) {
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }
    val parties by viewModel.parties.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "فرز وتجهيز الطلبيات حسب الأطراف والمندوبات", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

        if (parties.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "لا توجد أطراف مسجلة", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(parties) { party ->
                    // Find all products of this party's orders
                    val partyOrders = orders.filter { it.partyId == party.id && !it.isArchived }
                    
                    if (partyOrders.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(text = "الجهة المستلمة: ${party.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = "عدد الطلبيات الإجمالي: ${partyOrders.size} طلبيات", color = Color.Gray, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                // List products for sorting
                                partyOrders.forEach { ord ->
                                    val products by viewModel.getProductsByOrder(ord.id).collectAsStateWithLifecycle(emptyList())
                                    Text(text = "طلب رقم #${ord.id}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    products.forEach { prod ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = prod.name, fontWeight = FontWeight.SemiBold)
                                                Text(text = "كمية: ${prod.quantity} | حالة المطابقة: ${prod.matchingStatus}", fontSize = 12.sp, color = Color.Gray)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = if (prod.isSorted) "تم فرزه" else "انتظار الفرز", fontSize = 12.sp, color = if (prod.isSorted) Color(0xFF10B981) else Color.Red)
                                                Checkbox(
                                                    checked = prod.isSorted,
                                                    onCheckedChange = { isChecked ->
                                                        viewModel.markProductAsSorted(prod, isChecked)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- DELIVERY SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryScreen(viewModel: AppViewModel) {
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val orders = remember(rawOrders, selectedCurrency) {
        rawOrders.filter { it.baseCurrency == selectedCurrency }
    }
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    val deliveries by viewModel.deliveries.collectAsStateWithLifecycle()

    var selectedOrderForDelivery by remember { mutableStateOf<Order?>(null) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "تسجيل تسليم طلبيات اليمن وإثبات الاستلام", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

        val readyToDeliverOrders = orders.filter {
            it.status == "تم الشحن إلى اليمن" || it.status == "وصل اليمن" || it.status == "تم التسليم"
        }

        if (readyToDeliverOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "لا توجد طلبيات في مرحلة الشحن أو الوصول لليمن حالياً.", color = Color.Gray, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(readyToDeliverOrders) { order ->
                    val party = parties.find { it.id == order.partyId }
                    val delivery = deliveries.find { it.orderId == order.id }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOrderForDelivery = order },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "طلب رقم #${order.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Badge(containerColor = if (order.status == "تم التسليم") Color(0xFF10B981) else MaterialTheme.colorScheme.primary) {
                                    Text(text = order.status, modifier = Modifier.padding(4.dp), fontWeight = FontWeight.Bold)
                                }
                            }
                            val partyTypeSuffix = when (party?.type) {
                                "CUSTOMER" -> " (زبون)"
                                "MANDOUB" -> " (مندوبة)"
                                else -> ""
                            }
                            Text(text = "العميل: ${party?.name ?: "غير معروف"}$partyTypeSuffix")
                            if (delivery != null) {
                                Text(text = "المستلم الفعلي باليمن: ${delivery.recipientName}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                                Text(text = "رقم هاتف المستلم: ${delivery.recipientPhone}", fontSize = 13.sp, color = Color.Gray)
                                Text(text = "حالة التسليم باليمن: ${delivery.status}", fontWeight = FontWeight.Bold, color = if (delivery.status == "تم التسليم") Color(0xFF10B981) else Color(0xFFEF4444))
                                if (!delivery.notes.isNullOrBlank()) {
                                    Text(text = "ملاحظات التسليم: ${delivery.notes}", fontSize = 13.sp, color = Color.Gray)
                                }
                            } else {
                                Text(text = "لم يتم تسجيل إثبات تسليم في اليمن بعد", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Record Delivery Dialog
    if (selectedOrderForDelivery != null) {
        val order = selectedOrderForDelivery!!
        val existingDelivery = deliveries.find { it.orderId == order.id }
        var recipientName by remember(order.id) { mutableStateOf(existingDelivery?.recipientName ?: "") }
        var recipientPhone by remember(order.id) { mutableStateOf(existingDelivery?.recipientPhone ?: "") }
        var status by remember(order.id) { mutableStateOf(existingDelivery?.status ?: "تم التسليم") } // تم التسليم, تسليم جزئي, تعذر التسليم
        var notes by remember(order.id) { mutableStateOf(existingDelivery?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { selectedOrderForDelivery = null },
            title = { Text("تسجيل تسليم وإثبات استلام باليمن", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = recipientName, onValueChange = { recipientName = it }, label = { Text("اسم المستلم الفعلي باليمن") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recipientPhone, onValueChange = { recipientPhone = it }, label = { Text("رقم هاتف المستلم باليمن") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    
                    Text(text = "حالة التسليم:")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("تم التسليم", "تسليم جزئي", "تعذر التسليم").forEach { st ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = status == st, onClick = { status = st })
                                Text(text = st)
                            }
                        }
                    }

                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات التسليم") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (recipientName.isNotBlank() && recipientPhone.isNotBlank()) {
                            viewModel.saveDelivery(order.id, recipientName, recipientPhone, status, notes.takeIf { it.isNotBlank() })
                            selectedOrderForDelivery = null
                        } else {
                            Toast.makeText(context, "الرجاء كتابة اسم ورقم هاتف المستلم", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("حفظ وتسجيل الاستلام", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedOrderForDelivery = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

// --- REPORTS SCREEN & PDF GENERATOR ---
fun showDatePicker(context: Context, initialTime: Long, onDateSelected: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { timeInMillis = initialTime }
    android.app.DatePickerDialog(
        context,
        R.style.CustomDatePickerDialogTheme,
        { _, year, month, dayOfMonth ->
            val resultCal = Calendar.getInstance()
            resultCal.set(Calendar.YEAR, year)
            resultCal.set(Calendar.MONTH, month)
            resultCal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            onDateSelected(resultCal.timeInMillis)
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@Composable
fun ReportsScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rawOrders by viewModel.orders.collectAsStateWithLifecycle()
    val rawAccounts by viewModel.accounts.collectAsStateWithLifecycle()
    val rawPayments by viewModel.payments.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()

    var selectedCurrencyFilter by remember { mutableStateOf("ALL") }

    val orders = remember(rawOrders, selectedCurrencyFilter) {
        if (selectedCurrencyFilter == "ALL") rawOrders else rawOrders.filter { it.baseCurrency == selectedCurrencyFilter }
    }
    val accounts = remember(rawAccounts, selectedCurrencyFilter) {
        if (selectedCurrencyFilter == "ALL") rawAccounts else rawAccounts.filter { it.currency == selectedCurrencyFilter }
    }
    val payments = remember(rawPayments, selectedCurrencyFilter) {
        if (selectedCurrencyFilter == "ALL") rawPayments else rawPayments.filter { it.currency == selectedCurrencyFilter }
    }

    var filterType by remember { mutableStateOf("ALL") }
    var customStartDate by remember { mutableStateOf(System.currentTimeMillis() - 7 * 24 * 3600 * 1000L) }
    var customEndDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var generating by remember { mutableStateOf(false) }

    // Calculate start and end timestamps based on selected filter
    val (startDate, endDate) = remember(filterType, customStartDate, customEndDate) {
        val todayCal = Calendar.getInstance()
        when (filterType) {
            "DAILY" -> {
                val cal = Calendar.getInstance()
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, Long.MAX_VALUE)
            }
            "WEEKLY" -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -7)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, Long.MAX_VALUE)
            }
            "MONTHLY" -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, Long.MAX_VALUE)
            }
            "YEARLY" -> {
                val cal = Calendar.getInstance()
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, Long.MAX_VALUE)
            }
            "CUSTOM" -> {
                val startCal = Calendar.getInstance().apply { timeInMillis = customStartDate }
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)
                
                val endCal = Calendar.getInstance().apply { timeInMillis = customEndDate }
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)
                Pair(startCal.timeInMillis, endCal.timeInMillis)
            }
            else -> Pair(0L, Long.MAX_VALUE) // ALL
        }
    }

    // Dynamic clean date-format helper
    fun formatArabicDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    fun formatArabicDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // Human-readable period descriptor
    val periodText = remember(filterType, startDate, endDate) {
        when (filterType) {
            "DAILY" -> "اليوم (${formatArabicDate(System.currentTimeMillis())})"
            "WEEKLY" -> "السبعة أيام الأخيرة (${formatArabicDate(startDate)} إلى الآن)"
            "MONTHLY" -> "الثلاثين يوماً الأخيرة (${formatArabicDate(startDate)} إلى الآن)"
            "YEARLY" -> "العام الحالي (${formatArabicDate(startDate)} إلى الآن)"
            "CUSTOM" -> "الفترة المخصصة من ${formatArabicDate(startDate)} إلى ${formatArabicDate(endDate)}"
            else -> "كافة البيانات التاريخية غير المفلترة"
        }
    }

    // Filter orders and payments by active timestamp range
    val filteredOrders = remember(orders, startDate, endDate) {
        orders.filter { it.orderDate in startDate..endDate }
    }
    val filteredPayments = remember(payments, startDate, endDate) {
        payments.filter { it.date in startDate..endDate }
    }

    // Unified statistics for the active period converted to the active display currency
    val activeCalcCurrency = remember(selectedCurrencyFilter, selectedCurrency) {
        if (selectedCurrencyFilter == "ALL") selectedCurrency else selectedCurrencyFilter
    }
    val filteredSpent = remember(filteredOrders, activeCalcCurrency) {
        filteredOrders.sumOf { convertCurrency(it.totalAmount, it.baseCurrency, activeCalcCurrency) }
    }
    val filteredPaid = remember(filteredOrders, activeCalcCurrency) {
        filteredOrders.sumOf { convertCurrency(it.paidAmount, it.baseCurrency, activeCalcCurrency) }
    }
    val filteredRemaining = remember(filteredOrders, activeCalcCurrency) {
        filteredOrders.sumOf { convertCurrency(it.remainingAmount, it.baseCurrency, activeCalcCurrency) }
    }

    val yerStats = remember(filteredOrders, filteredPayments) {
        val yerOrders = filteredOrders.filter { it.baseCurrency == "YER" }
        val yerPayments = filteredPayments.filter { it.currency == "YER" }
        val yerSpent = yerOrders.sumOf { it.totalAmount }
        val yerPaidDirect = yerPayments.sumOf { it.amount }
        Triple(yerSpent.toDouble(), yerPaidDirect.toDouble(), (yerSpent - yerPaidDirect).toDouble())
    }

    val sarStats = remember(filteredOrders, filteredPayments) {
        val sarOrders = filteredOrders.filter { it.baseCurrency == "SAR" }
        val sarPayments = filteredPayments.filter { it.currency == "SAR" }
        val sarSpent = sarOrders.sumOf { it.totalAmount }
        val sarPaidDirect = sarPayments.sumOf { it.amount }
        Triple(sarSpent.toDouble(), sarPaidDirect.toDouble(), (sarSpent - sarPaidDirect).toDouble())
    }

    val usdStats = remember(filteredOrders, filteredPayments) {
        val usdOrders = filteredOrders.filter { it.baseCurrency == "USD" }
        val usdPayments = filteredPayments.filter { it.currency == "USD" }
        val usdSpent = usdOrders.sumOf { it.totalAmount }
        val usdPaidDirect = usdPayments.sumOf { it.amount }
        Triple(usdSpent.toDouble(), usdPaidDirect.toDouble(), (usdSpent - usdPaidDirect).toDouble())
    }

    // Helper functions for PDF formatting
    fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%,.2f", value)
    }

    // SAF Document Creator Launcher for PDF Export
    val pdfCreatorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            generating = true
            coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val resolver = context.contentResolver
                    val pfd = resolver.openFileDescriptor(uri, "w")
                    if (pfd != null) {
                        val fos = FileOutputStream(pfd.fileDescriptor)
                        val document = PdfDocument()
                        
                        var currentPageNumber = 1
                        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, currentPageNumber).create() // A4 Size
                        var page = document.startPage(pageInfo)
                        var canvas = page.canvas
                        var yOffset = 40f

                        // Draw cell helper for correct Arabic text alignment and grid drawing
                        fun drawCell(
                            cv: Canvas,
                            text: String,
                            x: Float,
                            y: Float,
                            width: Int,
                            height: Float,
                            textSize: Float,
                            isBold: Boolean = false,
                            textColor: Int = android.graphics.Color.BLACK,
                            bgColor: Int? = null,
                            alignment: Layout.Alignment = Layout.Alignment.ALIGN_CENTER
                        ) {
                            val paint = Paint()
                            if (bgColor != null) {
                                paint.color = bgColor
                                cv.drawRect(x, y, x + width, y + height, paint)
                            }
                            paint.color = android.graphics.Color.LTGRAY
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = 1f
                            cv.drawRect(x, y, x + width, y + height, paint)
                            
                            val textPaint = TextPaint().apply {
                                color = textColor
                                this.textSize = textSize
                                isFakeBoldText = isBold
                            }
                            val layout = StaticLayout(
                                text,
                                textPaint,
                                width - 4,
                                alignment,
                                1.0f,
                                0.0f,
                                false
                            )
                            val textHeight = layout.height
                            val yTranslate = y + (height - textHeight) / 2f
                            
                            cv.save()
                            cv.translate(x + 2f, yTranslate)
                            layout.draw(cv)
                            cv.restore()
                        }

                        // Check page wrap helper to safely spawn new A4 pages
                        fun checkPageWrap(requiredHeight: Float, forceHeader: Boolean = false) {
                            if (yOffset + requiredHeight > 780f || forceHeader) {
                                val footerPaint = TextPaint().apply {
                                    color = android.graphics.Color.GRAY
                                    textSize = 9f
                                }
                                canvas.drawText("صفحة $currentPageNumber", 270f, 815f, footerPaint)
                                canvas.drawText("كشف رسمي موحد - سارة الحاج", 30f, 815f, footerPaint)
                                
                                document.finishPage(page)
                                currentPageNumber++
                                pageInfo = PdfDocument.PageInfo.Builder(595, 842, currentPageNumber).create()
                                page = document.startPage(pageInfo)
                                canvas = page.canvas
                                
                                yOffset = 40f
                                val headerPaint = Paint().apply { color = 0xFFE91E63.toInt() }
                                canvas.drawRect(30f, yOffset, 565f, yOffset + 4f, headerPaint)
                                yOffset += 10f
                                
                                val smallTitlePaint = TextPaint().apply {
                                    color = 0xFFE91E63.toInt()
                                    textSize = 10f
                                    isFakeBoldText = true
                                }
                                val titleLayout = StaticLayout(
                                    "سارة الحاج - كشف الحساب والعمليات الموحد (تابع صفحة $currentPageNumber)",
                                    smallTitlePaint,
                                    500,
                                    Layout.Alignment.ALIGN_OPPOSITE,
                                    1.0f,
                                    0.0f,
                                    false
                                )
                                canvas.save()
                                canvas.translate(30f, yOffset)
                                titleLayout.draw(canvas)
                                canvas.restore()
                                yOffset += 20f
                            }
                        }

                        // --- FIRST PAGE PRIMARY HEADER ---
                        val bannerPaint = Paint().apply { color = 0xFFFCE4EC.toInt() }
                        canvas.drawRoundRect(30f, 30f, 565f, 110f, 16f, 16f, bannerPaint)
                        
                        val accentPaint = Paint().apply { color = 0xFFE91E63.toInt() }
                        canvas.drawRect(550f, 30f, 565f, 110f, accentPaint)
                        
                        val titlePaint = TextPaint().apply {
                            color = 0xFF880E4F.toInt()
                            textSize = 18f
                            isFakeBoldText = true
                        }
                        val titleLayout = StaticLayout(
                            "كشف الحساب والعمليات المالي الرسمي الموحد",
                            titlePaint,
                            480,
                            Layout.Alignment.ALIGN_OPPOSITE,
                            1.0f,
                            0.0f,
                            false
                        )
                        canvas.save()
                        canvas.translate(50f, 42f)
                        titleLayout.draw(canvas)
                        canvas.restore()
                        
                        val subtitlePaint = TextPaint().apply {
                            color = 0xFFE91E63.toInt()
                            textSize = 11f
                            isFakeBoldText = true
                        }
                        val subtitleLayout = StaticLayout(
                            "مؤسسة سارة الحاج الفاخرة لخدمات الأعمال والخدمات اللوجستية",
                            subtitlePaint,
                            480,
                            Layout.Alignment.ALIGN_OPPOSITE,
                            1.0f,
                            0.0f,
                            false
                        )
                        canvas.save()
                        canvas.translate(50f, 70f)
                        subtitleLayout.draw(canvas)
                        canvas.restore()
                        
                        yOffset = 130f
                        
                        // Metadata Block
                        val infoPaint = TextPaint().apply {
                            color = android.graphics.Color.DKGRAY
                            textSize = 10f
                        }
                        val infoBuilder = StringBuilder()
                        infoBuilder.append("الفترة الزمنية للتقرير: $periodText\n")
                        infoBuilder.append("تاريخ ووقت التصدير: ${formatArabicDateTime(System.currentTimeMillis())}\n")
                        if (selectedCurrencyFilter == "ALL") {
                            infoBuilder.append("العملة الموحدة لعرض الحساب: جميع العملات (YER, SAR, USD)\n")
                        } else {
                            infoBuilder.append("العملة الموحدة لعرض الحساب: $selectedCurrencyFilter (${getCurrencySymbol(selectedCurrencyFilter)})\n")
                        }
                        infoBuilder.append("حالة التوثيق والأمان: حساب أعمال آمن ومصدق رسمياً")
                        
                        val infoLayout = StaticLayout(
                            infoBuilder.toString(),
                            infoPaint,
                            535,
                            Layout.Alignment.ALIGN_OPPOSITE,
                            1.2f,
                            0.0f,
                            false
                        )
                        canvas.save()
                        canvas.translate(30f, yOffset)
                        infoLayout.draw(canvas)
                        canvas.restore()
                        yOffset += infoLayout.height + 20f

                         if (selectedCurrencyFilter == "ALL") {
                            checkPageWrap(140f)
                            drawCell(canvas, "ملخص إجماليات الفترة المنظمة حسب العملات المتاحة في النظام", 30f, yOffset, 535, 20f, 10.5f, true, 0xFF880E4F.toInt(), null, Layout.Alignment.ALIGN_OPPOSITE)
                            yOffset += 22f
                            
                            val summColHeaders = listOf("العملة", "إجمالي المبيعات والطلبيات", "إجمالي المقبوضات والتحصيلات", "الديون والمستحقات المتبقية")
                            val summColWidths = listOf(115, 140, 140, 140)
                            val summColLefts = mutableListOf<Float>()
                            var scRight = 565f
                            for (w in summColWidths) {
                                summColLefts.add(scRight - w)
                                scRight -= w
                            }
                            
                            for (i in summColHeaders.indices) {
                                drawCell(
                                    cv = canvas,
                                    text = summColHeaders[i],
                                    x = summColLefts[i],
                                    y = yOffset,
                                    width = summColWidths[i],
                                    height = 24f,
                                    textSize = 9.5f,
                                    isBold = true,
                                    textColor = android.graphics.Color.WHITE,
                                    bgColor = 0xFF880E4F.toInt(),
                                    alignment = Layout.Alignment.ALIGN_CENTER
                                )
                            }
                            yOffset += 24f
                            
                            val currenciesData = listOf(
                                Triple("ريال يمني (YER)", yerStats, 0xFFFFF0F5.toInt()),
                                Triple("ريال سعودي (SAR)", sarStats, android.graphics.Color.WHITE),
                                Triple("دولار أمريكي (USD)", usdStats, 0xFFFFF0F5.toInt())
                            )
                            
                            for ((lbl, stats, bg) in currenciesData) {
                                val sSym = getCurrencySymbol(lbl.substringAfter("(").substringBefore(")"))
                                drawCell(canvas, lbl, summColLefts[0], yOffset, summColWidths[0], 24f, 9f, true, 0xFF2D2D2D.toInt(), bg, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, "${formatMoney(stats.first)} $sSym", summColLefts[1], yOffset, summColWidths[1], 24f, 9f, false, 0xFFE91E63.toInt(), bg, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, "${formatMoney(stats.second)} $sSym", summColLefts[2], yOffset, summColWidths[2], 24f, 9f, false, 0xFF1B5E20.toInt(), bg, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, "${formatMoney(stats.third)} $sSym", summColLefts[3], yOffset, summColWidths[3], 24f, 9f, true, 0xFFB71C1C.toInt(), bg, Layout.Alignment.ALIGN_CENTER)
                                yOffset += 24f
                            }
                            
                            drawCell(canvas, "إجمالي عدد طلبيات الفترة: ${filteredOrders.size} طلب | إجمالي عدد العمليات المقبوضة: ${filteredPayments.size} عملية", 30f, yOffset + 4f, 535, 18f, 8.5f, false, android.graphics.Color.GRAY, null, Layout.Alignment.ALIGN_CENTER)
                            yOffset += 28f
                        } else {
                            // Totals Card Box
                            checkPageWrap(90f)
                            val summaryBoxPaint = Paint().apply { color = 0xFFFFF8FC.toInt() }
                            canvas.drawRoundRect(30f, yOffset, 565f, yOffset + 75f, 12f, 12f, summaryBoxPaint)
                            
                            summaryBoxPaint.apply {
                                color = 0xFFE1BEE7.toInt()
                                style = Paint.Style.STROKE
                                strokeWidth = 1f
                            }
                            canvas.drawRoundRect(30f, yOffset, 565f, yOffset + 75f, 12f, 12f, summaryBoxPaint)
                            
                            val curSym = getCurrencySymbol(selectedCurrencyFilter)
                            drawCell(canvas, "إجمالي مبيعات وطلبيات الفترة", 400f, yOffset + 8f, 150, 20f, 9.5f, true, 0xFF880E4F.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            drawCell(canvas, "${formatMoney(filteredSpent)} $curSym", 400f, yOffset + 30f, 150, 24f, 12f, true, 0xFFE91E63.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            
                            drawCell(canvas, "إجمالي المدفوعات والمحصلات", 240f, yOffset + 8f, 150, 20f, 9.5f, true, 0xFF1B5E20.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            drawCell(canvas, "${formatMoney(filteredPaid)} $curSym", 240f, yOffset + 30f, 150, 24f, 12f, true, 0xFF4CAF50.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            
                            drawCell(canvas, "إجمالي المتبقي / الديون", 80f, yOffset + 8f, 150, 20f, 9.5f, true, 0xFFB71C1C.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            drawCell(canvas, "${formatMoney(filteredRemaining)} $curSym", 80f, yOffset + 30f, 150, 24f, 12f, true, 0xFFF44336.toInt(), null, Layout.Alignment.ALIGN_CENTER)
                            
                            drawCell(canvas, "عدد طلبات الفترة: ${filteredOrders.size} طلب | عدد العمليات المقبوضة: ${filteredPayments.size} عملية", 30f, yOffset + 55f, 535, 18f, 8.5f, false, android.graphics.Color.GRAY, null, Layout.Alignment.ALIGN_CENTER)
                            yOffset += 95f
                        }

                        // --- TABLE 1: ORDERS ---
                        // Measure cell height helper using StaticLayout
                        fun measureCellHeight(
                            text: String,
                            width: Int,
                            textSize: Float,
                            isBold: Boolean = false
                        ): Float {
                            val textPaint = TextPaint().apply {
                                this.textSize = textSize
                                isFakeBoldText = isBold
                            }
                            val layout = StaticLayout(
                                text,
                                textPaint,
                                width - 4,
                                Layout.Alignment.ALIGN_NORMAL,
                                1.0f,
                                0.0f,
                                false
                            )
                            return layout.height.toFloat() + 8f
                        }

                        checkPageWrap(50f)
                        drawCell(canvas, "أولاً: جدول كشف الطلبيات المفصل (${filteredOrders.size} طلب)", 30f, yOffset, 535, 20f, 11f, true, 0xFF880E4F.toInt(), null, Layout.Alignment.ALIGN_OPPOSITE)
                        yOffset += 24f
                        
                        val colHeaders = listOf("الرمز", "الطرف / المندوبة", "المنتج ومواصفاته بالتفصيل", "التاريخ", "الإجمالي", "المدفوع", "الحالة")
                        val colWidths = listOf(35, 100, 140, 70, 70, 65, 55)
                        
                        val rightMargin = 565f
                        val colLefts = mutableListOf<Float>()
                        var currentRight = rightMargin
                        for (w in colWidths) {
                            colLefts.add(currentRight - w)
                            currentRight -= w
                        }
                        
                        checkPageWrap(24f)
                        for (i in colHeaders.indices) {
                            drawCell(
                                cv = canvas,
                                text = colHeaders[i],
                                x = colLefts[i],
                                y = yOffset,
                                width = colWidths[i],
                                height = 24f,
                                textSize = 9.5f,
                                isBold = true,
                                textColor = android.graphics.Color.WHITE,
                                bgColor = 0xFFE91E63.toInt(),
                                alignment = Layout.Alignment.ALIGN_CENTER
                            )
                        }
                        yOffset += 24f
                        
                        if (filteredOrders.isEmpty()) {
                            checkPageWrap(30f)
                            drawCell(canvas, "لا توجد طلبيات مسجلة خلال الفترة الزمنية المحددة", 30f, yOffset, 535, 30f, 10f, false, android.graphics.Color.GRAY, null, Layout.Alignment.ALIGN_CENTER)
                            yOffset += 30f
                        } else {
                            filteredOrders.forEachIndexed { index, order ->
                                val party = parties.find { it.id == order.partyId }
                                val partyName = party?.name ?: "غير معروف"
                                val partyType = when (party?.type) {
                                    "CUSTOMER" -> "زبون"
                                    "MANDOUB" -> "مندوبة"
                                    else -> "غير معروف"
                                }
                                val partyDisplay = "$partyName ($partyType)"
                                
                                val orderDateStr = formatArabicDate(order.orderDate)
                                
                                // Fetch products synchronously inside the coroutine thread!
                                val orderProducts = viewModel.getProductsByOrderSuspend(order.id)
                                val productDetails = if (orderProducts.isEmpty()) {
                                    "لا توجد منتجات"
                                } else {
                                    orderProducts.joinToString("\n") { p ->
                                        val specs = listOfNotNull(
                                            p.size?.takeIf { it.isNotBlank() }?.let { "مقاس: $it" },
                                            p.color?.takeIf { it.isNotBlank() }?.let { "لون: $it" }
                                        ).joinToString(", ")
                                        val specsStr = if (specs.isNotEmpty()) " ($specs)" else ""
                                        "${p.name}$specsStr - عدد: ${p.quantity}"
                                    }
                                }
                                
                                val orderTotalDisplay = order.totalAmount
                                val orderPaidDisplay = order.paidAmount
                                val orderCurrencySymbol = getCurrencySymbol(order.baseCurrency)
                                val totalDisplay = "${formatMoney(orderTotalDisplay)} $orderCurrencySymbol"
                                val paidDisplay = "${formatMoney(orderPaidDisplay)} $orderCurrencySymbol"
                                
                                val cellTexts = listOf(
                                    "#${order.id}",
                                    partyDisplay,
                                    productDetails,
                                    orderDateStr,
                                    totalDisplay,
                                    paidDisplay,
                                    order.status
                                )
                                val cellWidths = listOf(35, 100, 140, 70, 70, 65, 55)
                                val cellBoldList = listOf(false, false, false, false, true, false, true)
                                val cellTextSizes = listOf(8f, 8f, 8f, 8f, 8.5f, 8.5f, 8f)
                                
                                // Measure max height of the row based on cell text content
                                var maxRowHeight = 24f
                                for (c in cellTexts.indices) {
                                    val h = measureCellHeight(cellTexts[c], cellWidths[c], cellTextSizes[c], cellBoldList[c])
                                    if (h > maxRowHeight) {
                                        maxRowHeight = h
                                    }
                                }
                                
                                checkPageWrap(maxRowHeight)
                                val bgColor = if (index % 2 == 1) 0xFFFFF0F5.toInt() else android.graphics.Color.WHITE
                                
                                drawCell(canvas, cellTexts[0], colLefts[0], yOffset, cellWidths[0], maxRowHeight, 8f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, cellTexts[1], colLefts[1], yOffset, cellWidths[1], maxRowHeight, 8f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_OPPOSITE)
                                drawCell(canvas, cellTexts[2], colLefts[2], yOffset, cellWidths[2], maxRowHeight, 8f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_OPPOSITE)
                                drawCell(canvas, cellTexts[3], colLefts[3], yOffset, cellWidths[3], maxRowHeight, 8f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, cellTexts[4], colLefts[4], yOffset, cellWidths[4], maxRowHeight, 8.5f, true, 0xFF880E4F.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, cellTexts[5], colLefts[5], yOffset, cellWidths[5], maxRowHeight, 8.5f, false, 0xFF1B5E20.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, cellTexts[6], colLefts[6], yOffset, cellWidths[6], maxRowHeight, 8f, true, 0xFF880E4F.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                
                                yOffset += maxRowHeight
                            }
                        }
                        yOffset += 15f

                        // --- TABLE 2: PAYMENTS ---
                        checkPageWrap(50f)
                        drawCell(canvas, "ثانياً: جدول كشف المقبوضات والعمليات المالية (${filteredPayments.size} عملية)", 30f, yOffset, 535, 20f, 11f, true, 0xFF1B5E20.toInt(), null, Layout.Alignment.ALIGN_OPPOSITE)
                        yOffset += 24f
                        
                        val payColHeaders = listOf("العملية", "الطرف / المندوبة", "الحساب المستلم", "التاريخ", "المبلغ المقبوض")
                        val payColWidths = listOf(50, 130, 110, 110, 135)
                        
                        val payColLefts = mutableListOf<Float>()
                        var payCurrentRight = rightMargin
                        for (w in payColWidths) {
                            payColLefts.add(payCurrentRight - w)
                            payCurrentRight -= w
                        }
                        
                        checkPageWrap(24f)
                        for (i in payColHeaders.indices) {
                            drawCell(
                                cv = canvas,
                                text = payColHeaders[i],
                                x = payColLefts[i],
                                y = yOffset,
                                width = payColWidths[i],
                                height = 24f,
                                textSize = 9.5f,
                                isBold = true,
                                textColor = android.graphics.Color.WHITE,
                                bgColor = 0xFF1B5E20.toInt(),
                                alignment = Layout.Alignment.ALIGN_CENTER
                            )
                        }
                        yOffset += 24f
                        
                        if (filteredPayments.isEmpty()) {
                            checkPageWrap(30f)
                            drawCell(canvas, "لا توجد عمليات مالية مسجلة خلال الفترة الزمنية المحددة", 30f, yOffset, 535, 30f, 10f, false, android.graphics.Color.GRAY, null, Layout.Alignment.ALIGN_CENTER)
                            yOffset += 30f
                        } else {
                            filteredPayments.forEachIndexed { index, payment ->
                                val party = parties.find { it.id == payment.partyId }
                                val partyName = party?.name ?: "غير معروف"
                                val partyType = when (party?.type) {
                                    "CUSTOMER" -> "زبون"
                                    "MANDOUB" -> "مندوبة"
                                    else -> "غير معروف"
                                }
                                val partyDisplay = "$partyName ($partyType)"
                                
                                val accountName = accounts.find { it.id == payment.accountId }?.name ?: "غير معروف"
                                val paymentDateStr = formatArabicDate(payment.date)
                                
                                val payAmountDisplay = payment.amount
                                val currencySymbol = getCurrencySymbol(payment.currency)
                                val amountDisplay = "${formatMoney(payAmountDisplay)} $currencySymbol"
                                
                                val payCellTexts = listOf(
                                    "#${payment.id}",
                                    partyDisplay,
                                    accountName,
                                    paymentDateStr,
                                    amountDisplay
                                )
                                val payCellWidths = listOf(50, 130, 110, 110, 135)
                                val payCellBoldList = listOf(false, false, false, false, true)
                                val payCellTextSizes = listOf(8.5f, 8.5f, 8.5f, 8.5f, 9.5f)
                                
                                var maxPayCellHeight = 24f
                                for (c in payCellTexts.indices) {
                                    val h = measureCellHeight(payCellTexts[c], payCellWidths[c], payCellTextSizes[c], payCellBoldList[c])
                                    if (h > maxPayCellHeight) {
                                        maxPayCellHeight = h
                                    }
                                }
                                
                                checkPageWrap(maxPayCellHeight)
                                val bgColor = if (index % 2 == 1) 0xFFE8F5E9.toInt() else android.graphics.Color.WHITE
                                
                                drawCell(canvas, payCellTexts[0], payColLefts[0], yOffset, payCellWidths[0], maxPayCellHeight, 8.5f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, payCellTexts[1], payColLefts[1], yOffset, payCellWidths[1], maxPayCellHeight, 8.5f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_OPPOSITE)
                                drawCell(canvas, payCellTexts[2], payColLefts[2], yOffset, payCellWidths[2], maxPayCellHeight, 8.5f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_OPPOSITE)
                                drawCell(canvas, payCellTexts[3], payColLefts[3], yOffset, payCellWidths[3], maxPayCellHeight, 8.5f, false, 0xFF2D2D2D.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                drawCell(canvas, payCellTexts[4], payColLefts[4], yOffset, payCellWidths[4], maxPayCellHeight, 9.5f, true, 0xFF1B5E20.toInt(), bgColor, Layout.Alignment.ALIGN_CENTER)
                                
                                yOffset += maxPayCellHeight
                            }
                        }

                        // Draw footer for the last page
                        val footerPaint = TextPaint().apply {
                            color = android.graphics.Color.GRAY
                            textSize = 9f
                        }
                        canvas.drawText("صفحة $currentPageNumber", 270f, 815f, footerPaint)
                        canvas.drawText("كشف رسمي موحد - سارة الحاج", 30f, 815f, footerPaint)
                        
                        document.finishPage(page)
                        document.writeTo(fos)
                        document.close()
                        fos.close()
                        pfd.close()

                        coroutineScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            Toast.makeText(context, "تم تصدير وحفظ التقرير بصيغة PDF المفلترة بنجاح!", Toast.LENGTH_LONG).show()
                            generating = false
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    coroutineScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "فشل حفظ الملف: ${e.message}", Toast.LENGTH_LONG).show()
                        generating = false
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper Luxury Branding Card Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_brand_logo),
                        contentDescription = "شعار سارة الحاج",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "مركز الكشوفات والتقارير الموحد",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "صممي وصدّري كشوفات الحسابات والطلبيات المفلترة لجميع المندوبات والشركاء كملفات PDF رسمية تدعم العربية بشكل كامل.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Segmented Currency Filter Row
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "نظام فلترة العملة النشطة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val currencies = listOf(
                        "ALL" to "جميع العملات (ALL)",
                        "YER" to "ريال يمني (YER)",
                        "SAR" to "ريال سعودي (SAR)",
                        "USD" to "دولار أمريكي (USD)"
                    )
                    
                    currencies.forEach { (curr, label) ->
                        val isSelected = selectedCurrencyFilter == curr
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCurrencyFilter = curr },
                            label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        // Segmented Time Filter Row
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "نظام الفلترة والفرز الزمني",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to "كافة البيانات",
                        "DAILY" to "يومي",
                        "WEEKLY" to "أسبوعي",
                        "MONTHLY" to "شهري",
                        "YEARLY" to "سنوي",
                        "CUSTOM" to "مخصص من - إلى"
                    )
                    
                    filters.forEach { (type, label) ->
                        val isSelected = filterType == type
                        FilterChip(
                            selected = isSelected,
                            onClick = { filterType = type },
                            label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        // Custom Date Range Picker Container
        if (filterType == "CUSTOM") {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "تحديد الفترة المخصصة للفواتير والعمليات",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    showDatePicker(context, customStartDate) { selectedTime ->
                                        customStartDate = selectedTime
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("من تاريخ (بداية)", fontSize = 10.sp, color = Color.Gray)
                                    Text(formatArabicDate(customStartDate), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    showDatePicker(context, customEndDate) { selectedTime ->
                                        customEndDate = selectedTime
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("إلى تاريخ (نهاية)", fontSize = 10.sp, color = Color.Gray)
                                    Text(formatArabicDate(customEndDate), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Real-Time Stat Cards for the active period
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ملخص مؤشرات الفترة المحددة",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    
                    if (selectedCurrencyFilter == "ALL") {
                        val currenciesStats = listOf(
                            Triple("ريال يمني (YER)", yerStats, Color(0xFFE91E63)),
                            Triple("ريال سعودي (SAR)", sarStats, Color(0xFFCE93D8)),
                            Triple("دولار أمريكي (USD)", usdStats, Color(0xFF4CAF50))
                        )
                        
                        currenciesStats.forEach { (lbl, stats, color) ->
                            val sym = getCurrencySymbol(lbl.substringAfter("(").substringBefore(")"))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(lbl, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("المبيعات", fontSize = 10.sp, color = Color.Gray)
                                            Text("${formatMoney(stats.first)} $sym", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("المقبوضات", fontSize = 10.sp, color = Color.Gray)
                                            Text("${formatMoney(stats.second)} $sym", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("المتبقي", fontSize = 10.sp, color = Color.Gray)
                                            Text("${formatMoney(stats.third)} $sym", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Sales and Spent
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("مبيعات الفترة المفلترة", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatMoney(filteredSpent)} ${getCurrencySymbol(selectedCurrencyFilter)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("المقبوضات المحصلة", fontSize = 11.sp, color = Color(0xFF2E7D32))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatMoney(filteredPaid)} ${getCurrencySymbol(selectedCurrencyFilter)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }

                        // Remaining Debt Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("الديون والمستحقات المتبقية للفترة", fontSize = 11.sp, color = Color(0xFFC62828))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${formatMoney(filteredRemaining)} ${getCurrencySymbol(selectedCurrencyFilter)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detail counts
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "حالة الفلترة النشطة: $periodText",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "عدد الطلبيات: ${filteredOrders.size} | عدد المقبوضات المالية: ${filteredPayments.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Export Actions
        item {
            if (generating) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(text = "جاري تجميع البيانات وتوليد مستند الـ PDF...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        val formattedDate = SimpleDateFormat("yyyy_MM_dd", Locale.getDefault()).format(Date())
                        pdfCreatorLauncher.launch("Sarah_Alhaj_Business_Statement_$formattedDate.pdf")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Assessment, contentDescription = null, tint = Color.White)
                        Text(
                            text = "تصدير كشف PDF للفترة المفلترة",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

// --- BACKUP & RESTORE SCREEN ---
@Composable
fun BackupScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()

    var statusMessage by remember { mutableStateOf("اضغط أدناه لإنشاء نسخة احتياطية مشفرة لجميع السجلات والصور") }

    // SAF File Creator for ZIP backup export
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            statusMessage = "جاري بدء النسخ الاحتياطي..."
            viewModel.exportBackup(context, context.contentResolver.openOutputStream(uri)!!) { progress ->
                statusMessage = progress
            }
        }
    }

    // SAF Document Picker for ZIP backup import
    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            statusMessage = "جاري استيراد وفك ضغط النسخة الاحتياطية..."
            viewModel.importBackup(context, context.contentResolver.openInputStream(uri)!!) { progress ->
                statusMessage = progress
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(72.dp)
                )
                Text(
                    text = "مركز النسخ الاحتياطي والاستعادة والأمان",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "آخر نسخ احتياطي ناجح: " + if (lastBackupTime > 0) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(lastBackupTime))
                    } else "لم يتم النسخ الاحتياطي بعد",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )

                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = statusMessage,
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { backupExportLauncher.launch("Sarah_Alhaj_Business_Backup.zip") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("تصدير نسخة ZIP الاحتياطية بالكامل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Button(
                        onClick = { backupImportLauncher.launch(arrayOf("application/zip")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("استيراد نسخة ZIP الاحتياطية بالكامل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

// --- SETTINGS SCREEN ---
@Composable
fun SettingsScreen(viewModel: AppViewModel) {
    var oldPasscode by remember { mutableStateOf("") }
    var newPasscode by remember { mutableStateOf("") }
    val passcodeChangeSuccess by viewModel.passcodeChangeSuccess.collectAsStateWithLifecycle()
    val error by viewModel.loginError.collectAsStateWithLifecycle()

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "إعدادات الأمان والحماية لسارة الحاج",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = oldPasscode,
                    onValueChange = { if (it.length <= 6) oldPasscode = it },
                    label = { Text("رمز الدخول الحالي (الحالي)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = newPasscode,
                    onValueChange = { if (it.length <= 6) newPasscode = it },
                    label = { Text("رمز الدخول الجديد الآمن") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (error != null) {
                    Text(text = error ?: "", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }

                if (passcodeChangeSuccess) {
                    Text(text = "تم تغيير رمز الدخول بنجاح تام!", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                    LaunchedEffect(Unit) {
                        Toast.makeText(context, "تم تحديث رمز الدخول بنجاح!", Toast.LENGTH_SHORT).show()
                        oldPasscode = ""
                        newPasscode = ""
                        viewModel.resetPasscodeChangeState()
                    }
                }

                Button(
                    onClick = {
                        if (oldPasscode.isNotBlank() && newPasscode.isNotBlank()) {
                            viewModel.changePasscode(oldPasscode, newPasscode)
                        } else {
                            Toast.makeText(context, "الرجاء تعبئة الخانتين", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حفظ رمز الدخول الجديد", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- ATTRIBUTE SERIALIZATION HELPERS ---
fun Map<String, String>.serializeAttributes(): String {
    return this.entries.joinToString(";;") { "${it.key}::${it.value}" }
}

fun String?.deserializeAttributes(): Map<String, String> {
    if (this.isNullOrBlank()) return emptyMap()
    return this.split(";;").mapNotNull {
        val parts = it.split("::", limit = 2)
        if (parts.size == 2) parts[0] to parts[1] else null
    }.toMap()
}

// --- PRODUCT EDITOR DIALOG ---
@Composable
fun ProductEditorDialog(
    initialProduct: OrderProduct? = null,
    onDismiss: () -> Unit,
    onSave: (OrderProduct) -> Unit
) {
    val categories = listOf(
        "ملابس نسائية",
        "ملابس الأطفال",
        "الأواني المنزلية والمعيشة",
        "الملابس الرجالية",
        "الملابس الداخلية",
        "ملابس النوم",
        "الصحة والجمال",
        "المجوهرات والإكسسوارات",
        "الأحذية",
        "الملابس ذات المقاسات الكبيرة",
        "الأطفال والأمومة",
        "الرياضة والأنشطة الخارجية",
        "الحقائب والأمتعة",
        "الهواتف الخلوية وإكسسواراتها",
        "الإلكترونيات",
        "الألعاب",
        "المنسوجات المنزلية",
        "أدوات وتحسين المنزل",
        "اللوازم المدرسية والمكتبية",
        "السيارات",
        "الأجهزة",
        "مستلزمات الحيوانات الأليفة"
    )

    val customFieldsMap = mapOf(
        "ملابس نسائية" to listOf("الخامة/القماش", "الموديل"),
        "ملابس الأطفال" to listOf("الفئة العمرية", "الجنس"),
        "الأواني المنزلية والمعيشة" to listOf("المادة المصنوعة منها", "السعة/الأبعاد"),
        "الملابس الرجالية" to listOf("الخامة/القماش", "نوع الياقة"),
        "الملابس الداخلية" to listOf("الخامة", "الماركة"),
        "ملابس النوم" to listOf("الموسم", "الخامة"),
        "الصحة والجمال" to listOf("تاريخ الانتهاء", "الحجم/الوزن"),
        "المجوهرات والإكسسوارات" to listOf("نوع المعدن", "نوع الحجر"),
        "الأحذية" to listOf("مادة الحذاء", "بلد الصنع"),
        "الملابس ذات المقاسات الكبيرة" to listOf("الموديل", "الخامة"),
        "الأطفال والأمومة" to listOf("نوع المنتج", "الفئة العمرية"),
        "الرياضة والأنشطة الخارجية" to listOf("نوع الرياضة", "مقاوم للماء"),
        "الحقائب والأمتعة" to listOf("الحجم/السعة", "الأبعاد"),
        "الهواتف الخلوية وإكسسواراتها" to listOf("الموديل المتوافق", "نوع الإكسسوار"),
        "الإلكترونيات" to listOf("الجهد الكهربائي", "قوة الواط"),
        "الألعاب" to listOf("العمر الموصى به", "البطارية مطلوبة"),
        "المنسوجات المنزلية" to listOf("أبعاد القماش", "عدد القطع"),
        "أدوات وتحسين المنزل" to listOf("نوع الأداة", "الاستخدام"),
        "اللوازم المدرسية والمكتبية" to listOf("الكمية في العلبة", "الماركة"),
        "السيارات" to listOf("موديل السيارة المتوافق", "نوع الجزء"),
        "الأجهزة" to listOf("كفاءة الطاقة", "الضمان"),
        "مستلزمات الحيوانات الأليفة" to listOf("نوع الحيوان", "الماركة")
    )

    var category by remember { mutableStateOf(initialProduct?.category ?: "") }
    var pName by remember { mutableStateOf(initialProduct?.name ?: "") }
    var pSku by remember { mutableStateOf(initialProduct?.sku ?: "") }
    var pUrl by remember { mutableStateOf(initialProduct?.url ?: "") }
    var pColor by remember { mutableStateOf(initialProduct?.color ?: "") }
    var pSize by remember { mutableStateOf(initialProduct?.size ?: "") }
    var pQty by remember { mutableStateOf(initialProduct?.quantity?.toString() ?: "1") }
    var pPrice by remember { mutableStateOf(initialProduct?.unitPrice?.toString() ?: "") }

    // Dynamic fields state map
    val dynamicValues = remember { mutableStateMapOf<String, String>() }

    // Pre-populate dynamic values if editing
    LaunchedEffect(category, initialProduct) {
        if (category == initialProduct?.category) {
            val existing = initialProduct?.categoryFields.deserializeAttributes()
            existing.forEach { (k, v) -> dynamicValues[k] = v }
        }
    }

    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProduct == null) "إضافة منتج جديد" else "تعديل المنتج", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Category Dropdown
                var dropdownExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category.ifEmpty { "اختر الفئة (مطلوب)" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("فئة المنتج *") },
                        trailingIcon = {
                            IconButton(onClick = { dropdownExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "عرض الفئات"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    dropdownExpanded = false
                                    dynamicValues.clear()
                                }
                            )
                        }
                    }
                }

                if (category.isNotEmpty()) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text("اسم المنتج *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pQty,
                        onValueChange = { pQty = it },
                        label = { Text("الكمية *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pPrice,
                        onValueChange = { pPrice = it },
                        label = { Text("سعر الوحدة بالعملة الأساسية للطلب *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pSku,
                        onValueChange = { pSku = it },
                        label = { Text("الرمز SKU") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pUrl,
                        onValueChange = { pUrl = it },
                        label = { Text("رابط المنتج الإلكتروني") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pColor,
                        onValueChange = { pColor = it },
                        label = { Text("اللون") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pSize,
                        onValueChange = { pSize = it },
                        label = { Text("المقاس") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Dynamic Fields for selected Category
                    val fields = customFieldsMap[category] ?: emptyList()
                    if (fields.isNotEmpty()) {
                        Text(
                            text = "حقول مخصصة لفئة ($category) *",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        fields.forEach { field ->
                            val currentVal = dynamicValues[field] ?: ""
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { dynamicValues[field] = it },
                                label = { Text("$field *") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "يرجى اختيار فئة المنتج أولاً لعرض الحقول المناسبة.",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qtyVal = pQty.toIntOrNull() ?: 1
                    val priceVal = pPrice.toLongOrNull() ?: 0L
                    
                    if (category.isEmpty()) {
                        Toast.makeText(context, "الرجاء اختيار فئة المنتج أولاً", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (pName.isBlank()) {
                        Toast.makeText(context, "الرجاء إدخال اسم المنتج", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (priceVal <= 0) {
                        Toast.makeText(context, "الرجاء إدخال سعر منتج صحيح وأكبر من الصفر", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (qtyVal <= 0) {
                        Toast.makeText(context, "الرجاء إدخال كمية صحيحة وأكبر من الصفر", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    // Validate custom fields
                    val fields = customFieldsMap[category] ?: emptyList()
                    for (field in fields) {
                        if (dynamicValues[field].isNullOrBlank()) {
                            Toast.makeText(context, "الرجاء تعبئة الحقل الإلزامي: $field", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                    }

                    // If all validations pass, create the product and callback
                    val serializedFields = dynamicValues.filter { it.value.isNotBlank() }.serializeAttributes()
                    val resultProduct = OrderProduct(
                        id = initialProduct?.id ?: 0,
                        orderId = initialProduct?.orderId ?: 0,
                        name = pName,
                        sku = pSku.takeIf { it.isNotBlank() },
                        url = pUrl.takeIf { it.isNotBlank() },
                        color = pColor.takeIf { it.isNotBlank() },
                        size = pSize.takeIf { it.isNotBlank() },
                        quantity = qtyVal,
                        unitPrice = priceVal,
                        totalPrice = qtyVal * priceVal,
                        category = category,
                        categoryFields = serializedFields,
                        receivedQuantity = initialProduct?.receivedQuantity ?: 0,
                        notes = initialProduct?.notes,
                        matchingStatus = initialProduct?.matchingStatus ?: "لم تتم مطابقته",
                        isSorted = initialProduct?.isSorted ?: false,
                        deliveryStatus = initialProduct?.deliveryStatus ?: "بانتظار الاستلام"
                    )
                    onSave(resultProduct)
                }
            ) {
                Text(if (initialProduct == null) "إضافة" else "حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
