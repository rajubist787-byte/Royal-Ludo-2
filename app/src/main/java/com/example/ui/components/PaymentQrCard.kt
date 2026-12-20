package com.example.ui.components

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy900
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald
import kotlinx.coroutines.delay

/**
 * Displays ONLY the cropped, scannable square QR code (eSewa or Khalti) with zero
 * screenshot clutter or overlays covering the QR modules, plus a one-tap copyable number
 * and fullscreen zoom dialog.
 */
@Composable
fun NepalPaymentQrCard(
    methodCode: String,
    walletLabel: String,
    receiverName: String,
    receiverId: String,
    modifier: Modifier = Modifier
) {
    val isKhalti = methodCode == "KHALTI"
    @DrawableRes val qrRes = if (isKhalti) R.drawable.qr_khalti else R.drawable.qr_esewa
    val accentColor = if (isKhalti) Color(0xFFD946EF) else Color(0xFF60BB46)
    val contentDesc = stringResource(
        if (isKhalti) R.string.qr_khalti_content_description else R.string.qr_esewa_content_description
    )

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val copiedTemplate = stringResource(R.string.qr_copied_toast)
    var showZoomDialog by remember { mutableStateOf(false) }
    var justCopied by remember { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(2000)
            justCopied = false
        }
    }

    val copyNumber: () -> Unit = {
        clipboard.setText(AnnotatedString(receiverId))
        justCopied = true
        Toast.makeText(context, String.format(copiedTemplate, receiverId), Toast.LENGTH_SHORT).show()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalNavy900,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_qr_card_${methodCode.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "$walletLabel QR",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = stringResource(R.string.qr_official_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Clean unobstructed 1:1 QR code square
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.dp, accentColor.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showZoomDialog = true }
                    .testTag("wallet_qr_image_${methodCode.lowercase()}")
            ) {
                Image(
                    painter = painterResource(id = qrRes),
                    contentDescription = contentDesc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Subtle zoom hint BELOW the QR (never overlapping the QR modules)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { showZoomDialog = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = null,
                    tint = RoyalGold300,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.qr_tap_to_zoom),
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold200
                )
            }

            // Copyable wallet number row
            val buttonColor = if (justCopied) SuccessEmerald else accentColor
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoyalNavy950.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { copyNumber() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$walletLabel • $receiverName",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold200
                        )
                        SelectionContainer {
                            Text(
                                text = receiverId,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.testTag("wallet_qr_number_text")
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = copyNumber,
                        border = BorderStroke(1.2.dp, buttonColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = buttonColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wallet_qr_copy_button")
                    ) {
                        Icon(
                            imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.qr_copy_number),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (justCopied) "Copied" else "Copy",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.qr_payment_steps),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showZoomDialog) {
        QrZoomDialog(
            walletLabel = walletLabel,
            receiverName = receiverName,
            receiverId = receiverId,
            accentColor = accentColor,
            justCopied = justCopied,
            qrRes = qrRes,
            contentDesc = contentDesc,
            onCopy = copyNumber,
            onDismiss = { showZoomDialog = false }
        )
    }
}

@Composable
private fun QrZoomDialog(
    walletLabel: String,
    receiverName: String,
    receiverId: String,
    accentColor: Color,
    justCopied: Boolean,
    @DrawableRes qrRes: Int,
    contentDesc: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = RoyalNavy950,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .testTag("wallet_qr_zoom_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$walletLabel QR • $receiverName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RoyalGold300
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("wallet_qr_zoom_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.qr_close_dialog),
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = qrRes),
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val buttonColor = if (justCopied) SuccessEmerald else accentColor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.qr_wallet_id),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectionContainer {
                            Text(
                                text = receiverId,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onCopy,
                        border = BorderStroke(1.2.dp, buttonColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = buttonColor),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.qr_copy_number),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (justCopied) "Copied" else "Copy")
                    }
                }
            }
        }
    }
}
