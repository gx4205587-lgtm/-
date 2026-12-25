package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CropIrrigationType
import com.example.data.NisabStandard
import com.example.data.SadaqahEntryEntity
import com.example.data.ZakatCalculatorEngine
import com.example.data.ZakatInput
import com.example.data.ZakatRecordEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZakatCalculatorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val zakatRecords by viewModel.encyclopedia.zakatRecords.collectAsStateWithLifecycle()
    val sadaqahEntries by viewModel.encyclopedia.sadaqahEntries.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) }
    var nisabStandard by remember { mutableStateOf(NisabStandard.GOLD_85G) }
    var currencyCode by remember { mutableStateOf("SAR") }
    var goldPriceText by remember { mutableStateOf("310") }
    var silverPriceText by remember { mutableStateOf("3.8") }
    var cashText by remember { mutableStateOf("") }
    var gold24kText by remember { mutableStateOf("") }
    var gold21kText by remember { mutableStateOf("") }
    var gold18kText by remember { mutableStateOf("") }
    var silverGramsText by remember { mutableStateOf("") }
    var tradeGoodsText by remember { mutableStateOf("") }
    var stocksText by remember { mutableStateOf("") }
    var debtsText by remember { mutableStateOf("") }
    var cropsKgText by remember { mutableStateOf("") }
    var irrigation by remember { mutableStateOf(CropIrrigationType.RAIN_FED) }
    var showAddSadaqahDialog by remember { mutableStateOf(false) }

    val zakatInput = remember(
        nisabStandard, goldPriceText, silverPriceText, cashText,
        gold24kText, gold21kText, gold18kText, silverGramsText, tradeGoodsText,
        stocksText, debtsText, cropsKgText, irrigation
    ) {
        ZakatInput(
            nisabStandard = nisabStandard,
            goldPricePerGram24k = goldPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            silverPricePerGram = silverPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            cashAndBank = cashText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            gold24kGrams = gold24kText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            gold21kGrams = gold21kText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            gold18kGrams = gold18kText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            silverGrams = silverGramsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            tradeGoodsValue = tradeGoodsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            investmentsAndStocks = stocksText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            shortTermDebts = debtsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            cropHarvestKg = cropsKgText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            cropIrrigation = irrigation
        )
    }
    val zakatResult = remember(zakatInput) { ZakatCalculatorEngine.calculate(zakatInput) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "حاسبة الزكاة وسجل الصدقات" else "Zakat Calculator & Sadaqah",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "نصاب الذهب (٨٥غ) أو الفضة (٥٩٥غ) • 2.5% • العُشر"
                            else "Gold 85g / Silver 595g Nisab • 2.5% • Crops Ushr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("zakat_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Filled.Calculate, null, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (isAr) "حاسبة الزكاة" else "Calculator", maxLines = 1) },
                    modifier = Modifier.testTag("zakat_tab_calc")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Filled.VolunteerActivism, null, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (isAr) "السجل والصدقات" else "Ledger & Sadaqah", maxLines = 1) },
                    modifier = Modifier.testTag("zakat_tab_ledger")
                )
            }

            if (activeTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (zakatResult.meetsWealthNisab) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("zakat_result_card")
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (zakatResult.meetsWealthNisab) {
                                        if (isAr) "الزكاة الواجبة: ${"%,.2f".format(Locale.US, zakatResult.wealthZakatDue)} $currencyCode"
                                        else "Zakat Due: ${"%,.2f".format(Locale.US, zakatResult.wealthZakatDue)} $currencyCode"
                                    } else {
                                        if (isAr) "لم يبلغ صافي المال النصاب الشرعي بعد"
                                        else "Net zakatable wealth is below Nisab"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isAr)
                                        "قيمة النصاب: ${"%,.2f".format(Locale.US, zakatResult.nisabThresholdValue)} $currencyCode • صافي المال: ${"%,.2f".format(Locale.US, zakatResult.netZakatableWealth)} $currencyCode"
                                    else "Nisab: ${"%,.2f".format(Locale.US, zakatResult.nisabThresholdValue)} $currencyCode • Net: ${"%,.2f".format(Locale.US, zakatResult.netZakatableWealth)} $currencyCode",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (zakatResult.cropZakatKg > 0.0) {
                                    Text(
                                        text = if (isAr) "زكاة الزروع والثمار: ${"%.2f".format(Locale.US, zakatResult.cropZakatKg)} كجم (${if (irrigation == CropIrrigationType.RAIN_FED) "١٠٪" else "٥٪"})"
                                        else "Crops Zakat: ${"%.2f".format(Locale.US, zakatResult.cropZakatKg)} kg",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    enabled = zakatResult.netZakatableWealth > 0.0 || zakatResult.cropZakatKg > 0.0,
                                    onClick = {
                                        viewModel.encyclopedia.saveZakatRecord(
                                            ZakatRecordEntity(
                                                id = "zk_${System.currentTimeMillis()}",
                                                nisabStandard = if (nisabStandard == NisabStandard.GOLD_85G) "gold_85g" else "silver_595g",
                                                nisabThreshold = zakatResult.nisabThresholdValue,
                                                netWealth = zakatResult.netZakatableWealth,
                                                zakatDue = zakatResult.wealthZakatDue,
                                                currencyCode = currencyCode,
                                                summaryNote = if (zakatResult.cropZakatKg > 0) "زروع: ${"%.1f".format(Locale.US, zakatResult.cropZakatKg)} كجم" else "زكاة المال السنوية"
                                            )
                                        )
                                        viewModel.showToast(if (isAr) "تم حفظ الحساب في سجل الزكاة" else "Saved to Zakat ledger")
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("zakat_save_record_btn")
                                ) {
                                    Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "حفظ في سجل الزكاة" else "Save to Ledger")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            if (isAr) "معيار النصاب والعملة" else "Nisab Standard & Currency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = nisabStandard == NisabStandard.GOLD_85G,
                                onClick = { nisabStandard = NisabStandard.GOLD_85G },
                                label = { Text(if (isAr) NisabStandard.GOLD_85G.labelAr else NisabStandard.GOLD_85G.labelEn) },
                                modifier = Modifier.testTag("zakat_nisab_gold")
                            )
                            FilterChip(
                                selected = nisabStandard == NisabStandard.SILVER_595G,
                                onClick = { nisabStandard = NisabStandard.SILVER_595G },
                                label = { Text(if (isAr) NisabStandard.SILVER_595G.labelAr else NisabStandard.SILVER_595G.labelEn) },
                                modifier = Modifier.testTag("zakat_nisab_silver")
                            )
                            listOf("SAR", "YER", "USD", "AED", "EGP").forEach { c ->
                                FilterChip(
                                    selected = currencyCode == c,
                                    onClick = { currencyCode = c },
                                    label = { Text(c) }
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(
                                value = goldPriceText,
                                onValueChange = { goldPriceText = it },
                                label = if (isAr) "سعر جرام الذهب 24" else "Gold 24K / gram",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_gold_price_input"
                            )
                            DecimalField(
                                value = silverPriceText,
                                onValueChange = { silverPriceText = it },
                                label = if (isAr) "سعر جرام الفضة" else "Silver / gram",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_silver_price_input"
                            )
                        }
                    }

                    item {
                        DecimalField(
                            value = cashText,
                            onValueChange = { cashText = it },
                            label = if (isAr) "النقد والأرصدة البنكية المدخرة" else "Cash & Bank Balances",
                            modifier = Modifier.fillMaxWidth(),
                            tag = "zakat_cash_input"
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(
                                value = gold24kText,
                                onValueChange = { gold24kText = it },
                                label = if (isAr) "ذهب 24 (غ)" else "Gold 24K (g)",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_gold24_input"
                            )
                            DecimalField(
                                value = gold21kText,
                                onValueChange = { gold21kText = it },
                                label = if (isAr) "ذهب 21 (غ)" else "Gold 21K (g)",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_gold21_input"
                            )
                            DecimalField(
                                value = gold18kText,
                                onValueChange = { gold18kText = it },
                                label = if (isAr) "ذهب 18 (غ)" else "Gold 18K (g)",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_gold18_input"
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(
                                value = silverGramsText,
                                onValueChange = { silverGramsText = it },
                                label = if (isAr) "فضة (جرام)" else "Silver (g)",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_silver_grams_input"
                            )
                            DecimalField(
                                value = tradeGoodsText,
                                onValueChange = { tradeGoodsText = it },
                                label = if (isAr) "عروض التجارة" else "Trade Inventory",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_trade_input"
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(
                                value = stocksText,
                                onValueChange = { stocksText = it },
                                label = if (isAr) "الأسهم والاستثمارات" else "Stocks / Investments",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_stocks_input"
                            )
                            DecimalField(
                                value = debtsText,
                                onValueChange = { debtsText = it },
                                label = if (isAr) "الديون الحالة (تُخصم)" else "Short-term Debts",
                                modifier = Modifier.weight(1f),
                                tag = "zakat_debts_input"
                            )
                        }
                    }

                    item {
                        Text(
                            if (isAr) "زكاة الزروع والثمار (نصاب ٦٥٣ كجم)" else "Agricultural Crops Zakat (653 kg Nisab)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        DecimalField(
                            value = cropsKgText,
                            onValueChange = { cropsKgText = it },
                            label = if (isAr) "وزن المحصول بالكيلوجرام" else "Harvest Weight (kg)",
                            modifier = Modifier.fillMaxWidth(),
                            tag = "zakat_crops_input"
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CropIrrigationType.entries.forEach { t ->
                                FilterChip(
                                    selected = irrigation == t,
                                    onClick = { irrigation = t },
                                    label = { Text(if (isAr) t.labelAr else t.labelEn) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isAr) "سجل الصدقات (${sadaqahEntries.size})" else "Sadaqah Entries (${sadaqahEntries.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { showAddSadaqahDialog = true },
                                modifier = Modifier.testTag("sadaqah_add_btn")
                            ) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تسجيل صدقة" else "Log Sadaqah")
                            }
                        }
                    }

                    if (sadaqahEntries.isEmpty()) {
                        item {
                            Text(
                                if (isAr) "لم تسجل صدقات بعد — يمحو الله الصدقة ويربيها لصاحبها."
                                else "No Sadaqah logged yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(sadaqahEntries, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${"%,.2f".format(Locale.US, item.amount)} ${item.currencyCode} • ${item.category}", fontWeight = FontWeight.Bold)
                                        if (item.note.isNotBlank()) {
                                            Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(dateFormat.format(Date(item.createdAtMs)), style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { viewModel.encyclopedia.deleteSadaqahEntry(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.cancelBtn, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isAr) "سجل حسابات الزكاة (${zakatRecords.size})" else "Saved Zakat Records (${zakatRecords.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(zakatRecords, key = { it.id }) { rec ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (rec.isPaid) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${"%,.2f".format(Locale.US, rec.zakatDue)} ${rec.currencyCode}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "${rec.summaryNote} • ${dateFormat.format(Date(rec.createdAtMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    OutlinedButton(
                                        onClick = { viewModel.encyclopedia.toggleZakatPaid(rec) }
                                    ) {
                                        if (rec.isPaid) {
                                            Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            if (rec.isPaid) (if (isAr) "مُخرجة ✓" else "Paid ✓")
                                            else (if (isAr) "تأكيد الدفع" else "Mark Paid")
                                        )
                                    }
                                    IconButton(onClick = { viewModel.encyclopedia.deleteZakatRecord(rec.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.cancelBtn, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSadaqahDialog) {
        var amount by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(if (isAr) "صدقة جارية / إطعام" else "Charity") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddSadaqahDialog = false },
            title = { Text(if (isAr) "تسجيل صدقة جديدة" else "Log New Sadaqah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = if (isAr) "المبلغ ($currencyCode)*" else "Amount ($currencyCode)*",
                        modifier = Modifier.fillMaxWidth(),
                        tag = "sadaqah_amount_input"
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(if (isAr) "الباب / التصنيف" else "Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isAr) "ملاحظة اختيارية" else "Note") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                    onClick = {
                        viewModel.encyclopedia.saveSadaqahEntry(
                            SadaqahEntryEntity(
                                id = "sdq_${System.currentTimeMillis()}",
                                amount = amount.toDoubleOrNull() ?: 0.0,
                                currencyCode = currencyCode,
                                category = category.trim().ifBlank { "صدقة" },
                                note = note.trim()
                            )
                        )
                        showAddSadaqahDialog = false
                        viewModel.showToast(if (isAr) "تقبل الله صدقتك" else "Sadaqah logged")
                    },
                    modifier = Modifier.testTag("sadaqah_confirm_btn")
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSadaqahDialog = false }) { Text(strings.closeBtn) }
            }
        )
    }
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { txt -> onValueChange(txt.filter { it.isDigit() || it == '.' }) },
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier.testTag(tag)
    )
}
