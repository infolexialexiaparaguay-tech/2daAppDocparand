package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.LegalFrameworkContent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary

@Composable
fun LegalFrameworkDialog(
    initialTabIndex: Int = 0,
    showAcceptButton: Boolean = false,
    canDismiss: Boolean = true,
    onAccept: (() -> Unit)? = null,
    onDeclineSignOut: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onNotify: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, LegalFrameworkContent.tabs.lastIndex)) }
    val activeTabContent = LegalFrameworkContent.tabs[selectedTab]

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = LegalFrameworkContent.DOCUMENT_TITLE,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = LegalFrameworkContent.LAST_UPDATED,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldDeep
                            )
                        }
                    }
                    if (canDismiss) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar marco legal")
                        }
                    }
                }

                CompactPillTabRow(
                    tabs = LegalFrameworkContent.tabs.map { it.tabLabel },
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 380.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = activeTabContent.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        activeTabContent.blocks.forEach { block ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = block.heading,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = block.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Accesos directos de contacto y Derechos ARCO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val ok = openExternalSafely(
                                context,
                                "mailto:${LegalFrameworkContent.HOLDER_EMAIL}?subject=Solicitud%20ARCO%20-%20LexIAParaguay"
                            )
                            if (!ok) {
                                onNotify?.invoke("Contacto ARCO: ${LegalFrameworkContent.HOLDER_EMAIL}")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Email ARCO", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val ok = openExternalSafely(context, LegalFrameworkContent.HOLDER_WHATSAPP_URL)
                            if (!ok) {
                                onNotify?.invoke("WhatsApp Titular: ${LegalFrameworkContent.HOLDER_PHONE_DISPLAY}")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1)
                    }
                }

                if (showAcceptButton && onAccept != null) {
                    GoldPrimaryButton(
                        text = "Aceptar Marco Legal y Continuar",
                        onClick = onAccept,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("legal_modal_accept_button")
                    )
                    if (!canDismiss && onDeclineSignOut != null) {
                        androidx.compose.material3.TextButton(
                            onClick = onDeclineSignOut,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("No acepto (Cerrar sesión)")
                        }
                    }
                } else {
                    GoldPrimaryButton(
                        text = "Entendido",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

fun openExternalSafely(context: Context, uriString: String): Boolean {
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
