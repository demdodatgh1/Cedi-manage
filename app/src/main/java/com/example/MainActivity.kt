package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Subway
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BudgetDatabase
import com.example.data.BudgetItem
import com.example.data.BudgetRepository
import com.example.ui.BudgetUiState
import com.example.ui.BudgetViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = BudgetDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = BudgetRepository(database.budgetDao())
        val viewModelFactory = BudgetViewModel.Factory(repository)

        setContent {
            MyApplicationTheme {
                val budgetViewModel: BudgetViewModel = viewModel(factory = viewModelFactory)
                MainBudgetScreen(viewModel = budgetViewModel)
            }
        }
    }
}

@Composable
fun MainBudgetScreen(viewModel: BudgetViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(0) }
    
    // Dialog control states
    var showConfigDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var defaultCategoryForAdd by remember { mutableStateOf("Savings") }
    var editingItem by remember { mutableStateOf<BudgetItem?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        floatingActionButton = {
            if (selectedTab > 0) {
                FloatingActionButton(
                    onClick = {
                        defaultCategoryForAdd = when (selectedTab) {
                            1 -> "Savings"
                            2 -> "Debit"
                            3 -> "TT_Trosky"
                            else -> "Savings"
                        }
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_item_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Budget Item")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            // Header Banner
            BudgetHeader(
                uiState = uiState,
                onEditConfigClick = { showConfigDialog = true }
            )

            // Budget Tab Layout
            val tabs = listOf("Overview", "30% S&I", "20% Bills & Subs", "50% Regular")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    val tagStr = when (index) {
                        0 -> "tab_overview"
                        1 -> "tab_si"
                        2 -> "tab_debits"
                        3 -> "tab_regular"
                        else -> "tab_unknown"
                    }
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier.testTag(tagStr)
                    )
                }
            }

            // Central content pane based on selected tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (selectedTab) {
                    0 -> OverviewPane(uiState = uiState)
                    1 -> SavingsInvestmentPane(
                        uiState = uiState,
                        onTogglePaid = { viewModel.toggleItemPaid(it) },
                        onDeleteItem = { viewModel.deleteItem(it) },
                        onEditItem = { editingItem = it }
                    )
                    2 -> DebitsSubscriptionsPane(
                        uiState = uiState,
                        onTogglePaid = { viewModel.toggleItemPaid(it) },
                        onDeleteItem = { viewModel.deleteItem(it) },
                        onEditItem = { editingItem = it }
                    )
                    3 -> RegularSpendPane(
                        uiState = uiState,
                        onQuickTapped = { category, name, amount ->
                            viewModel.insertItem(category, name, amount, true, "1-tap log")
                        },
                        onTogglePaid = { viewModel.toggleItemPaid(it) },
                        onDeleteItem = { viewModel.deleteItem(it) },
                        onEditItem = { editingItem = it }
                    )
                }
            }
        }
    }

    // Config Modification Dialog
    if (showConfigDialog) {
        ConfigDialog(
            config = uiState.config,
            onDismiss = { showConfigDialog = false },
            onSave = { updatedConfig ->
                viewModel.updateIncome(updatedConfig.totalIncome)
                viewModel.updateMonth(updatedConfig.monthName)
                viewModel.updateCurrency(updatedConfig.currencySymbol)
                showConfigDialog = false
            }
        )
    }

    // Add New Budget Item Dialog
    if (showAddDialog) {
        AddItemDialog(
            initialCategory = defaultCategoryForAdd,
            itemToEdit = null,
            onDismiss = { showAddDialog = false },
            onSave = { category, name, amount, isPaid, detail, date ->
                viewModel.insertItem(category, name, amount, isPaid, detail, date)
                showAddDialog = false
            }
        )
    }

    // Edit Existing Budget Item Dialog
    if (editingItem != null) {
        AddItemDialog(
            initialCategory = editingItem!!.category,
            itemToEdit = editingItem,
            onDismiss = { editingItem = null },
            onSave = { category, name, amount, isPaid, detail, date ->
                viewModel.updateItem(editingItem!!.copy(
                    category = category,
                    name = name,
                    amount = amount,
                    isPaid = isPaid,
                    detail = detail,
                    date = date
                ))
                editingItem = null
            }
        )
    }
}

