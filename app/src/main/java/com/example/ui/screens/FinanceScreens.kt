package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.*
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.*

@Composable
fun OfficialFeeScheduleCard(
    config: SchoolConfigEntity,
    modifier: Modifier = Modifier
) {
    val feeTiers = remember(config) {
        listOf(
            Triple("1. ${FeeType.ADMISSION.label}", "${FeeType.ADMISSION.hausaLabel} • ${FeeType.ADMISSION.frequencyLabel}", config.admissionFeeNgn),
            Triple("2. ${FeeType.MONTHLY.label}", "${FeeType.MONTHLY.hausaLabel} • ${FeeType.MONTHLY.frequencyLabel}", config.monthlyFeeNgn),
            Triple("3. ${FeeType.WALIMA_SAUKA.label}", "${FeeType.WALIMA_SAUKA.hausaLabel} • Sau biyu a shekara", config.walimaSaukaFeeNgn),
            Triple("4. ${FeeType.ANNUAL.label}", "${FeeType.ANNUAL.hausaLabel} • ${FeeType.ANNUAL.frequencyLabel}", config.annualFeeNgn),
            Triple("5. ${FeeType.KHATMUL.label}", "${FeeType.KHATMUL.hausaLabel} • ${FeeType.KHATMUL.frequencyLabel}", config.khatmulFeeNgn)
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Official 5-Tier Fee Structure",
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldDeep
                    )
                    Text(
                        "Biya Sau Biyar • ${config.schoolName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldDark
                    )
                }
                StatusPill("5 FEES", EmeraldSoft, EmeraldDeep)
            }
            HorizontalDivider(color = BorderWarm)
            feeTiers.forEachIndexed { index, (title, subtitle, amount) ->
                val isKhatmulPending = index == 4 && !config.khatmulFeePolicyApproved
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text(
                            text = if (isKhatmulPending) "$subtitle • Under policy review (disabled until Admin approval)" else subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isKhatmulPending) GoldDark else InkMuted
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            text = formatNaira(amount),
                            backgroundColor = if (index == 4) GoldLight else EmeraldSoft,
                            contentColor = if (index == 4) GoldDark else EmeraldDeep
                        )
                        if (isKhatmulPending) {
                            StatusPill(
                                text = "Under Review",
                                backgroundColor = DangerRed.copy(alpha = 0.12f),
                                contentColor = DangerRed
                            )
                        }
                    }
                }
                if (index < feeTiers.lastIndex) {
                    HorizontalDivider(color = BorderWarm.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
fun SchoolFeesPaymentNoticeCard(
    config: SchoolConfigEntity,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var showNoticeFlyer by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.5.dp, GoldAccent)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldDeep,
                    textAlign = TextAlign.Center
                )
                StatusPill("SCHOOL FEES PAYMENT NOTICE", GoldLight, GoldDark)
                Text(
                    "Assalamu Alaikum Warahmatullahi Wabarakatuh",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Ana sanar da dukkan iyaye da masu kula da ɗaliban ${config.schoolName} cewa za a iya biyan kuɗin makaranta ta hanyar amfani da bayanan asusun banki da ke ƙasa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CreamBackground),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldDeep)
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "ACCOUNT DETAILS",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccountDetailRow("Account Name:", config.bankAccountName)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Account Number:", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                                Text(
                                    config.bankAccountNumber,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(config.bankAccountNumber))
                                    onMessage("Account number ${config.bankAccountNumber} (${config.bankName}) copied.")
                                },
                                modifier = Modifier.testTag("copy_account_number_btn"),
                                border = BorderStroke(1.dp, EmeraldDeep)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Account Number", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                        AccountDetailRow("Bank Name:", config.bankName)
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GoldLight.copy(alpha = 0.65f)),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "IMPORTANT NOTICE • SEND PAYMENT RECEIPT",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Bayan an kammala biyan kuɗi, ana buƙatar a tura hoton shaidar biyan kuɗi (Payment Receipt) zuwa WhatsApp ta wannan lamba domin tabbatar da an karɓi kuɗin:",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "WhatsApp: ${config.paymentWhatsappNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val waDigits = config.paymentWhatsappNumber.filter { it.isDigit() }
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://wa.me/$waDigits")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    clipboard.setText(AnnotatedString(config.paymentWhatsappNumber))
                                    onMessage("WhatsApp number ${config.paymentWhatsappNumber} copied.")
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("send_whatsapp_receipt_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Send Receipt", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showNoticeFlyer = true },
                            modifier = Modifier.weight(1f).testTag("view_notice_flyer_btn"),
                            border = BorderStroke(1.dp, EmeraldDeep)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Official Notice", maxLines = 1)
                        }
                    }
                    Text(
                        "Allah Ya saka muku da alheri, Ya ninka muku arziki.",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showNoticeFlyer) {
        Dialog(
            onDismissRequest = { showNoticeFlyer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(20.dp),
                color = PureWhite
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${config.schoolName} Payment Notice",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldDeep
                        )
                        IconButton(onClick = { showNoticeFlyer = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close official notice")
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_fees_notice),
                        contentDescription = "DARUL HIKAM01 Official School Fees Payment Notice",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountDetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FeesDashboardScreen(
    viewModel: SchoolViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var selectedBranchId by remember { mutableStateOf(0L) }
    var showGenerateInvoicesDialog by remember { mutableStateOf(false) }
    val filteredPayments = payments.filter { selectedBranchId == 0L || it.branchId == selectedBranchId }
    val filteredStudents = students.filter { selectedBranchId == 0L || it.branchId == selectedBranchId }

    val totalCollected = filteredPayments.sumOf { it.effectiveAmountNgn() }
    val admissionCollected = filteredPayments.filter { it.feeType == FeeType.ADMISSION.name }.sumOf { it.effectiveAmountNgn() }
    val monthlyCollected = filteredPayments.filter { it.feeType == FeeType.MONTHLY.name }.sumOf { it.effectiveAmountNgn() }
    val walimaCollected = filteredPayments.filter { it.feeType == FeeType.WALIMA_SAUKA.name }.sumOf { it.effectiveAmountNgn() }
    val annualCollected = filteredPayments.filter { it.feeType == FeeType.ANNUAL.name }.sumOf { it.effectiveAmountNgn() }
    val khatmulCollected = filteredPayments.filter { it.feeType == FeeType.KHATMUL.name }.sumOf { it.effectiveAmountNgn() }
    val totalArrears = filteredStudents.sumOf { it.arrearsBalanceNgn }
    val unpaidInvoicesCount = invoices.count { it.status == InvoiceStatus.UNPAID.name || it.status == InvoiceStatus.PARTIAL.name }
    val paidInvoicesCount = invoices.count { it.status == InvoiceStatus.PAID.name }

    Scaffold(
        topBar = {
            DarulTopBar(
                title = "School Fees & Finance",
                subtitle = "5 Official Fee Categories (Biya Sau Biyar)",
                onBack = onBack,
                actions = {
                    if (role?.canCollectFees() == true && payments.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val csv = viewModel.exportPaymentsCsv()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "DARUL_HIKAM01_Payments.csv")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export Fee Payments CSV"))
                            },
                            modifier = Modifier.testTag("export_payments_csv_btn")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export Payments CSV")
                        }
                    }
                }
            )
        },
        containerColor = CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IslamicHeroHeader(
                    title = "5-Tier Financial Policy",
                    subtitle = "1. Admission: ${formatNaira(config.admissionFeeNgn)} • 2. Monthly: ${formatNaira(config.monthlyFeeNgn)}\n3. Walima/Sauka (2×/yr): ${formatNaira(config.walimaSaukaFeeNgn)} • 4. Annual: ${formatNaira(config.annualFeeNgn)}\n5. Graduation/Khatmul: ${formatNaira(config.khatmulFeeNgn)}",
                    badgeText = "NGN TREASURY • BIYA SAU BIYAR"
                )
            }
            if (branches.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = selectedBranchId == 0L, onClick = { selectedBranchId = 0L }, label = { Text("All Branches") })
                        }
                        items(branches) { b ->
                            FilterChip(selected = selectedBranchId == b.id, onClick = { selectedBranchId = b.id }, label = { Text(b.name) })
                        }
                    }
                }
            }
            item {
                OfficialFeeScheduleCard(config = config)
            }
            item {
                SchoolFeesPaymentNoticeCard(
                    config = config,
                    onMessage = { viewModel.emitMessage(it) }
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Total Collections", formatNaira(totalCollected), Icons.Default.AccountBalanceWallet, Modifier.weight(1f))
                    MetricCard("Total Arrears", formatNaira(totalArrears), Icons.Default.Warning, Modifier.weight(1f), accentColor = if (totalArrears > 0) DangerRed else SuccessGreen)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Admission Fees", formatNaira(admissionCollected), Icons.Default.PersonAdd, Modifier.weight(1f), accentColor = EmeraldDeep)
                    MetricCard("Monthly Fees", formatNaira(monthlyCollected), Icons.Default.CalendarMonth, Modifier.weight(1f), accentColor = EmeraldMedium)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Walima / Sauka", formatNaira(walimaCollected), Icons.Default.Celebration, Modifier.weight(1f), accentColor = GoldDark)
                    MetricCard("Annual Fees", formatNaira(annualCollected), Icons.Default.EventAvailable, Modifier.weight(1f), accentColor = EmeraldMedium)
                    MetricCard("Khatmul Fees", formatNaira(khatmulCollected), Icons.Default.WorkspacePremium, Modifier.weight(1f), accentColor = GoldDark)
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("fee_invoices_card")
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Student Fee Invoices", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                Text(
                                    "Open: $unpaidInvoicesCount • Paid: $paidInvoicesCount • Total: ${invoices.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            if (role?.canCollectFees() == true) {
                                Button(
                                    onClick = { showGenerateInvoicesDialog = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_generate_invoices_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                ) {
                                    Text("Generate Invoices")
                                }
                            }
                        }
                        if (invoices.isEmpty()) {
                            Text(
                                "No invoices generated yet. Authorized staff can issue Monthly (${formatNaira(config.monthlyFeeNgn)}), Annual (${formatNaira(config.annualFeeNgn)}), or Walima/Sauka invoices for active students.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        } else {
                            invoices.take(6).forEach { inv ->
                                HorizontalDivider(color = BorderWarm.copy(alpha = 0.6f))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("${inv.invoiceNumber} • ${inv.studentName} (${inv.studentCode})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${inv.feeType} (${inv.feePeriodKey}) • Due: ${inv.dueDateLabel} • Balance: ${formatNaira(inv.balanceNgn())}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                    StatusPill(
                                        text = inv.status,
                                        backgroundColor = when (inv.status) {
                                            InvoiceStatus.PAID.name -> EmeraldSoft
                                            InvoiceStatus.PARTIAL.name -> GoldLight
                                            else -> DangerRed.copy(alpha = 0.12f)
                                        },
                                        contentColor = when (inv.status) {
                                            InvoiceStatus.PAID.name -> EmeraldDeep
                                            InvoiceStatus.PARTIAL.name -> GoldDark
                                            else -> DangerRed
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { SectionHeader("Finance Operations") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleCard("Collect School Fees", "Record Admission (₦5k), Monthly (₦1k), Walima/Sauka (₦1k), Annual (₦1k), or Khatmul (₦50k)", Icons.Default.Payments, "nav_fees_collect") {
                        onNavigate(AppRoutes.FEES_COLLECT)
                    }
                    QuickModuleCard("Payment Receipts & History", "View receipts and print official PDF receipts", Icons.Default.ReceiptLong, "nav_receipts") {
                        onNavigate(AppRoutes.PAYMENT_RECEIPTS)
                    }
                    QuickModuleCard("Outstanding Fees & Arrears", "Track & reconcile returning student arrears", Icons.Default.MoneyOff, "nav_arrears") {
                        onNavigate(AppRoutes.FEES_ARREARS)
                    }
                    QuickModuleCard("Payment Corrections & Audit", "Authorized adjustments with full audit trail", Icons.Default.HistoryEdu, "nav_corrections") {
                        onNavigate(AppRoutes.PAYMENT_CORRECTIONS)
                    }
                }
            }
        }
    }

    if (showGenerateInvoicesDialog) {
        var selectedFeeType by remember { mutableStateOf(FeeType.MONTHLY) }
        var periodKey by remember { mutableStateOf(viewModel.todayDate().take(7)) }
        var dueDate by remember { mutableStateOf(viewModel.todayDate()) }
        val khatmulBlocked = selectedFeeType == FeeType.KHATMUL && !config.khatmulFeePolicyApproved

        AlertDialog(
            onDismissRequest = { showGenerateInvoicesDialog = false },
            title = { Text("Generate Student Fee Invoices") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Fee Category", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(FeeType.MONTHLY, FeeType.ANNUAL, FeeType.WALIMA_SAUKA, FeeType.KHATMUL).forEach { ft ->
                            FilterChip(
                                selected = selectedFeeType == ft,
                                onClick = {
                                    selectedFeeType = ft
                                    periodKey = when (ft) {
                                        FeeType.MONTHLY -> viewModel.todayDate().take(7)
                                        FeeType.ANNUAL -> config.academicYear
                                        FeeType.WALIMA_SAUKA -> "${viewModel.todayDate().take(4)}-S1"
                                        FeeType.KHATMUL -> "Khatmul"
                                        else -> viewModel.todayDate().take(7)
                                    }
                                },
                                label = { Text(ft.label) }
                            )
                        }
                    }
                    if (khatmulBlocked) {
                        Text(
                            "Khatmul fee (₦50,000) is disabled until formally approved by an Administrator in General Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }
                    OutlinedTextField(
                        value = periodKey,
                        onValueChange = { periodKey = it },
                        label = { Text("Billing Period (e.g. 2026-12 or 2026/2027)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Invoices are generated only for Active students and automatically prevent duplicate period billing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.generatePeriodInvoices(selectedFeeType, periodKey.trim(), dueDate.trim())
                        showGenerateInvoicesDialog = false
                    },
                    enabled = periodKey.isNotBlank() && !khatmulBlocked,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showGenerateInvoicesDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FeesCollectScreen(
    viewModel: SchoolViewModel,
    onReceiptGenerated: () -> Unit,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    val currentYear = remember { viewModel.todayDate().take(4).ifBlank { "2026" } }
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var feeType by remember { mutableStateOf(FeeType.MONTHLY) }
    var periodKey by remember { mutableStateOf(viewModel.todayDate().take(7)) }
    var amountStr by remember(config, feeType) {
        mutableStateOf(
            when (feeType) {
                FeeType.ADMISSION -> config.admissionFeeNgn.toString()
                FeeType.MONTHLY -> config.monthlyFeeNgn.toString()
                FeeType.WALIMA_SAUKA -> config.walimaSaukaFeeNgn.toString()
                FeeType.ANNUAL -> config.annualFeeNgn.toString()
                FeeType.KHATMUL -> config.khatmulFeeNgn.toString()
                FeeType.ARREARS -> (selectedStudent?.arrearsBalanceNgn ?: 0).toString()
            }
        )
    }

    Scaffold(
        topBar = { DarulTopBar(title = "Fee Collection", subtitle = "5 Official Fee Categories & Arrears", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (role?.canCollectFees() != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Authorized Staff Only", "Only Super Administrators and Administrators can collect fees and issue official receipts.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GoldLight),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Official Transfer Account: ${config.bankName} • ${config.bankAccountNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Account Name: ${config.bankAccountName} • WhatsApp Receipt: ${config.paymentWhatsappNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                }
            }

            if (!isOnline) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.5.dp, DangerRed),
                    modifier = Modifier.fillMaxWidth().testTag("offline_finance_block_banner")
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = DangerRed)
                        Column {
                            Text("Offline Mode — Financial Posting Blocked", style = MaterialTheme.typography.titleSmall, color = DangerRed, fontWeight = FontWeight.Bold)
                            Text("Fee posting and official receipt issuance are strictly online-only to prevent duplicate receipts and ledger conflicts.", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                    }
                }
            }

            if (students.isEmpty()) {
                EmptyStatePanel(Icons.Default.PeopleOutline, "No Students Enrolled", "Enroll a student first before recording fee payments.")
            } else {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Student", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(students, key = { it.id }) { s ->
                                FilterChip(
                                    selected = selectedStudent?.id == s.id,
                                    onClick = {
                                        selectedStudent = s
                                        if (feeType == FeeType.ARREARS) amountStr = s.arrearsBalanceNgn.toString()
                                    },
                                    label = { Text("${s.studentCode} (${s.fullName})") }
                                )
                            }
                        }

                        Text("Fee Category (Biya Sau Biyar)", style = MaterialTheme.typography.labelLarge)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FeeType.entries.forEach { ft ->
                                FilterChip(
                                    selected = feeType == ft,
                                    onClick = {
                                        feeType = ft
                                        periodKey = when (ft) {
                                            FeeType.ADMISSION -> "Admission"
                                            FeeType.MONTHLY -> viewModel.todayDate().take(7)
                                            FeeType.WALIMA_SAUKA -> "$currentYear-S1"
                                            FeeType.ANNUAL -> config.academicYear
                                            FeeType.KHATMUL -> "Khatmul"
                                            FeeType.ARREARS -> "Arrears"
                                        }
                                        amountStr = when (ft) {
                                            FeeType.ADMISSION -> config.admissionFeeNgn.toString()
                                            FeeType.MONTHLY -> config.monthlyFeeNgn.toString()
                                            FeeType.WALIMA_SAUKA -> config.walimaSaukaFeeNgn.toString()
                                            FeeType.ANNUAL -> config.annualFeeNgn.toString()
                                            FeeType.KHATMUL -> config.khatmulFeeNgn.toString()
                                            FeeType.ARREARS -> (selectedStudent?.arrearsBalanceNgn ?: 0).toString()
                                        }
                                    },
                                    label = { Text(ft.label) }
                                )
                            }
                        }

                        Text(
                            "${feeType.hausaLabel} • ${feeType.frequencyLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMedium
                        )

                        if (feeType == FeeType.WALIMA_SAUKA) {
                            Text("Select Walima / Sauka Session (2× per year)", style = MaterialTheme.typography.labelMedium, color = GoldDark)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = periodKey == "$currentYear-S1",
                                    onClick = { periodKey = "$currentYear-S1" },
                                    label = { Text("1st Sauka ($currentYear-S1)") }
                                )
                                FilterChip(
                                    selected = periodKey == "$currentYear-S2",
                                    onClick = { periodKey = "$currentYear-S2" },
                                    label = { Text("2nd Sauka ($currentYear-S2)") }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = periodKey,
                            onValueChange = { periodKey = it },
                            label = { Text("Fee Period (e.g. Admission, 2026-12, 2026-S1, 2026/2027)") },
                            supportingText = { Text("Duplicate payments for the same period are automatically blocked.") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it.filter(Char::isDigit) },
                            label = { Text("Amount (₦)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        if (feeType == FeeType.KHATMUL && !config.khatmulFeePolicyApproved) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = GoldLight),
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.fillMaxWidth().testTag("khatmul_disabled_banner")
                            ) {
                                Text(
                                    text = "Policy Under Review: Proposed Khatmul fee (${formatNaira(config.khatmulFeeNgn)}) is disabled by default until formally approved by an Administrator in General Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val canPostPayment = isOnline && (feeType != FeeType.KHATMUL || config.khatmulFeePolicyApproved)
                        Button(
                            onClick = {
                                val st = selectedStudent ?: return@Button
                                val amt = amountStr.toIntOrNull() ?: 0
                                viewModel.collectPayment(st, feeType, periodKey, amt) {
                                    onReceiptGenerated()
                                }
                            },
                            enabled = canPostPayment,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("record_payment_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                        ) {
                            Text(
                                when {
                                    !isOnline -> "Reconnect Online to Record Payment"
                                    feeType == FeeType.KHATMUL && !config.khatmulFeePolicyApproved -> "Khatmul Fee Under Policy Review (Disabled)"
                                    else -> "Record Payment & Generate Receipt"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeesArrearsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }

    Scaffold(
        topBar = { DarulTopBar(title = "Outstanding Fees & Arrears", subtitle = "Returning Student Balances", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (role?.canCollectFees() != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Authorized Staff Only", "Arrears reconciliation is restricted to administrators.")
            }
            return@Scaffold
        }

        if (students.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.MoneyOff, "No Student Financial Records", "Returning students with outstanding balances will appear here.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(students.sortedByDescending { it.arrearsBalanceNgn }, key = { it.id }) { s ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${s.studentCode} • ${s.fullName}", style = MaterialTheme.typography.titleMedium)
                                Text("${s.learningLevelName} • ${s.branchName}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(
                                    text = formatNaira(s.arrearsBalanceNgn),
                                    backgroundColor = if (s.arrearsBalanceNgn > 0) DangerRed.copy(alpha = 0.12f) else EmeraldSoft,
                                    contentColor = if (s.arrearsBalanceNgn > 0) DangerRed else EmeraldDeep
                                )
                                TextButton(onClick = { editingStudent = s }) {
                                    Text("Reconcile")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingStudent?.let { st ->
        var amount by remember(st.id) { mutableStateOf(st.arrearsBalanceNgn.toString()) }
        var reason by remember { mutableStateOf("Reconciled returning student balance") }

        AlertDialog(
            onDismissRequest = { editingStudent = null },
            title = { Text("Update Arrears: ${st.studentCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Outstanding Balance (₦)") })
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Audit Reason") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateArrears(st, amount.toIntOrNull() ?: 0, reason)
                        editingStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { editingStudent = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PaymentReceiptsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    val visiblePayments = when (role) {
        UserRole.SUPER_ADMIN, UserRole.ADMIN, UserRole.ACCOUNTANT -> payments
        UserRole.PARENT, UserRole.GUARDIAN, UserRole.STUDENT -> {
            val codes = activeUser?.linkedStudentCodesCsv?.split(",")?.map { it.trim().uppercase() }?.toSet() ?: emptySet()
            payments.filter { it.studentCode.uppercase() in codes }
        }
        else -> emptyList()
    }

    Scaffold(
        topBar = { DarulTopBar(title = "Payment Receipts", subtitle = "Official Printable Receipts", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (visiblePayments.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.ReceiptLong, "No Payment Receipts", "Real payment receipts generated upon fee collection will appear here. No fake records are shown.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visiblePayments, key = { it.id }) { p ->
                    val feeTypeObj = enumValues<FeeType>().firstOrNull { it.name == p.feeType }
                    val feeLabel = feeTypeObj?.let { "${it.label} (${it.hausaLabel})" } ?: p.feeType
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(p.receiptNumber, style = MaterialTheme.typography.titleMedium, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                StatusPill(formatNaira(p.effectiveAmountNgn()), GoldLight, GoldDark)
                            }
                            Text("${p.studentName} (${p.studentCode})", style = MaterialTheme.typography.titleSmall)
                            Text("$feeLabel • Period: ${p.feePeriodKey}", style = MaterialTheme.typography.bodyMedium, color = EmeraldMedium)
                            Text("Date: ${p.paymentDateLabel} • Session: ${p.academicYear}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            Text("Receiving Officer: ${p.receivingOfficer}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            if (p.isCorrected) {
                                Text(
                                    "Immutable Original: ${formatNaira(p.amountNgn)} → Net Adjusted: ${formatNaira(p.effectiveAmountNgn())} • ${p.correctionSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                            Button(
                                onClick = {
                                    PrintHelper.printHtmlDocument(
                                        context,
                                        p.receiptNumber,
                                        """
                                        <html><body style="font-family:sans-serif;padding:28px;border:3px solid #123d2b">
                                        <h1 style="color:#123d2b;margin-bottom:2px">${config.schoolName}</h1>
                                        <p style="color:#8c6d23;margin-top:0">${config.organizationName}</p>
                                        <hr style="border:1px solid #c9a44c"/>
                                        <h2>OFFICIAL PAYMENT RECEIPT</h2>
                                        <p><strong>Receipt No:</strong> ${p.receiptNumber}</p>
                                        <p><strong>Student Name:</strong> ${p.studentName}</p>
                                        <p><strong>Permanent Student ID:</strong> ${p.studentCode}</p>
                                        <p><strong>Payment Type:</strong> $feeLabel (${p.feePeriodKey})</p>
                                        <p><strong>Original Posted Amount:</strong> ${formatNaira(p.amountNgn)}</p>
                                        ${if (p.isCorrected) "<p><strong>Net Adjusted Amount:</strong> ${formatNaira(p.effectiveAmountNgn())} (${p.correctionSummary})</p>" else ""}
                                        <p><strong>Academic Year:</strong> ${p.academicYear}</p>
                                        <p><strong>Payment Date:</strong> ${p.paymentDateLabel}</p>
                                        <p><strong>Receiving Officer:</strong> ${p.receivingOfficer}</p>
                                        <hr style="border:1px solid #e2dac6"/>
                                        <p style="font-size:12px;color:#5d6b62">Official School Bank: ${config.bankName} • ${config.bankAccountNumber} (${config.bankAccountName})<br/>
                                        WhatsApp Receipt Verification: ${config.paymentWhatsappNumber}</p>
                                        </body></html>
                                        """.trimIndent()
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Print / Save PDF Receipt")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentCorrectionsScreen(
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val corrections by viewModel.feeCorrections.collectAsStateWithLifecycle()
    val role = activeUser?.let { r -> enumValues<UserRole>().firstOrNull { it.name == r.role } }

    var targetPayment by remember { mutableStateOf<FeePaymentEntity?>(null) }

    Scaffold(
        topBar = { DarulTopBar(title = "Payment Corrections", subtitle = "Immutable Financial Audit Trail", onBack = onBack) },
        containerColor = CreamBackground
    ) { padding ->
        if (role?.canCorrectPayments() != true) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(Icons.Default.Lock, "Authorized Administrators Only", "Payment corrections and refunds require administrator authorization.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = GoldLight), border = BorderStroke(1.dp, GoldAccent)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Zero-Deletion Audit Policy", style = MaterialTheme.typography.titleMedium, color = EmeraldDeep)
                        Text("Transactions are never silently deleted or overwritten. Every correction documents original amount, corrected amount, reason, and authorizing officer.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (payments.isNotEmpty()) {
                item { SectionHeader("Select Receipt to Correct / Refund") }
                items(payments, key = { it.id }) { p ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${p.receiptNumber} • ${p.studentCode}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (p.isCorrected) {
                                        "Original: ${formatNaira(p.amountNgn)} → Net: ${formatNaira(p.effectiveAmountNgn())} (${p.feePeriodKey})"
                                    } else {
                                        "${formatNaira(p.amountNgn)} (${p.feePeriodKey})"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                            }
                            OutlinedButton(onClick = { targetPayment = p }) { Text("Adjust") }
                        }
                    }
                }
            }
            if (corrections.isNotEmpty()) {
                item { SectionHeader("Correction Audit Log") }
                items(corrections, key = { it.id }) { c ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderWarm)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${c.receiptNumber} (${c.studentCode})", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                                StatusPill(c.adjustmentType, GoldLight, GoldDark)
                            }
                            Text("Before: ${formatNaira(c.originalAmountNgn)} → After: ${formatNaira(c.correctedAmountNgn)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Reason: ${c.reason}", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                            Text(
                                "Requested by: ${c.requestedBy.ifBlank { c.authorizedBy }} • Authorized by: ${c.authorizedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }
    }

    targetPayment?.let { p ->
        var adjustmentType by remember(p.id) { mutableStateOf("ADJUSTMENT") }
        var newAmt by remember(p.id) { mutableStateOf(p.effectiveAmountNgn().toString()) }
        var requestedBy by remember(p.id) { mutableStateOf(activeUser?.fullName ?: "") }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { targetPayment = null },
            title = { Text("Immutable Ledger Entry: ${p.receiptNumber}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Original Posted Amount: ${formatNaira(p.amountNgn)} (never overwritten)\nCurrent Net Effective Amount: ${formatNaira(p.effectiveAmountNgn())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                    Text("Adjustment Type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ADJUSTMENT", "REVERSAL", "REFUND").forEach { type ->
                            FilterChip(
                                selected = adjustmentType == type,
                                onClick = {
                                    adjustmentType = type
                                    if (type == "REVERSAL" || type == "REFUND") {
                                        newAmt = "0"
                                    }
                                },
                                label = { Text(type) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newAmt,
                        onValueChange = { newAmt = it.filter(Char::isDigit) },
                        label = { Text("New Net Effective Amount (₦, 0 for full reversal/refund)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requestedBy,
                        onValueChange = { requestedBy = it },
                        label = { Text("Requested By") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Documented Reason *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.correctPayment(
                            payment = p,
                            correctedAmount = newAmt.toIntOrNull() ?: 0,
                            reason = reason.trim(),
                            adjustmentType = adjustmentType,
                            requestedBy = requestedBy.trim()
                        )
                        targetPayment = null
                    },
                    enabled = reason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                ) { Text("Record $adjustmentType") }
            },
            dismissButton = { TextButton(onClick = { targetPayment = null }) { Text("Cancel") } }
        )
    }
}
