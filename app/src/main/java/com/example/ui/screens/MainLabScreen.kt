package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChainEntity
import com.example.data.model.ChainStep
import com.example.data.model.HistoryEntity
import com.example.data.model.StepOutput
import com.example.data.repository.ChainExecutionState
import com.example.ui.viewmodel.ChainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLabScreen(
    viewModel: ChainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val chains by viewModel.allChains.collectAsStateWithLifecycle()
    val history by viewModel.allHistory.collectAsStateWithLifecycle()
    val executionState by viewModel.executionState.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableStateOf(0) }
    var selectedChain by remember { mutableStateOf<ChainEntity?>(null) }
    var chainInputs by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedModel by remember { mutableStateOf("gemini-3.5-flash") }
    var showSecurityInfo by remember { mutableStateOf(false) }

    // Synchronize inputs when a chain is selected
    LaunchedEffect(selectedChain) {
        selectedChain?.let { chain ->
            chainInputs = chain.inputs.associateWith { "" }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF6750A4)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Chains Icon",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Chains Lab",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color(0xFF1B1B1F)
                            )
                            Text(
                                text = "Sequential Workflow v1.0",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF44474E)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSecurityInfo = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Security Info",
                            tint = Color(0xFF44474E)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        modifier = modifier.testTag("main_lab_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tabs Row
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Workspace", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Science, contentDescription = "Workspace Tab") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Builder", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Build, contentDescription = "Builder Tab") }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("History", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.History, contentDescription = "History Tab") }
                )
            }

            // Tab Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (selectedTabIndex) {
                    0 -> WorkspaceView(
                        chains = chains,
                        selectedChain = selectedChain,
                        chainInputs = chainInputs,
                        selectedModel = selectedModel,
                        executionState = executionState,
                        onChainSelected = { selectedChain = it },
                        onInputChange = { key, value ->
                            chainInputs = chainInputs.toMutableMap().apply { put(key, value) }
                        },
                        onModelSelected = { selectedModel = it },
                        onRunChain = {
                            if (selectedChain != null) {
                                viewModel.runChain(selectedChain!!, chainInputs, selectedModel)
                            }
                        },
                        onResetExecution = { viewModel.resetExecutionState() }
                    )
                    1 -> BuilderView(
                        onSaveChain = { title, desc, inputs, steps ->
                            viewModel.saveCustomChain(title, desc, inputs, steps)
                            Toast.makeText(context, "Chain saved successfully!", Toast.LENGTH_SHORT).show()
                            selectedTabIndex = 0 // Go back to Workspace
                        }
                    )
                    2 -> HistoryView(
                        history = history,
                        onDeleteHistory = { viewModel.deleteHistory(it) },
                        onClearAll = { viewModel.clearAllHistory() },
                        onReRunChain = { historyEntry ->
                            // Find matching chain
                            val match = chains.find { it.id == historyEntry.chainId } ?: ChainEntity(
                                id = historyEntry.chainId,
                                title = historyEntry.chainTitle,
                                description = "Reconstructed from run history.",
                                inputs = historyEntry.inputs.keys.toList(),
                                steps = emptyList() // steps lost, but can still pre-fill inputs
                            )
                            selectedChain = match
                            chainInputs = historyEntry.inputs
                            selectedTabIndex = 0 // Go to Workspace
                        }
                    )
                }
            }
        }

        // Security Alert Dialog
        if (showSecurityInfo) {
            AlertDialog(
                onDismissRequest = { showSecurityInfo = false },
                icon = { Icon(Icons.Default.Warning, contentDescription = "Security Alert", tint = MaterialTheme.colorScheme.error) },
                title = { Text("Security Notice") },
                text = {
                    Text(
                        text = "Security Warning: I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. Do not share this APK file publicly or with unauthorized individuals to prevent potential misuse.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showSecurityInfo = false }) {
                        Text("I Understand")
                    }
                }
            )
        }
    }
}

