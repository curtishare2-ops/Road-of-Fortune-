package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.GameEngine
import com.example.model.CareerOption
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import kotlin.math.cos
import kotlin.math.sin

private val HexagonShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until 6) {
        val rad = Math.toRadians(i * 60.0 - 30.0)
        val x = cx + (r * cos(rad)).toFloat()
        val y = cy + (r * sin(rad)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun HexagonalActionBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    fillColor: Color = Color(0xFF1D4ED8),
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(8.dp, HexagonShape)
            .clip(HexagonShape)
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val rOuter = minOf(cx, cy)
            val rInner = rOuter * 0.86f
            fun hexPath(radius: Float): Path = Path().apply {
                for (i in 0 until 6) {
                    val rad = Math.toRadians(i * 60.0 - 30.0)
                    val x = cx + (radius * cos(rad)).toFloat()
                    val y = cy + (radius * sin(rad)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(hexPath(rOuter), Color.White)
            drawPath(
                hexPath(rInner),
                Brush.verticalGradient(listOf(Color(0xFF3B82F6), fillColor))
            )
            drawPath(hexPath(rInner), Color.White, style = Stroke(width = 2.5f, join = StrokeJoin.Round))
        }
        content()
    }
}

@Composable
fun ColorfulTileLogo(
    modifier: Modifier = Modifier,
    tileSize: Dp = 34.dp
) {
    val blocks = listOf(
        "R" to Color(0xFFEF4444),
        "O" to Color(0xFFF97316),
        "A" to Color(0xFF22C55E),
        "D" to Color(0xFF2563EB)
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        blocks.forEach { (letter, color) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(tileSize)
                    .shadow(3.dp, RoundedCornerShape(9.dp))
                    .clip(RoundedCornerShape(9.dp))
                    .background(color)
                    .border(2.dp, Color.White, RoundedCornerShape(9.dp))
            ) {
                Text(
                    text = letter,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (tileSize.value * 0.54f).sp
                    )
                )
            }
        }
    }
}

