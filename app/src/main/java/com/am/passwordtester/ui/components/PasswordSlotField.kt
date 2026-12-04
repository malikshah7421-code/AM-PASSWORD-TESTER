package com.am.passwordtester.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.am.passwordtester.domain.PasswordSlotState
import com.am.passwordtester.domain.SlotTestStatus
import com.am.passwordtester.ui.theme.CrimsonError
import com.am.passwordtester.ui.theme.CrimsonSurface
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.EmeraldSurface
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.NavySurfaceElevated
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.SlateBorderStrong
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary

@Composable
fun PasswordSlotField(
    slot: PasswordSlotState,
    isActiveSlot: Boolean,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val badgeColor = when (slot.status) {
        SlotTestStatus.SUCCEEDED -> EmeraldVerified
        SlotTestStatus.FAILED -> CrimsonError
        SlotTestStatus.ACTIVE -> CyanTelemetry
        SlotTestStatus.UNTESTED -> if (isActiveSlot) ElectricBlue else TextMuted
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActiveSlot) NavySurfaceElevated else NavySurface)
            .border(
                width = if (isActiveSlot) 1.5.dp else 1.dp,
                color = when {
                    slot.status == SlotTestStatus.SUCCEEDED -> EmeraldVerified
                    slot.status == SlotTestStatus.FAILED -> CrimsonError.copy(alpha = 0.7f)
                    isActiveSlot -> ElectricBlue
                    else -> SlateBorder
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.2f))
                        .border(1.dp, badgeColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = slot.slotNumber.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Password ${slot.slotNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                when (slot.status) {
                    SlotTestStatus.SUCCEEDED -> {
                        InfoChip(
                            text = "Verified",
                            tint = EmeraldVerified,
                            background = EmeraldSurface,
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                    SlotTestStatus.FAILED -> {
                        InfoChip(
                            text = "Failed",
                            tint = CrimsonError,
                            background = CrimsonSurface,
                            icon = Icons.Rounded.ErrorOutline
                        )
                    }
                    SlotTestStatus.ACTIVE -> {
                        InfoChip(
                            text = "Testing",
                            tint = CyanTelemetry
                        )
                    }
                    SlotTestStatus.UNTESTED -> {
                        if (isActiveSlot) {
                            InfoChip(text = "Active Slot", tint = ElectricBlue)
                        } else if (slot.value.isNotEmpty()) {
                            InfoChip(text = "${slot.value.length} chars", tint = TextSecondary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = slot.value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            placeholder = {
                Text(
                    text = "Enter candidate passphrase ${slot.slotNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.testTag("toggle_visibility_slot_${slot.slotNumber}")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide Password ${slot.slotNumber}" else "Show Password ${slot.slotNumber}",
                            tint = TextSecondary
                        )
                    }
                    if (slot.value.isNotEmpty() && enabled) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("clear_password_slot_${slot.slotNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear Password ${slot.slotNumber}",
                                tint = TextSecondary
                            )
                        }
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = SlateBorderStrong,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = CyanTelemetry,
                focusedContainerColor = NavySurface,
                unfocusedContainerColor = NavySurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("password_input_${slot.slotNumber}")
        )

        if (!slot.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = slot.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = CrimsonError
            )
        }
    }
}