@Composable
fun WorkspaceView(
    chains: List<ChainEntity>,
    selectedChain: ChainEntity?,
    chainInputs: Map<String, String>,
    selectedModel: String,
    executionState: ChainExecutionState,
    onChainSelected: (ChainEntity) -> Unit,
    onInputChange: (String, String) -> Unit,
    onModelSelected: (String) -> Unit,
    onRunChain: () -> Unit,
    onResetExecution: () -> Unit
) {
    val context = LocalContext.current

    if (executionState !is ChainExecutionState.Idle) {
        // Active Running State Overlay
        ExecutionSteppingScreen(
            executionState = executionState,
            chain = selectedChain,
            onBack = onResetExecution
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(SleekBg)
        ) {
            // Master list of Chains
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1.1f)
                    .background(SleekBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chain Sequence",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekSecondaryText,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SleekPrimaryLight)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            val activeChainsCount = chains.size
                            Text(
                                text = "$activeChainsCount PIPELINES",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SleekPrimaryDarkText
                            )
                        }
                    }
                }
                items(chains) { chain ->
                    val isSelected = selectedChain?.id == chain.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChainSelected(chain) }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) SleekPrimary else SleekBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("chain_card_${chain.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) SleekPrimary else SleekBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (chain.isPrebuilt) Icons.Default.Verified else Icons.Default.Code,
                                        contentDescription = "Template Type",
                                        tint = if (isSelected) Color.White else SleekSecondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chain.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = SleekOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "STEP 01: RAW_INPUT",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) SleekPrimary else SleekSecondaryText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = chain.description,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = SleekSecondaryText
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SleekPrimaryLight.copy(alpha = 0.5f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${chain.steps.size} STEPS ACTIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekPrimaryDarkText
                                )
                            }
                        }
                    }
                }
            }

            // Detail & Run panel
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1.5f)
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                if (selectedChain == null) {
                    // Empty state
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(SleekBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "No Chain Selected",
                                tint = SleekSecondaryText,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No chain selected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekOnSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Select a pipeline from the left panel to execute sequential LLM steps.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = SleekSecondaryText,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Introduction & Description Card
                        Text(
                            text = selectedChain.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = SleekPrimary
                        )
                        Text(
                            text = selectedChain.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SleekSecondaryText,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SleekBorder)

                        // Model Selection dropdown
                        Text(
                            text = "Configuration",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SleekOnSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        var isModelExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { isModelExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = SleekOnSurface
                                ),
                                border = BorderStroke(1.dp, SleekBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Model: ${if (selectedModel.contains("pro")) "Gemini 3.1 Pro" else "Gemini 3.5 Flash"}",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Model Selector")
                                }
                            }
                            DropdownMenu(
                                expanded = isModelExpanded,
                                onDismissRequest = { isModelExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.8f)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Gemini 3.5 Flash (Fast)") },
                                    onClick = {
                                        onModelSelected("gemini-3.5-flash")
                                        isModelExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Gemini 3.1 Pro (Analytical)") },
                                    onClick = {
                                        onModelSelected("gemini-3.1-pro-preview")
                                        isModelExpanded = false
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Render dynamic inputs
                        Text(
                            text = "Input Variables",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SleekOnSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        selectedChain.inputs.forEach { variable ->
                            OutlinedTextField(
                                value = chainInputs[variable] ?: "",
                                onValueChange = { onInputChange(variable, it) },
                                label = { Text(variable.replace("_", " ").uppercase()) },
                                placeholder = { Text("Enter $variable...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .testTag("input_$variable"),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SleekPrimary,
                                    unfocusedBorderColor = SleekBorder,
                                    focusedLabelColor = SleekPrimary,
                                    unfocusedLabelColor = SleekSecondaryText
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Custom Sleek Interface API action banner card containing the button
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = SleekBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "API INTEGRATION",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekSecondaryText,
                                        letterSpacing = 0.5.sp
                                    )
                                    val apiKey = com.example.BuildConfig.GEMINI_API_KEY
                                    val displayKey = if (apiKey.length > 15) {
                                        "${apiKey.take(12)}...${apiKey.takeLast(6)}"
                                    } else {
                                        "AQ.Ab8RN6KsN...dbLPog"
                                    }
                                    Text(
                                        text = displayKey,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = SleekOnSurface.copy(alpha = 0.7f)
                                    )
                                }
                                val areAllInputsFilled = chainInputs.values.all { it.isNotBlank() }
                                Button(
                                    onClick = {
                                        if (areAllInputsFilled) {
                                            onRunChain()
                                        } else {
                                            Toast.makeText(context, "Please fill in all inputs!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("run_chain_button"),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SleekPrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Run Chain",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Visual Steps Pipeline Summary
                        Text(
                            text = "Pipeline Blueprint",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SleekOnSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        selectedChain.steps.forEachIndexed { index, step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SleekPrimaryLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = String.format("%02d", index + 1),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekPrimaryDarkText
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = step.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = SleekOnSurface
                                    )
                                    Text(
                                        text = "Template: ${step.promptTemplate.take(45)}...",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.outline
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

@Composable
fun ExecutionSteppingScreen(
    executionState: ChainExecutionState,
    chain: ChainEntity?,
    onBack: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    // Determine completed steps from state
    val completedSteps = when (executionState) {
        is ChainExecutionState.Running -> executionState.completedSteps
        is ChainExecutionState.Success -> executionState.finalOutputs
        is ChainExecutionState.Failure -> executionState.completedSteps
        else -> emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SleekBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Status Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .border(1.dp, SleekBorder, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                when (executionState) {
                                    is ChainExecutionState.Running -> SleekPrimaryLight
                                    is ChainExecutionState.Success -> Color(0xFFE8F5E9)
                                    is ChainExecutionState.Failure -> Color(0xFFFFEBEE)
                                    else -> SleekBg
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (executionState) {
                            is ChainExecutionState.Running -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = SleekPrimary,
                                    strokeWidth = 3.dp
                                )
                            }
                            is ChainExecutionState.Success -> {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Success",
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            is ChainExecutionState.Failure -> {
                                Icon(
                                    imageVector = Icons.Default.Error,
                                    contentDescription = "Failure",
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            else -> {}
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        val statusTitle = when (executionState) {
                            is ChainExecutionState.Running -> "Pipeline Executing"
                            is ChainExecutionState.Success -> "Pipeline Success"
                            is ChainExecutionState.Failure -> "Pipeline Failed"
                            else -> "Workspace"
                        }
                        val statusDesc = when (executionState) {
                            is ChainExecutionState.Running -> "Step ${executionState.currentStepNumber} of ${executionState.totalSteps}: ${executionState.currentStepTitle}"
                            is ChainExecutionState.Success -> "All sequential steps completed successfully!"
                            is ChainExecutionState.Failure -> "Stopped at step ${completedSteps.size + 1}: ${executionState.error.take(80)}..."
                            else -> ""
                        }
                        Text(
                            text = statusTitle.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when (executionState) {
                                is ChainExecutionState.Success -> Color(0xFF2E7D32)
                                is ChainExecutionState.Failure -> Color(0xFFC62828)
                                else -> SleekPrimary
                            },
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = statusDesc,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekOnSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SleekBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${completedSteps.size}/${chain?.steps?.size ?: 0} DONE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekSecondaryText
                        )
                    }
                }
            }

            // Stepper Visual Pipeline
            val stepsList = chain?.steps ?: emptyList()
            stepsList.forEachIndexed { index, step ->
                val isCompleted = index < completedSteps.size
                val isExecuting = index == completedSteps.size && executionState is ChainExecutionState.Running
                val isPending = index > completedSteps.size || (index >= completedSteps.size && executionState !is ChainExecutionState.Running)
                val isFailedStep = index == completedSteps.size && executionState is ChainExecutionState.Failure

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isPending && !isFailedStep) 0.65f else 1f)
                        .border(
                            width = if (isExecuting) 2.dp else 1.dp,
                            color = if (isExecuting) SleekPrimary else if (isFailedStep) Color(0xFFC62828) else SleekBorder,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isExecuting) 4.dp else 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isCompleted) Color(0xFFE8F5E9)
                                            else if (isExecuting) SleekPrimaryLight
                                            else if (isFailedStep) Color(0xFFFFEBEE)
                                            else SleekBg
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Completed",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else if (isExecuting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = SleekPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else if (isFailedStep) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Failed",
                                            tint = Color(0xFFC62828),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Code,
                                            contentDescription = "Queued",
                                            tint = SleekSecondaryText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "STEP ${String.format("%02d", index + 1)}: ${step.title.uppercase()}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExecuting) SleekPrimary else if (isFailedStep) Color(0xFFC62828) else SleekSecondaryText
                                    )
                                    Text(
                                        text = if (isCompleted) "Output successfully synthesized" else if (isExecuting) "Synthesizing AI output..." else if (isFailedStep) "Execution stopped here" else "Queued in workflow",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SleekOnSurface
                                    )
                                }
                            }

                            if (isCompleted) {
                                val currentStepOutput = completedSteps[index]
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(currentStepOutput.rawOutput))
                                        Toast.makeText(context, "Copied step output!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(SleekBg)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy step output",
                                        tint = SleekSecondaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Expanded sections for completed steps
                        if (isCompleted) {
                            val currentStepOutput = completedSteps[index]
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "PROMPT SENT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekSecondaryText,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = currentStepOutput.promptSent,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = SleekOnSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SleekBg, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "RESULT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekPrimary,
                                letterSpacing = 0.5.sp
                            )
                            SelectionContainer {
                                Text(
                                    text = currentStepOutput.rawOutput,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF001453),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SleekPrimaryLight.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }

                // Vertical Connector Line
                if (index < stepsList.size - 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(24.dp)
                            .background(
                                if (index < completedSteps.size) Color(0xFF4CAF50).copy(alpha = 0.5f)
                                else SleekBorder
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Unified Terminal Output Preview console
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SleekTerminalBg
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mac-style window dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFFF5F56)))
                            Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFFFBD2E)))
                            Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF27C93F)))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONSOLIDATED OUT LOG",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE1E2E9),
                                letterSpacing = 1.sp
                            )
                        }

                        // Copy all button
                        IconButton(
                            onClick = {
                                val allOutputs = completedSteps.joinToString("\n\n") {
                                    "=== STEP ${it.stepNumber}: ${it.stepTitle} ===\n${it.rawOutput}"
                                }
                                clipboardManager.setText(AnnotatedString(allOutputs))
                                Toast.makeText(context, "Copied entire consolidated log!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy all logs",
                                tint = Color(0xFFE1E2E9),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SelectionContainer {
                        val consolidatedText = if (completedSteps.isEmpty()) {
                            "system_terminal initialized.\nwaiting for pipeline execution..."
                        } else {
                            completedSteps.joinToString("\n\n") {
                                ">> [Step ${it.stepNumber} Done]\n${it.rawOutput}"
                            }
                        }
                        Text(
                            text = consolidatedText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFA5C261),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 360.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Back / Close Button
            Button(
                onClick = onBack,
                modifier = Modifier
                    .width(220.dp)
                    .height(48.dp)
                    .testTag("back_to_lab_button"),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SleekPrimary,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Back to Workspace",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun BuilderView(
    onSaveChain: (String, String, List<String>, List<ChainStep>) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var inputsString by remember { mutableStateOf("") } // comma-separated, e.g. "product, audience"

    var steps = remember { mutableStateListOf<ChainStep>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleekBg)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Create Custom Chain",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = SleekPrimary
        )
        Text(
            text = "Assemble your own sequence of prompts. Intermediate step outputs can be injected dynamically in subsequent steps using the placeholder {step1_output}, {step2_output}, etc.",
            style = MaterialTheme.typography.bodySmall,
            color = SleekSecondaryText,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Chain Title") },
            placeholder = { Text("e.g., Code Reviewer & Critic") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SleekPrimary,
                unfocusedBorderColor = SleekBorder,
                focusedLabelColor = SleekPrimary,
                unfocusedLabelColor = SleekSecondaryText
            )
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Chain Description") },
            placeholder = { Text("Describe the purpose of this sequence...") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SleekPrimary,
                unfocusedBorderColor = SleekBorder,
                focusedLabelColor = SleekPrimary,
                unfocusedLabelColor = SleekSecondaryText
            )
        )

        OutlinedTextField(
            value = inputsString,
            onValueChange = { inputsString = it },
            label = { Text("Inputs (Comma separated)") },
            placeholder = { Text("e.g., product_name, target_audience") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SleekPrimary,
                unfocusedBorderColor = SleekBorder,
                focusedLabelColor = SleekPrimary,
                unfocusedLabelColor = SleekSecondaryText
            )
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = SleekBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Steps List (${steps.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SleekOnSurface
            )

            Button(
                onClick = {
                    steps.add(
                        ChainStep(
                            stepNumber = steps.size + 1,
                            title = "Step ${steps.size + 1}",
                            promptTemplate = ""
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SleekPrimary,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Step", modifier = Modifier.size(16.dp))
                    Text("Add Step", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (steps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .border(1.dp, SleekBorder, RoundedCornerShape(16.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No steps added yet. Click 'Add Step' to start.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SleekSecondaryText
                )
            }
        } else {
            steps.forEachIndexed { index, step ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .border(1.dp, SleekBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STEP ${String.format("%02d", index + 1)}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = SleekPrimary
                            )
                            IconButton(
                                onClick = { steps.removeAt(index) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFFFEBEE))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Step",
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        var stepTitle by remember(step) { mutableStateOf(step.title) }
                        var systemInstruction by remember(step) { mutableStateOf(step.systemInstruction ?: "") }
                        var promptTemplate by remember(step) { mutableStateOf(step.promptTemplate) }
                        var temperature by remember(step) { mutableFloatStateOf(step.temperature) }

                        OutlinedTextField(
                            value = stepTitle,
                            onValueChange = {
                                stepTitle = it
                                steps[index] = steps[index].copy(title = it)
                            },
                            label = { Text("Step Name") },
                            placeholder = { Text("e.g. Write Outline") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SleekPrimary,
                                unfocusedBorderColor = SleekBorder,
                                focusedLabelColor = SleekPrimary,
                                unfocusedLabelColor = SleekSecondaryText
                            )
                        )

                        OutlinedTextField(
                            value = systemInstruction,
                            onValueChange = {
                                systemInstruction = it
                                steps[index] = steps[index].copy(systemInstruction = it)
                            },
                            label = { Text("System Instruction / Persona (Optional)") },
                            placeholder = { Text("e.g. You are a professional tech architect.") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SleekPrimary,
                                unfocusedBorderColor = SleekBorder,
                                focusedLabelColor = SleekPrimary,
                                unfocusedLabelColor = SleekSecondaryText
                            )
                        )

                        OutlinedTextField(
                            value = promptTemplate,
                            onValueChange = {
                                promptTemplate = it
                                steps[index] = steps[index].copy(promptTemplate = it)
                            },
                            label = { Text("Prompt Template") },
                            placeholder = { Text("e.g. Review the code from {step1_output} and find bugs.") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .height(110.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SleekPrimary,
                                unfocusedBorderColor = SleekBorder,
                                focusedLabelColor = SleekPrimary,
                                unfocusedLabelColor = SleekSecondaryText
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Temperature: ${String.format(Locale.US, "%.1f", temperature)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SleekSecondaryText
                            )
                        }

                        Slider(
                            value = temperature,
                            onValueChange = {
                                temperature = it
                                steps[index] = steps[index].copy(temperature = it)
                            },
                            valueRange = 0f..1f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = SleekPrimary,
                                activeTrackColor = SleekPrimary,
                                inactiveTrackColor = SleekBorder
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val inputList = inputsString.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                if (title.isBlank()) {
                    Toast.makeText(context, "Title cannot be blank", Toast.LENGTH_SHORT).show()
                } else if (inputList.isEmpty()) {
                    Toast.makeText(context, "Must declare at least one input variable", Toast.LENGTH_SHORT).show()
                } else if (steps.isEmpty()) {
                    Toast.makeText(context, "Must add at least one execution step", Toast.LENGTH_SHORT).show()
                } else if (steps.any { it.promptTemplate.isBlank() }) {
                    Toast.makeText(context, "All steps must have a prompt template", Toast.LENGTH_SHORT).show()
                } else {
                    onSaveChain(title, description, inputList, steps.toList())
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_chain_button"),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SleekPrimary,
                contentColor = Color.White
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = "Save Chain")
                Text("Save Sequential Chain", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun HistoryView(
    history: List<HistoryEntity>,
    onDeleteHistory: (Int) -> Unit,
    onClearAll: () -> Unit,
    onReRunChain: (HistoryEntity) -> Unit
) {
    val context = LocalContext.current
    var expandedHistoryId by remember { mutableStateOf<Int?>(null) }
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleekBg)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Run History Logs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = SleekPrimary
                )
                Text(
                    text = "A historic record of your sequential runs and API logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SleekSecondaryText
                )
            }

            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear All", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (history.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "No History",
                    tint = SleekSecondaryText.copy(alpha = 0.5f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No runs logged yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SleekOnSurface
                )
                Text(
                    text = "When you execute a chain in the workspace, steps and results will be preserved here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SleekSecondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history) { entry ->
                    val isExpanded = expandedHistoryId == entry.id
                    val formatter = remember { SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault()) }
                    val dateString = formatter.format(Date(entry.timestamp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SleekBorder, RoundedCornerShape(16.dp))
                            .clickable { expandedHistoryId = if (isExpanded) null else entry.id },
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.chainTitle,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = SleekOnSurface
                                    )
                                    Text(
                                        text = dateString,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SleekSecondaryText
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (entry.isSuccess) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFE8F5E9))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "SUCCESS",
                                                color = Color(0xFF2E7D32),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFFEBEE))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "FAILED",
                                                color = Color(0xFFC62828),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeleteHistory(entry.id) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFFFFEBEE))
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color(0xFFC62828),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SleekBorder)

                                    // Inputs used
                                    Text(
                                        text = "INPUT PARAMETERS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekPrimary,
                                        letterSpacing = 0.5.sp
                                    )

                                    entry.inputs.forEach { (k, v) ->
                                        Row(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$k: ",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SleekOnSurface
                                            )
                                            Text(
                                                text = v,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SleekSecondaryText
                                            )
                                        }
                                    }

                                    if (!entry.isSuccess && entry.errorMessage != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "ERROR LOG",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC62828),
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = entry.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFC62828),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFFFFEBEE).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                .padding(8.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Steps pipeline executed
                                    Text(
                                        text = "PIPELINE STEPS EXECUTED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekOnSurface,
                                        letterSpacing = 0.5.sp
                                    )

                                    entry.outputs.forEach { step ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp)
                                                .border(1.dp, SleekBorder, RoundedCornerShape(12.dp)),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = SleekBg)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Step ${step.stepNumber}: ${step.stepTitle}",
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = SleekPrimary
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            clipboardManager.setText(AnnotatedString(step.rawOutput))
                                                            Toast.makeText(context, "Copied step output!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "Copy output",
                                                            tint = SleekSecondaryText,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Output:",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SleekSecondaryText
                                                )
                                                Text(
                                                    text = step.rawOutput,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = SleekOnSurface,
                                                    maxLines = 8,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Run Again / Reuse Inputs Button
                                    OutlinedButton(
                                        onClick = { onReRunChain(entry) },
                                        modifier = Modifier.fillMaxWidth().height(44.dp),
                                        shape = RoundedCornerShape(22.dp),
                                        border = BorderStroke(1.dp, SleekPrimary),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = SleekPrimary
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Reload",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Load Inputs to Workspace",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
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