@Composable
fun PlayerHudStrip(
    players: List<PlayerState>,
    currentTurnIndex: Int,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        players.forEachIndexed { idx, player ->
            val isActive = idx == currentTurnIndex && !player.finished
            val cardScale by animateFloatAsState(
                targetValue = if (isActive) 1.0f else 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "playerHudScale"
            )
            if (isActive) {
                // Frosted Glassmorphic Royal Blue Active Player Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    shadowElevation = 9.dp,
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.88f)),
                    modifier = Modifier
                        .width(236.dp)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE81D4ED8), Color(0xDC2563EB))
                                )
                            )
                            .padding(8.dp)
                    ) {
                        // White-bordered Car Portrait Tile
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFDBEAFE))
                                .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                        ) {
                            CarTokenCanvas(
                                player = player,
                                size = 44.dp,
                                isHighlighted = false
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Work,
                                    contentDescription = null,
                                    tint = Color(0xFFBAE6FD),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                val careerLine = if (player.salary > 0) {
                                    "${player.careerTitle} (${GameEngine.formatMoney(player.salary)})"
                                } else {
                                    player.careerTitle
                                }
                                Text(
                                    text = careerLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE0F2FE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            // Recessed Crisp White Cash Pill
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = "Cash",
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = GameEngine.formatMoney(player.cash),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (player.cash >= 0) Color(0xFF0F172A) else Color(0xFFDC2626),
                                        maxLines = 1
                                    )
                                }
                            }
                            if (player.loanDebt > 0) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFEE2E2)
                                ) {
                                    Text(
                                        text = "Loan: -${GameEngine.formatMoney(player.loanDebt)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFB91C1C),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        // Right Compact Milestone Icons (Hearts, Degree/Salary, House)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            StatPillBadge(
                                icon = Icons.Rounded.Favorite,
                                iconTint = Color(0xFFEC4899),
                                countText = "${player.familyCount}"
                            )
                            StatPillBadge(
                                icon = Icons.Rounded.Home,
                                iconTint = Color(0xFFF97316),
                                countText = if (player.houseName.isNotBlank()) "1" else "0"
                            )
                        }
                    }
                }
            } else {
                // Compact Frosted Secondary Player Chip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xDEFFFFFF),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.8.dp, player.carColorEnum.primaryColor.copy(alpha = 0.88f)),
                    modifier = Modifier.graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        CarTokenCanvas(player = player, size = 32.dp)
                        Column {
                            Text(
                                text = player.name.take(9),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A),
                                maxLines = 1
                            )
                            Text(
                                text = GameEngine.formatMoney(player.cash),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (player.cash >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPillBadge(
    icon: ImageVector,
    iconTint: Color,
    countText: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1E40AF),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}

@Composable
fun ActionBannerBar(
    banner: String,
    lastSpin: Int,
    modifier: Modifier = Modifier
) {
    // Frosted Glassmorphic Blue Ribbon Banner
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.8.dp, Color.White.copy(alpha = 0.85f)),
        shadowElevation = 7.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xDC0284C7), Color(0xD82563EB))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (lastSpin > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFACC15))
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    Text(
                        text = "$lastSpin",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF0F172A)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color(0xFFFDE047)
                )
            }
            Text(
                text = banner,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnHistorySheet(
    logs: List<String>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Turn History Log",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (logs.isEmpty()) {
                Text(
                    text = "No moves logged yet. Spin the wheel to get started!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    itemsIndexed(logs.reversed()) { idx, entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${logs.size - idx}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PendingDecisionDialog(
    decision: PendingDecision,
    player: PlayerState,
    turboMode: Boolean = false,
    onChooseStartPath: (PathChoice) -> Unit,
    onChooseCareer: (CareerOption) -> Unit,
    onMarriageSpinResult: (Int) -> Unit,
    onChooseHouse: (HouseOption?) -> Unit,
    onFamilySpinResult: (Int) -> Unit,
    onAcknowledgeEvent: () -> Unit,
    onChooseStockInvest: (Boolean, Int) -> Unit,
    onChooseNightSchool: (Boolean) -> Unit
) {
    val cardAccentColor = when (decision) {
        PendingDecision.ChooseStartPath -> Color(0xFF2563EB)
        is PendingDecision.ChooseCareer -> Color(0xFF2563EB)
        PendingDecision.MarriageStop -> Color(0xFFEC4899)
        is PendingDecision.BuyHouseStop -> Color(0xFFF97316)
        PendingDecision.FamilySpinStop -> Color(0xFFEC4899)
        is PendingDecision.StockInvestChoice -> Color(0xFF6366F1)
        is PendingDecision.NightSchoolChoice -> Color(0xFF06B6D4)
        is PendingDecision.LifeEventReveal -> if (decision.card.isGood) Color(0xFF10B981) else Color(0xFFF59E0B)
    }

    val floatingIcon = when (decision) {
        PendingDecision.ChooseStartPath -> Icons.Rounded.School
        is PendingDecision.ChooseCareer -> Icons.Rounded.Work
        PendingDecision.MarriageStop -> Icons.Rounded.Favorite
        is PendingDecision.BuyHouseStop -> Icons.Rounded.Home
        PendingDecision.FamilySpinStop -> Icons.Rounded.ChildCare
        is PendingDecision.StockInvestChoice -> Icons.Rounded.TrendingUp
        is PendingDecision.NightSchoolChoice -> Icons.Rounded.MenuBook
        is PendingDecision.LifeEventReveal -> if (decision.card.isGood) Icons.Rounded.AutoAwesome else Icons.Rounded.AttachMoney
    }

    val ribbonTitle = when (decision) {
        PendingDecision.ChooseStartPath -> "Which way to go?"
        is PendingDecision.ChooseCareer -> if (decision.isCollegeDegree) "Pick Your Degree Career" else "Pick Your Career"
        PendingDecision.MarriageStop -> "Wedding Bell Chapel!"
        is PendingDecision.BuyHouseStop -> "Dream Real Estate"
        PendingDecision.FamilySpinStop -> "Family & Pet Park!"
        is PendingDecision.StockInvestChoice -> "Market Exchange"
        is PendingDecision.NightSchoolChoice -> "Night School Boost"
        is PendingDecision.LifeEventReveal -> decision.card.title
    }

    val entranceScale = remember(decision) { Animatable(0.86f) }
    LaunchedEffect(decision) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Dialog(onDismissRequest = {}) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                }
        ) {
            // Frosted Glassmorphic White Card with Crisp Royal-Blue Double-Border
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xF0FFFFFF),
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.5.dp, Color(0xFF2563EB), RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xF8FFFFFF), Color(0xEEEDF5FF))
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 34.dp, bottom = 18.dp)
                ) {
                    // Top Blue Header Ribbon (from Image 2)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF2563EB),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ribbonTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    when (decision) {
                        PendingDecision.ChooseStartPath -> {
                            Text(
                                text = "${player.name}, choose your path forward:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Twin White-Framed Double-Bordered Choice Cards (matching Investment / Family cards!)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(2.5.dp, Color(0xFF2563EB)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onChooseStartPath(PathChoice.COLLEGE) }
                                    .testTag("choose_college_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF2563EB))
                                    ) {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("College Path (+$50K Loan)", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                        Text("Unlock top degree salaries ($50K–$120K)", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(2.5.dp, Color(0xFF0EA5E9)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onChooseStartPath(PathChoice.CAREER) }
                                    .testTag("choose_career_path_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFF97316))
                                    ) {
                                        Icon(Icons.Rounded.Work, contentDescription = null, tint = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Career Fast-Track ($0 Loan)", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                        Text("Earn paydays immediately ($40K–$80K)", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))
                                    }
                                }
                            }
                        }

                        is PendingDecision.ChooseCareer -> {
                            Text(
                                text = "Select 1 of 3 Career Cards:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            decision.options.forEachIndexed { idx, career ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(2.dp, Color(0xFF2563EB)),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clickable { onChooseCareer(career) }
                                        .testTag("career_option_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(career.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                            Text("${career.badge} • Salary Card", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                                        }
                                        Surface(
                                            color = Color(0xFFDCFCE7),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.5.dp, Color(0xFF16A34A))
                                        ) {
                                            Text(
                                                text = GameEngine.formatMoney(career.salary),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color(0xFF14532D),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PendingDecision.MarriageStop -> {
                            var spinning by remember { mutableStateOf(false) }
                            Text(
                                text = "Add a spouse peg to your car & spin for a Wedding Gift ($10K–$25K)!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SpinWheel(
                                enabled = !spinning,
                                isSpinning = spinning,
                                onSpinStarted = { spinning = true },
                                onSpinResult = { result ->
                                    spinning = false
                                    onMarriageSpinResult(result)
                                },
                                wheelSize = 188.dp,
                                ctaLabel = "GIFT!",
                                turboMode = turboMode
                            )
                        }

                        is PendingDecision.BuyHouseStop -> {
                            Text(
                                text = decision.tierLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1D4ED8)
                            )
                            Text(
                                text = buildString {
                                    append("Cash: ${GameEngine.formatMoney(player.cash)}")
                                    if (player.houseValue > 0) {
                                        append(" • Trade-in: +${GameEngine.formatMoney(player.houseValue)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF16A34A),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Shortfall auto-adds a $50,000 Bank Mortgage",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            decision.options.forEachIndexed { idx, house ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFFFFF7ED),
                                    border = BorderStroke(2.dp, Color(0xFFF97316)),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clickable { onChooseHouse(house) }
                                        .testTag("house_option_$idx")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(house.name, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                            Text(
                                                text = "Buy ${GameEngine.formatMoney(house.cost)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color(0xFFEA580C)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${house.tagline} • Value: ${GameEngine.formatMoney(house.resaleValue)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF475569)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onChooseHouse(null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_house_button")
                            ) {
                                Text(if (player.houseName.isNotBlank()) "Keep Current Home ($0)" else "Keep Renting ($0)")
                            }
                        }

                        PendingDecision.FamilySpinStop -> {
                            var spinning by remember { mutableStateOf(false) }
                            Text(
                                text = "1–2: Golden Pup • 3: Ginger Kitty • 4–7: Baby • 8–10: TWINS!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SpinWheel(
                                enabled = !spinning,
                                isSpinning = spinning,
                                onSpinStarted = { spinning = true },
                                onSpinResult = { result ->
                                    spinning = false
                                    onFamilySpinResult(result)
                                },
                                wheelSize = 188.dp,
                                ctaLabel = "SPIN!",
                                turboMode = turboMode
                            )
                        }

                        is PendingDecision.StockInvestChoice -> {
                            var spinning by remember { mutableStateOf(false) }
                            Text(
                                text = "Invest ${GameEngine.formatMoney(decision.stakeCost)} in Growth Stocks or take a guaranteed $10,000 Bond Dividend!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Spin 8–10: $55K • 4–7: $30K • 1–3: $10K",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF4F46E5),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            SpinWheel(
                                enabled = !spinning,
                                isSpinning = spinning,
                                onSpinStarted = { spinning = true },
                                onSpinResult = { result ->
                                    spinning = false
                                    onChooseStockInvest(true, result)
                                },
                                wheelSize = 172.dp,
                                ctaLabel = "INVEST",
                                turboMode = turboMode
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onChooseStockInvest(false, 0) },
                                enabled = !spinning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("safe_dividend_button")
                            ) {
                                Text("Collect Safe $10,000 Dividend")
                            }
                        }

                        is PendingDecision.NightSchoolChoice -> {
                            Text(
                                text = "Pay ${GameEngine.formatMoney(decision.tuitionCost)} tuition for Night School to boost your salary by +${GameEngine.formatMoney(decision.raiseAmount)} per payday!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onChooseNightSchool(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("enroll_night_school_button")
                            ) {
                                Text("Enroll (-$20K for +$20K/Payday)")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onChooseNightSchool(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_night_school_button")
                            ) {
                                Text("Skip & Keep Cash")
                            }
                        }

                        is PendingDecision.LifeEventReveal -> {
                            val card = decision.card
                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (card.isGood) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                border = BorderStroke(1.5.dp, if (card.isGood) Color(0xFF16A34A) else Color(0xFFDC2626))
                            ) {
                                Text(
                                    text = if (card.isGood) {
                                        "Collect ${GameEngine.formatMoney(card.cashDelta)}"
                                    } else {
                                        "Pay ${GameEngine.formatMoney(-card.cashDelta)}"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (card.isGood) Color(0xFF14532D) else Color(0xFF991B1B),
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onAcknowledgeEvent,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("acknowledge_event_button")
                            ) {
                                Text("Continue")
                            }
                        }
                    }
                }
            }

            // Floating Top Badge Icon overlapping top edge (matching Image 2's house/pacifier badge!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = (-24).dp)
                    .size(54.dp)
                    .shadow(8.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardAccentColor)
                    .border(3.dp, Color.White, RoundedCornerShape(16.dp))
            ) {
                Icon(
                    imageVector = floatingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
