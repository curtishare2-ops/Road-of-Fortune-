package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CarColor
import com.example.model.DriverGender
import com.example.model.HairStyle
import com.example.model.SkinTone

@Composable
fun TokenCustomizer(
    selectedColor: CarColor,
    selectedGender: DriverGender,
    selectedHair: HairStyle,
    selectedSkin: SkinTone,
    onColorSelected: (CarColor) -> Unit,
    onGenderSelected: (DriverGender) -> Unit,
    onHairSelected: (HairStyle) -> Unit,
    onSkinSelected: (SkinTone) -> Unit,
    modifier: Modifier = Modifier,
    lockedColors: Set<CarColor> = emptySet()
) {
    var previewFamily by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    CarTokenGraphic(
                        carColor = selectedColor,
                        driverGender = selectedGender,
                        hairStyle = selectedHair,
                        skinTone = selectedSkin,
                        married = previewFamily,
                        kidsCount = if (previewFamily) 2 else 0,
                        hasPet = previewFamily,
                        modifier = Modifier.size(102.dp),
                        isHighlighted = true
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedColor.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${selectedGender.displayName} Driver • ${selectedHair.displayName} Hair",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Preview Family",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = previewFamily,
                            onCheckedChange = { previewFamily = it },
                            modifier = Modifier.testTag("preview_family_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Car Color", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                CarColor.entries.forEach { color ->
                    val isLocked = color in lockedColors && color != selectedColor
                    val isSelected = color == selectedColor
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(color.primaryColor.copy(alpha = if (isLocked) 0.35f else 1f))
                            .border(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                                shape = CircleShape
                            )
                            .clickable(enabled = !isLocked) { onColorSelected(color) }
                            .semantics { contentDescription = "${color.displayName} car color" }
                            .testTag("car_color_${color.name.lowercase()}")
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.White
                            )
                        } else if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Taken",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Driver Avatar", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DriverGender.entries.forEach { gender ->
                    FilterChip(
                        selected = gender == selectedGender,
                        onClick = { onGenderSelected(gender) },
                        label = { Text(gender.displayName, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("gender_${gender.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Hair Style", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                HairStyle.entries.forEach { hair ->
                    FilterChip(
                        selected = hair == selectedHair,
                        onClick = { onHairSelected(hair) },
                        label = { Text(hair.displayName) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(hair.hairColor)
                            )
                        },
                        modifier = Modifier.testTag("hair_${hair.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Skin Tone", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkinTone.entries.forEach { tone ->
                    val selected = tone == selectedSkin
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(tone.toneColor)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { onSkinSelected(tone) }
                            .semantics { contentDescription = "${tone.displayName} skin tone" }
                            .testTag("skin_${tone.name.lowercase()}")
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                }
            }
        }
    }
}