@Composable
fun BudgetHeader(
    uiState: BudgetUiState,
    onEditConfigClick: () -> Unit
) {
    val symbol = uiState.config.currencySymbol
    val incomeFormatted = String.format("%,.2f", uiState.income)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "${uiState.config.monthName} Income Base",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$symbol ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = incomeFormatted,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onEditConfigClick,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        CircleShape
                    )
                    .testTag("edit_config_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Config",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun OverviewPane(
    uiState: BudgetUiState
) {
    val symbol = uiState.config.currencySymbol

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            // Multi-Arc Concentric Budget Wheels
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "50 | 30 | 20 Allocation Gauge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(170.dp)
                    ) {
                        BudgetGaugesDraw(uiState = uiState)
                        
                        // Centered Overall Spending Summary
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val totalSpentPaid = uiState.totalTrosky + uiState.totalUber + uiState.totalFoodSpent + uiState.totalMiscSpent + uiState.totalS_ISpentActual + uiState.totalDebitsSubsSpentActual
                            Text(
                                text = "Paid/Spent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = String.format("%s%,.0f", symbol, totalSpentPaid),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Legend for Arc Rings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        LegendItem(name = "50% Regular", color = MaterialTheme.colorScheme.tertiary)
                        LegendItem(name = "30% S&I", color = MaterialTheme.colorScheme.secondary)
                        LegendItem(name = "20% Bills/Subs", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            // Smart Financial Insights Cards
            SmartBudgetInsights(uiState = uiState)
        }

        item {
            // General Rule Breakdown Panel
            Text(
                text = "Budget Category Allocation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
            )
        }

        item {
            AllocSummaryItem(
                title = "Regular Core Needs (50% Cap)",
                subtitle = "Trosky/Uber commute, groceries, food run, misc",
                recommended = uiState.ruleRegularPlanned,
                actual = uiState.totalRegularSpent,
                color = MaterialTheme.colorScheme.tertiary,
                symbol = symbol
            )
        }

        item {
            AllocSummaryItem(
                title = "Savings & Investment (30% Cap)",
                subtitle = "SC savings, SG bills, PruLife protection",
                recommended = uiState.ruleSIPlanned,
                actual = uiState.totalS_IPlannedActual,
                color = MaterialTheme.colorScheme.secondary,
                symbol = symbol
            )
        }

        item {
            AllocSummaryItem(
                title = "Fixed Bills & Subscriptions (20% Cap)",
                subtitle = "Rent, Fido, MTN Data, Momo, AI suites",
                recommended = uiState.ruleDebitsSubsPlanned,
                actual = uiState.totalDebitsSubsPlannedActual,
                color = MaterialTheme.colorScheme.primary,
                symbol = symbol,
                isDebitsSection = true
            )
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun BudgetGaugesDraw(uiState: BudgetUiState) {
    val regularPercent = if (uiState.ruleRegularPlanned > 0) (uiState.totalRegularSpent / uiState.ruleRegularPlanned).toFloat().coerceIn(0f, 1f) else 0f
    val siPercent = if (uiState.ruleSIPlanned > 0) (uiState.totalS_ISpentActual / uiState.ruleSIPlanned).toFloat().coerceIn(0f, 1f) else 0f
    val debitsPercent = if (uiState.ruleDebitsSubsPlanned > 0) (uiState.totalDebitsSubsSpentActual / uiState.ruleDebitsSubsPlanned).toFloat().coerceIn(0f, 1f) else 0f

    val strokeColorRegular = MaterialTheme.colorScheme.tertiary
    val strokeColorSI = MaterialTheme.colorScheme.secondary
    val strokeColorDebits = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val strokeWidthPx = 10.dp.toPx()

        // Outer Ring
        val outerRadius = (size.minDimension - strokeWidthPx) / 2f
        val outerSize = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f)
        val outerTopLeft = androidx.compose.ui.geometry.Offset(centerX - outerRadius, centerY - outerRadius)
        
        drawArc(
            color = strokeColorRegular.copy(alpha = 0.15f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = outerSize,
            topLeft = outerTopLeft
        )
        drawArc(
            color = strokeColorRegular,
            startAngle = -90f,
            sweepAngle = 360f * regularPercent,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = outerSize,
            topLeft = outerTopLeft
        )

        // Middle Ring
        val middleRadius = outerRadius - 16.dp.toPx()
        val middleSize = androidx.compose.ui.geometry.Size(middleRadius * 2f, middleRadius * 2f)
        val middleTopLeft = androidx.compose.ui.geometry.Offset(centerX - middleRadius, centerY - middleRadius)

        drawArc(
            color = strokeColorSI.copy(alpha = 0.15f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = middleSize,
            topLeft = middleTopLeft
        )
        drawArc(
            color = strokeColorSI,
            startAngle = -90f,
            sweepAngle = 360f * siPercent,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = middleSize,
            topLeft = middleTopLeft
        )

        // Inner Ring
        val innerRadius = middleRadius - 16.dp.toPx()
        val innerSize = androidx.compose.ui.geometry.Size(innerRadius * 2f, innerRadius * 2f)
        val innerTopLeft = androidx.compose.ui.geometry.Offset(centerX - innerRadius, centerY - innerRadius)

        drawArc(
            color = strokeColorDebits.copy(alpha = 0.15f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = innerSize,
            topLeft = innerTopLeft
        )
        drawArc(
            color = strokeColorDebits,
            startAngle = -90f,
            sweepAngle = 360f * debitsPercent,
            useCenter = false,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            size = innerSize,
            topLeft = innerTopLeft
        )
    }
}

@Composable
fun LegendItem(name: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun SmartBudgetInsights(uiState: BudgetUiState) {
    val diagnostics = remember(uiState) { mutableListOf<String>() }

    val fixedCostsOverage = uiState.totalDebitsSubsPlannedActual - uiState.ruleDebitsSubsPlanned
    val regularOverage = uiState.totalRegularSpent - uiState.ruleRegularPlanned

    if (fixedCostsOverage > 0) {
        diagnostics.add("Fixed Bills/Subs exceed the 20% target by GHS ${String.format("%.0f", fixedCostsOverage)}. OpenArtAI and Meshy AI subscriptions are pushing your premium overhead.")
    }
    if (regularOverage > 0) {
        diagnostics.add("Core Regular Spent is over target by GHS ${String.format("%.0f", regularOverage)}. Daily events like Soho Jazz Club (GHS 1084) and Melcom market runs (GHS 800) are high-impact items.")
    }
    if (uiState.totalTrosky > 0 && uiState.totalUber > uiState.totalTrosky) {
        diagnostics.add("Your Uber spending is GHS ${String.format("%.2f", uiState.totalUber)} while Trosky is GHS ${String.format("%.2f", uiState.totalTrosky)}. Logging standard Trosky commutes can optimize transit cost significantly.")
    }
    if (diagnostics.isEmpty()) {
        diagnostics.add("Splendid! All budget parameters are running safely inside the green-tier zones of the 50 | 30 | 20 configuration.")
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Stars,
                contentDescription = "Insights",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "New-Age Budget Coaching",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        diagnostics.forEach { tip ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Tip",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tip,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AllocSummaryItem(
    title: String,
    subtitle: String,
    recommended: Double,
    actual: Double,
    color: Color,
    symbol: String,
    isDebitsSection: Boolean = false
) {
    val overBudget = actual > recommended
    val deltaPercent = if (recommended > 0) (actual / recommended).toFloat() else 0f
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$symbol " + String.format("%,.0f", actual),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cap: $symbol" + String.format("%,.0f", recommended),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { deltaPercent.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (overBudget) MaterialTheme.colorScheme.error else color,
                trackColor = color.copy(alpha = 0.15f)
            )

            if (overBudget) {
                val difference = actual - recommended
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Alert",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDebitsSection && title.contains("Bills")) {
                            "Total $symbol" + String.format("%,.2f", actual) + " ($symbol" + String.format("%,.0f", -difference) + " Over limit)"
                        } else {
                            "Over budget limit by $symbol" + String.format("%,.2f", difference)
                        },
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SavingsInvestmentPane(
    uiState: BudgetUiState,
    onTogglePaid: (BudgetItem) -> Unit,
    onDeleteItem: (BudgetItem) -> Unit,
    onEditItem: (BudgetItem) -> Unit
) {
    val symbol = uiState.config.currencySymbol
    val combinedList = uiState.savingsList + uiState.investmentsList

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "30% S&I Progress Tracker",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Goal is $symbol" + String.format("%,.0f", uiState.ruleSIPlanned),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$symbol" + String.format("%,.0f", uiState.totalS_ISpentActual),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Planned: $symbol" + String.format("%,.0f", uiState.totalS_IPlannedActual),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }

        if (combinedList.isEmpty()) {
            item {
                EmptyStateCard(message = "No Savings or Investment entries registered. Tap the Floating Action Button below to add assets.")
            }
        } else {
            if (uiState.savingsList.isNotEmpty()) {
                item {
                    Text(
                        text = "Savings Accounts",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)
                    )
                }
                items(uiState.savingsList, key = { it.id }) { item ->
                    BudgetItemRow(
                        item = item,
                        symbol = symbol,
                        onTogglePaid = onTogglePaid,
                        onDelete = onDeleteItem,
                        onEditClick = onEditItem
                    )
                }
            }

            if (uiState.investmentsList.isNotEmpty()) {
                item {
                    Text(
                        text = "Investment Assets",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)
                    )
                }
                items(uiState.investmentsList, key = { it.id }) { item ->
                    BudgetItemRow(
                        item = item,
                        symbol = symbol,
                        onTogglePaid = onTogglePaid,
                        onDelete = onDeleteItem,
                        onEditClick = onEditItem
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun DebitsSubscriptionsPane(
    uiState: BudgetUiState,
    onTogglePaid: (BudgetItem) -> Unit,
    onDeleteItem: (BudgetItem) -> Unit,
    onEditItem: (BudgetItem) -> Unit
) {
    val symbol = uiState.config.currencySymbol
    val combinedList = uiState.debitsList + uiState.subsList

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            val isOver = uiState.totalDebitsSubsPlannedActual > uiState.ruleDebitsSubsPlanned
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOver) MaterialTheme.colorScheme.error.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "20% Bills & Subs Limit",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Budget Ceiling: $symbol" + String.format("%,.0f", uiState.ruleDebitsSubsPlanned),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$symbol" + String.format("%,.0f", uiState.totalDebitsSubsPlannedActual),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            val remaining = uiState.ruleDebitsSubsPlanned - uiState.totalDebitsSubsPlannedActual
                            Text(
                                text = if (isOver) "$symbol" + String.format("%,.0f Over", -remaining) else "$symbol" + String.format("%,.0f Remaining", remaining) ,
                                fontSize = 11.sp,
                                color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (combinedList.isEmpty()) {
            item {
                EmptyStateCard(message = "No Bills, Debits, or Subs logged. Click the Add FAB below to define recurring payments.")
            }
        } else {
            if (uiState.debitsList.isNotEmpty()) {
                item {
                    Text(
                        text = "Fixed Bill Debits",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)
                    )
                }
                items(uiState.debitsList, key = { it.id }) { item ->
                    BudgetItemRow(
                        item = item,
                        symbol = symbol,
                        onTogglePaid = onTogglePaid,
                        onDelete = onDeleteItem,
                        onEditClick = onEditItem
                    )
                }
            }

            if (uiState.subsList.isNotEmpty()) {
                item {
                    Text(
                        text = "Recurring Digital Subscriptions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)
                    )
                }
                items(uiState.subsList, key = { it.id }) { item ->
                    BudgetItemRow(
                        item = item,
                        symbol = symbol,
                        onTogglePaid = onTogglePaid,
                        onDelete = onDeleteItem,
                        onEditClick = onEditItem
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegularSpendPane(
    uiState: BudgetUiState,
    onQuickTapped: (String, String, Double) -> Unit,
    onTogglePaid: (BudgetItem) -> Unit,
    onDeleteItem: (BudgetItem) -> Unit,
    onEditItem: (BudgetItem) -> Unit
) {
    val symbol = uiState.config.currencySymbol
    var nestedSubTab by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = nestedSubTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[nestedSubTab]),
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        ) {
            val subtabs = listOf("T&T Transit", "Food & Dining", "Misc/Unplanned")
            subtabs.forEachIndexed { sIdx, text ->
                Tab(
                    selected = nestedSubTab == sIdx,
                    onClick = { nestedSubTab = sIdx },
                    text = { Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            when (nestedSubTab) {
                0 -> {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .androidx.compose.foundation.border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "MONTHLY TRANSIT TOTALS",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("PUBLIC TROSKY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                        Text("$symbol" + String.format("%.2f", uiState.totalTrosky), fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("PRIVATE UBER RIDES", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                        Text("$symbol" + String.format("%.2f", uiState.totalUber), fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "1-Tap Transit Logger (Trosky & Uber)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "Standard Trosky Commutes",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                            )
                            val commonTrosky = listOf(
                                Triple("CHP to Lapaz", 2.5, "TT_Trosky"),
                                Triple("CHP - Lapaz", 5.5, "TT_Trosky"),
                                Triple("Lapaz - Home", 6.0, "TT_Trosky"),
                                Triple("Home to Lapaz", 5.5, "TT_Trosky"),
                                Triple("Lapaz - CHP", 5.5, "TT_Trosky"),
                                Triple("Lapaz to AUCC", 6.0, "TT_Trosky"),
                                Triple("Fiesta to Lapaz", 4.0, "TT_Trosky"),
                                Triple("Lapaz - mambo", 6.0, "TT_Trosky")
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                maxItemsInEachRow = 3,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                commonTrosky.forEachIndexed { btnIdx, data ->
                                    Button(
                                        onClick = { onQuickTapped(data.third, data.first, data.second) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier
                                            .padding(vertical = 3.dp)
                                            .testTag("quick_tt_button_$btnIdx")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Subway,
                                                contentDescription = "Trosky",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${data.first} ($symbol${data.second})",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "Standard Uber Rides",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                            )
                            val commonUber = listOf(
                                Triple("Home to CHP", 63.0, "TT_Uber"),
                                Triple("Home - East Legon", 90.0, "TT_Uber"),
                                Triple("Mambo - Home", 24.0, "TT_Uber")
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                maxItemsInEachRow = 2,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                commonUber.forEachIndexed { btnIdx, data ->
                                    Button(
                                        onClick = { onQuickTapped(data.third, data.first, data.second) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier
                                            .padding(vertical = 3.dp)
                                            .testTag("quick_uber_button_$btnIdx")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsCar,
                                                contentDescription = "Uber",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${data.first} ($symbol${data.second})",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Logged Trips & Travel Activity",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }

                    val tripLogs = uiState.troskyList + uiState.uberList
                    if (tripLogs.isEmpty()) {
                        item {
                            EmptyStateCard(message = "No transit details logged yet. Use the quick logger above to instantly feed commute items.")
                        }
                    } else {
                        items(tripLogs, key = { it.id }) { item ->
                            BudgetItemRow(
                                item = item,
                                symbol = symbol,
                                onTogglePaid = onTogglePaid,
                                onDelete = onDeleteItem,
                                onEditClick = onEditItem
                            )
                        }
                    }
                }

                1 -> {
                    val isFoodOver = uiState.totalFoodSpent > 2000
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .androidx.compose.foundation.border(
                                    width = 1.dp,
                                    color = if (isFoodOver) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isFoodOver) MaterialTheme.colorScheme.error.copy(alpha = 0.03f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "FOOD & DINING ALLOWANCE",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.5.sp,
                                            color = if (isFoodOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "CAP DESIGNATION: $symbol2,000",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    }
                                    Text(
                                        text = "$symbol" + String.format("%,.2f", uiState.totalFoodSpent),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        color = if (isFoodOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isFoodOver) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Alert",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Over standard allowance by $symbol" + String.format("%,.2f", uiState.totalFoodSpent - 2000.0),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Logged Grocery & Outings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }

                    if (uiState.foodList.isEmpty()) {
                        item {
                            EmptyStateCard(message = "No Food, grocery, or nightlife club transactions logged.")
                        }
                    } else {
                        items(uiState.foodList, key = { it.id }) { item ->
                            BudgetItemRow(
                                item = item,
                                symbol = symbol,
                                onTogglePaid = onTogglePaid,
                                onDelete = onDeleteItem,
                                onEditClick = onEditItem
                            )
                        }
                    }
                }

                2 -> {
                    val isMiscOver = uiState.totalMiscSpent > 1000
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .androidx.compose.foundation.border(
                                    width = 1.dp,
                                    color = if (isMiscOver) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMiscOver) MaterialTheme.colorScheme.error.copy(alpha = 0.03f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "UNPLANNED / MISC BUDGET",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.5.sp,
                                            color = if (isMiscOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "UNPLANNED ALLOWANCE: $symbol1,000",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    }
                                    Text(
                                        text = "$symbol" + String.format("%,.2f", uiState.totalMiscSpent),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        color = if (isMiscOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isMiscOver) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Alert",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Over standard allowance by $symbol" + String.format("%,.2f", uiState.totalMiscSpent - 1000.0),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Unplanned / Urgent Spend logs",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }

                    if (uiState.miscList.isEmpty()) {
                        item {
                            EmptyStateCard(message = "No unplanned expenses or black tax payments logged.")
                        }
                    } else {
                        items(uiState.miscList, key = { it.id }) { item ->
                            BudgetItemRow(
                                item = item,
                                symbol = symbol,
                                onTogglePaid = onTogglePaid,
                                onDelete = onDeleteItem,
                                onEditClick = onEditItem
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(90.dp)) }
        }
    }
}

@Composable
fun BudgetItemRow(
    item: BudgetItem,
    symbol: String,
    onTogglePaid: (BudgetItem) -> Unit,
    onDelete: (BudgetItem) -> Unit,
    onEditClick: (BudgetItem) -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("item_card_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = { onTogglePaid(item) },
                    modifier = Modifier.testTag("toggle_paid_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Toggle Paid State",
                        tint = if (item.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onEditClick(item) }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = item.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (item.isPaid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        val dateString = remember(item.date) {
                            java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault()).format(java.util.Date(item.date))
                        }
                        Text(
                            text = dateString,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        
                        if (!item.detail.isNullOrEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.detail,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$symbol" + String.format("%,.2f", item.amount),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = if (item.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                IconButton(
                    onClick = { onDelete(item) },
                    modifier = Modifier.testTag("delete_item_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(message: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Notification",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun ConfigDialog(
    config: com.example.data.BudgetConfig,
    onDismiss: () -> Unit,
    onSave: (com.example.data.BudgetConfig) -> Unit
) {
    var rawIncome by remember { mutableStateOf(config.totalIncome.toString()) }
    var monthName by remember { mutableStateOf(config.monthName) }
    var currencySymbol by remember { mutableStateOf(config.currencySymbol) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Budget Base", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rawIncome,
                    onValueChange = { rawIncome = it },
                    label = { Text("Income Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("income_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = monthName,
                    onValueChange = { monthName = it },
                    label = { Text("Budget Period") },
                    modifier = Modifier.fillMaxWidth().testTag("month_name_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it },
                    label = { Text("Currency Indicator") },
                    modifier = Modifier.fillMaxWidth().testTag("currency_input"),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val inc = rawIncome.toDoubleOrNull() ?: 10000.0
                    onSave(config.copy(totalIncome = inc, monthName = monthName, currencySymbol = currencySymbol))
                },
                modifier = Modifier.testTag("save_config_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddItemDialog(
    initialCategory: String,
    itemToEdit: BudgetItem? = null,
    onDismiss: () -> Unit,
    onSave: (category: String, name: String, amount: Double, isPaid: Boolean, detail: String?, date: Long) -> Unit
) {
    var category by remember { mutableStateOf(itemToEdit?.category ?: initialCategory) }
    var name by remember { mutableStateOf(itemToEdit?.name ?: "") }
    var amountRaw by remember { mutableStateOf(itemToEdit?.amount?.toString() ?: "") }
    var detail by remember { mutableStateOf(itemToEdit?.detail ?: "") }
    var isPaid by remember { mutableStateOf(itemToEdit?.isPaid ?: false) }
    var selectedDate by remember { mutableStateOf(itemToEdit?.date ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val categories = listOf(
        Pair("Savings", "Savings Assets"),
        Pair("Investment", "Investment Growth"),
        Pair("Debit", "Fixed Debits"),
        Pair("Subscription", "Subscription Billing"),
        Pair("TT_Trosky", "Trosky Transit"),
        Pair("TT_Uber", "Uber Ride"),
        Pair("Food", "Food & Dining"),
        Pair("Misc", "Misc & Unplanned")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                text = if (itemToEdit == null) "Log Budget Element" else "Edit Budget Element", 
                fontWeight = FontWeight.Bold, 
                fontSize = 16.sp
            ) 
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                item {
                    Text("Category Placement", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        maxItemsInEachRow = 3,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = cat.first == category
                            Button(
                                onClick = { category = cat.first },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    text = cat.second,
                                    fontSize = 9.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Item Title") },
                        placeholder = { Text("e.g. SC Savings, Melcom purchase, Rent") },
                        modifier = Modifier.fillMaxWidth().testTag("add_item_dialog_name"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = amountRaw,
                        onValueChange = { amountRaw = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("add_item_dialog_amount"),
                        singleLine = true
                    )
                }

                item {
                    val dateFormatted = remember(selectedDate) {
                        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(selectedDate))
                    }
                    Box(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                        OutlinedTextField(
                            value = dateFormatted,
                            onValueChange = {},
                            label = { Text("Transaction Date") },
                            readOnly = true,
                            enabled = false,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("add_item_dialog_date_trigger"),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Select Date",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = detail,
                        onValueChange = { detail = it },
                        label = { Text("Additional context") },
                        placeholder = { Text("e.g. Paid Standard Chart, with friends") },
                        modifier = Modifier.fillMaxWidth().testTag("add_item_dialog_detail"),
                        singleLine = true
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Mark as Paid / Spent", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Indicates immediate checkoff the cash pool", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        Switch(
                            checked = isPaid,
                            onCheckedChange = { isPaid = it },
                            modifier = Modifier.testTag("add_item_dialog_switch_paid")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountRaw.toDoubleOrNull() ?: 0.0
                    if (name.isNotEmpty() && amt >= 0) {
                        onSave(category, name, amt, isPaid, detail.ifEmpty { null }, selectedDate)
                    }
                },
                modifier = Modifier.testTag("add_item_dialog_save")
            ) {
                Text(if (itemToEdit == null) "Log Entry" else "Update Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            selectedDate = it
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
