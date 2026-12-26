package com.example.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    var historyText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val text = withContext(Dispatchers.IO) {
            try {
                context.assets.open("history.txt").bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                resources.getString(R.string.error_with_message, e.message ?: "")
            }
        }
        historyText = text
    }

    val showScrollToTop by remember {
        derivedStateOf { scrollState.value > 1500 }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.history), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CalendarioTheme.colors.cabecera,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            if (showScrollToTop) {
                FloatingActionButton(
                    onClick = { scope.launch { scrollState.animateScrollTo(0) } },
                    containerColor = CalendarioTheme.colors.cabecera,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Default.ArrowUpward, null) }
            }
        },
        containerColor = CalendarioTheme.colors.settingsBackground
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val screenHeight = maxHeight
            val screenHeightPx = constraints.maxHeight.toFloat()
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 12.dp, end = 28.dp, top = 16.dp, bottom = 16.dp)
            ) {
                val annotatedHistory = remember(historyText) {
                    buildAnnotatedString {
                        historyText.lineSequence().forEach { rawLine ->
                            val result = parseAndFormatHistoryLine(rawLine)
                            if (result != null) {
                                val (boldPart, normalPart) = result
                                if (boldPart.isNotEmpty()) {
                                    withStyle(style = SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                        append(boldPart)
                                    }
                                }
                                if (normalPart.isNotEmpty()) {
                                    append(normalPart)
                                }
                                append("\n")
                            }
                        }
                    }
                }

                Text(
                    text = annotatedHistory,
                    color = CalendarioTheme.colors.textSystem,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Box(modifier = Modifier.height(120.dp))
            }

            val maxScroll = scrollState.maxValue.toFloat()
            if (maxScroll > 0) {
                val scrollbarAlpha by remember { derivedStateOf { if (scrollState.isScrollInProgress) 0.8f else 0.35f } }
                
                val handleHeightFraction = (screenHeightPx / (maxScroll + screenHeightPx)).coerceIn(0.1f, 0.9f)
                val handleHeight = screenHeight * handleHeightFraction
                val travelRange = screenHeight - handleHeight - 16.dp

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 1.dp, top = 8.dp, bottom = 8.dp)
                        .fillMaxHeight()
                        .width(30.dp)
                        .pointerInput(maxScroll) {
                            detectTapGestures { offset ->
                                val clickRatio = (offset.y / size.height).coerceIn(0f, 1f)
                                scope.launch { scrollState.scrollTo((clickRatio * maxScroll).toInt()) }
                            }
                        }
                        .pointerInput(maxScroll) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val sensitivity = maxScroll / (size.height - handleHeight.toPx())
                                val nextScroll = scrollState.value + (dragAmount * sensitivity)
                                scope.launch { scrollState.scrollTo(nextScroll.toInt().coerceIn(0, maxScroll.toInt())) }
                            }
                        }
                ) {
                    Box(modifier = Modifier.align(Alignment.Center).width(2.dp).fillMaxHeight().clip(CircleShape).background(CalendarioTheme.colors.textSystem.copy(alpha = 0.03f)))
                    
                    Box(
                        modifier = Modifier
                            .offset { 
                                val scrollProgress = scrollState.value.toFloat() / maxScroll
                                IntOffset(x = 0, y = (travelRange.toPx() * scrollProgress).toInt()) 
                            }
                            .height(handleHeight)
                            .width(3.dp)
                            .align(Alignment.TopCenter)
                            .clip(CircleShape)
                            .background(CalendarioTheme.colors.cabecera.copy(alpha = scrollbarAlpha))
                    )
                }
            }
        }
    }
}

private fun parseAndFormatHistoryLine(line: String): Pair<String, String>? {
    val trimmed = line.trim()
    if (trimmed.isEmpty()) return null

    val dateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})\\s*-\\s*(.*)$")
    val match = dateRegex.matchEntire(trimmed)

    if (match != null) {
        val year = match.groupValues[1]
        val month = match.groupValues[2]
        val day = match.groupValues[3]
        val rest = match.groupValues[4].trim()

        val shortYear = if (year.length == 4) year.substring(2) else year
        val formattedDate = "$day/$month/$shortYear"

        val versionRegex = Regex("^(v[0-9]+(?:\\.[0-9a-zA-Z]+)*)(.*)$", RegexOption.IGNORE_CASE)
        val versionMatch = versionRegex.matchEntire(rest)

        if (versionMatch != null) {
            val versionTag = versionMatch.groupValues[1]
            val description = versionMatch.groupValues[2].trim()
            val normalText = if (description.isNotEmpty()) " - $formattedDate $description" else " - $formattedDate"
            return Pair(versionTag, normalText)
        } else {
            return Pair("", "$formattedDate - $rest")
        }
    } else {
        val versionRegex = Regex("^(v[0-9]+(?:\\.[0-9a-zA-Z]+)*)(.*)$", RegexOption.IGNORE_CASE)
        val versionMatch = versionRegex.matchEntire(trimmed)
        if (versionMatch != null) {
            val versionTag = versionMatch.groupValues[1]
            val description = versionMatch.groupValues[2].trim()
            return Pair(versionTag, if (description.isNotEmpty()) " $description" else "")
        }
        return Pair("", trimmed)
    }
}
