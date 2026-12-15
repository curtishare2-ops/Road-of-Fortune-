package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.DriverGender
import com.example.model.GameMap
import com.example.model.HairStyle
import com.example.model.SkinTone
import com.example.ui.components.MapSelectorCard
import com.example.ui.components.TokenCustomizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoloSetupScreen(
    onBack: () -> Unit,
    onStartMatch: (
        playerName: String,
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone,
        bots: List<BotPersonality>,
        fastBotSpeed: Boolean,
        selectedMap: GameMap
    ) -> Unit
) {
    BackHandler { onBack() }

    var playerName by remember { mutableStateOf("Alex") }
    var carColor by remember { mutableStateOf(CarColor.RED) }
    var gender by remember { mutableStateOf(DriverGender.FEMALE) }
    var hair by remember { mutableStateOf(HairStyle.CLASSIC) }
    var skin by remember { mutableStateOf(SkinTone.WARM) }
    var botCount by remember { mutableIntStateOf(2) }
    var fastBotSpeed by remember { mutableStateOf(false) }
    var selectedMap by remember { mutableStateOf(GameMap.HAMILTON_OH) }

    val botPersonalities = remember {
        mutableStateListOf(
            BotPersonality.RISK_TAKER,
            BotPersonality.CAREER_CLIMBER,
            BotPersonality.SAFE_SAVER
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Solo Match Setup") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("solo_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                OutlinedTextField(
                    value = playerName,
                    onValueChange = { if (it.length <= 20) playerName = it },
                    label = { Text("Your Driver Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solo_name_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                TokenCustomizer(
                    selectedColor = carColor,
                    selectedGender = gender,
                    selectedHair = hair,
                    selectedSkin = skin,
                    onColorSelected = { carColor = it },
                    onGenderSelected = { gender = it },
                    onHairSelected = { hair = it },
                    onSkinSelected = { skin = it }
                )

                Spacer(modifier = Modifier.height(14.dp))

                MapSelectorCard(
                    selectedMap = selectedMap,
                    onMapSelected = { selectedMap = it }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // AI Bots Configuration
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI Opponents", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { count ->
                                FilterChip(
                                    selected = botCount == count,
                                    onClick = { botCount = count },
                                    label = { Text("$count ${if (count == 1) "Bot" else "Bots"}") },
                                    modifier = Modifier.testTag("bot_count_$count")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val selectablePersonalities = listOf(
                            BotPersonality.RISK_TAKER,
                            BotPersonality.SAFE_SAVER,
                            BotPersonality.CAREER_CLIMBER
                        )
                        for (i in 0 until botCount) {
                            val current = botPersonalities[i]
                            Text(
                                text = "Bot ${i + 1}: ${current.tagline}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                selectablePersonalities.forEach { p ->
                                    FilterChip(
                                        selected = current == p,
                                        onClick = { botPersonalities[i] = p },
                                        label = { Text(p.displayName) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Fast Bot Speed", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "~1s fast bot turns instead of ~2.5s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = fastBotSpeed,
                                onCheckedChange = { fastBotSpeed = it },
                                modifier = Modifier.testTag("fast_bot_toggle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        onStartMatch(
                            playerName,
                            carColor,
                            gender,
                            hair,
                            skin,
                            botPersonalities.take(botCount),
                            fastBotSpeed,
                            selectedMap
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("start_solo_match_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Text("Start Road Trip!", style = MaterialTheme.typography.titleLarge)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
