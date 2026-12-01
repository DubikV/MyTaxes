package com.gmail.vanyadubik.homeassistant.commonui.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.retry
import org.jetbrains.compose.resources.stringResource

private val ControlShape = RoundedCornerShape(20.dp)
private val OnAccent = Color(0xFF04121C)

/** Filled (accent) or outlined button in the style of the inverter design. */
@Composable
fun DesignButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
    color: Color = DesignColors.accent,
    icon: ImageVector? = null,
) {
    val sizing = modifier.fillMaxWidth().heightIn(min = 52.dp)
    val padding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    val content: @Composable () -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        }
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            modifier = sizing,
            enabled = enabled,
            shape = ControlShape,
            border = BorderStroke(1.5.dp, if (enabled) color else DesignColors.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = color, disabledContentColor = DesignColors.textMuted),
            contentPadding = padding,
        ) { content() }
    } else {
        Button(
            onClick = onClick,
            modifier = sizing,
            enabled = enabled,
            shape = ControlShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = color,
                contentColor = OnAccent,
                disabledContainerColor = DesignColors.switchTrackOff,
                disabledContentColor = DesignColors.textMuted,
            ),
            contentPadding = padding,
        ) { content() }
    }
}

@Composable
fun DesignTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    errorText: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = errorText != null,
        supportingText = errorText?.let { { Text(it) } },
        visualTransformation = visualTransformation,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = DesignColors.text,
            unfocusedTextColor = DesignColors.text,
            focusedContainerColor = DesignColors.tile,
            unfocusedContainerColor = DesignColors.tile,
            focusedBorderColor = DesignColors.accent,
            unfocusedBorderColor = DesignColors.border,
            focusedLabelColor = DesignColors.accent,
            unfocusedLabelColor = DesignColors.textMuted,
            cursorColor = DesignColors.accent,
            errorBorderColor = DesignColors.danger,
            errorLabelColor = DesignColors.danger,
            errorSupportingTextColor = DesignColors.danger,
            errorTextColor = DesignColors.text,
            errorContainerColor = DesignColors.tile,
            errorCursorColor = DesignColors.danger,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Error card with a retry button, drawn like the other glass cards of the design. */
@Composable
fun DesignErrorCard(title: String, message: String?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DesignColors.danger)
            Text(
                text = title,
                color = DesignColors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (!message.isNullOrBlank()) {
                Text(text = message, color = DesignColors.textMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            DesignButton(
                text = stringResource(Res.string.retry),
                onClick = onRetry,
                outlined = true,
                icon = Icons.Default.Refresh,
            )
        }
    }
}
