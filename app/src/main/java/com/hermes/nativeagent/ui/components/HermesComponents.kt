package com.hermes.nativeagent.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.ApprovalRequest
import com.hermes.nativeagent.data.model.RiskLevel
import com.hermes.nativeagent.data.model.ToolStatus
import com.hermes.nativeagent.data.model.ToolTrace
import com.hermes.nativeagent.ui.theme.HermesTokens

@Composable
fun HermesLogo(
    size: Dp = 40.dp,
    glow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val ext = HermesTokens.colors
    val highlight = ext.spectrumEnd
    val bgTop = ext.cardElevated
    val bgBottom = ext.codeBg
    val glowColor = ext.accentGlow
    val sparkColor = if (MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) / 3f } > 0.5f) {
        Color.White
    } else {
        Color(0xFFECFFFE)
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 108f
        if (glow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f
            )
        }
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(bgTop, bgBottom),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            radius = w * 0.46f
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(primary.copy(alpha = 0.55f), highlight.copy(alpha = 0.22f)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            radius = w * 0.46f,
            style = Stroke(width = (w * 0.024f).coerceAtLeast(1f))
        )

        val leftWing = Path().apply {
            moveTo(45.5f * s, 45.5f * s)
            lineTo(24f * s, 32f * s)
            cubicTo(29.5f * s, 42f * s, 35.5f * s, 47.5f * s, 44.2f * s, 50f * s)
            close()
        }
        val leftFeather = Path().apply {
            moveTo(43.8f * s, 52f * s)
            lineTo(29.5f * s, 48.2f * s)
            cubicTo(33.5f * s, 54.5f * s, 37.8f * s, 57.5f * s, 44.8f * s, 58.2f * s)
            close()
        }
        val rightWing = Path().apply {
            moveTo(62.5f * s, 45.5f * s)
            lineTo(84f * s, 32f * s)
            cubicTo(78.5f * s, 42f * s, 72.5f * s, 47.5f * s, 63.8f * s, 50f * s)
            close()
        }
        val rightFeather = Path().apply {
            moveTo(64.2f * s, 52f * s)
            lineTo(78.5f * s, 48.2f * s)
            cubicTo(74.5f * s, 54.5f * s, 70.2f * s, 57.5f * s, 63.2f * s, 58.2f * s)
            close()
        }
        val spire = Path().apply {
            moveTo(54f * s, 23f * s)
            lineTo(63.8f * s, 46f * s)
            lineTo(54f * s, 85f * s)
            lineTo(44.2f * s, 46f * s)
            close()
        }
        val cutout = Path().apply {
            moveTo(54f * s, 36f * s)
            lineTo(58.4f * s, 46.5f * s)
            lineTo(54f * s, 70f * s)
            lineTo(49.6f * s, 46.5f * s)
            close()
        }
        val spark = Path().apply {
            moveTo(54f * s, 42f * s)
            lineTo(56.5f * s, 46.5f * s)
            lineTo(54f * s, 51f * s)
            lineTo(51.5f * s, 46.5f * s)
            close()
        }

        drawPath(
            leftWing,
            brush = Brush.linearGradient(
                listOf(highlight, primary),
                start = Offset(24f * s, 32f * s),
                end = Offset(46f * s, 50f * s)
            )
        )
        drawPath(leftFeather, color = primary.copy(alpha = 0.7f))
        drawPath(
            rightWing,
            brush = Brush.linearGradient(
                listOf(highlight, primary),
                start = Offset(84f * s, 32f * s),
                end = Offset(62f * s, 50f * s)
            )
        )
        drawPath(rightFeather, color = primary.copy(alpha = 0.7f))
        drawPath(
            spire,
            brush = Brush.verticalGradient(
                listOf(highlight, primary, primary.copy(alpha = 0.72f)),
                startY = 23f * s,
                endY = 85f * s
            )
        )
        drawPath(cutout, color = bgBottom)
        drawPath(spark, color = sparkColor)
    }
}

@Composable
fun PulsingDot(color: Color, size: Dp = 7.dp) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    Box(
        modifier = Modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun RiskPill(risk: RiskLevel) {
    val ext = HermesTokens.colors
    val (fg, bg) = when (risk) {
        RiskLevel.SAFE -> ext.success to ext.successSoft
        RiskLevel.MODERATE -> ext.warning to ext.warningSoft
        RiskLevel.DANGEROUS -> ext.danger to ext.dangerSoft
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = risk.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ThinkingCard(
    reasoning: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val ext = HermesTokens.colors

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isStreaming) {
                    PulsingDot(MaterialTheme.colorScheme.primary, 7.dp)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (isStreaming) "Menalar langkah..." else "Alur berpikir",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.textMuted,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = ext.textDim,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = reasoning.trim(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = ext.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp
                    ),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                )
            }
        }
    }
}

/**
 * Clean collapsible step summary (inspired by dsh-go's completed-step folding):
 * merges completed reasoning + tool calls into one compact row; tap to inspect details.
 */
@Composable
fun StepGroupCard(
    reasoning: String,
    traces: List<ToolTrace>,
    modifier: Modifier = Modifier
) {
    val hasError = traces.any { it.status == ToolStatus.ERROR || it.status == ToolStatus.DENIED }
    var expanded by remember { mutableStateOf(hasError) }
    val ext = HermesTokens.colors
    val totalSteps = traces.size + if (reasoning.isNotBlank()) 1 else 0
    val previewNames = remember(reasoning, traces) {
        val list = mutableListOf<String>()
        if (reasoning.isNotBlank()) list += "Penalaran"
        list += traces.map { com.hermes.nativeagent.core.tools.ToolLabels.format(it.name).second }.distinct()
        list.take(3).joinToString(", ") + if (list.size > 3) " +${list.size - 3}" else ""
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (hasError) ext.dangerSoft else ext.cardSubtle,
            border = BorderStroke(1.dp, if (hasError) ext.danger.copy(alpha = 0.45f) else ext.border),
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (hasError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (hasError) ext.danger else ext.success,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "$totalSteps langkah selesai",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• $previewNames",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = ext.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = ext.textDim,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (reasoning.isNotBlank()) {
                    ThinkingCard(reasoning = reasoning, isStreaming = false)
                }
                traces.forEach { trace ->
                    ToolTraceCard(trace = trace)
                }
            }
        }
    }
}

@Composable
fun ToolTraceCard(
    trace: ToolTrace,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(trace.diffPreview != null || trace.status == ToolStatus.ERROR) }
    val ext = HermesTokens.colors

    val (tint, softBg, statusLabel) = when (trace.status) {
        ToolStatus.PENDING_APPROVAL -> Triple(ext.warning, ext.warningSoft, "Menunggu")
        ToolStatus.RUNNING -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, "Berjalan")
        ToolStatus.SUCCESS -> Triple(ext.success, ext.successSoft, "${trace.durationMs} ms")
        ToolStatus.ERROR -> Triple(ext.danger, ext.dangerSoft, "Gagal")
        ToolStatus.DENIED -> Triple(ext.danger, ext.dangerSoft, "Ditolak")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.cardElevated,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (trace.status) {
                    ToolStatus.RUNNING -> CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = tint
                    )
                    ToolStatus.SUCCESS -> Icon(
                        Icons.Rounded.CheckCircle, null, tint = tint, modifier = Modifier.size(15.dp)
                    )
                    ToolStatus.ERROR, ToolStatus.DENIED -> Icon(
                        Icons.Rounded.ErrorOutline, null, tint = tint, modifier = Modifier.size(15.dp)
                    )
                    ToolStatus.PENDING_APPROVAL -> Icon(
                        Icons.Rounded.Security, null, tint = tint, modifier = Modifier.size(15.dp)
                    )
                }
                Icon(
                    Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = ext.textDim,
                    modifier = Modifier.size(14.dp)
                )
                val (toolCat, toolAct) = remember(trace.name) {
                    com.hermes.nativeagent.core.tools.ToolLabels.format(trace.name)
                }
                Text(
                    text = "$toolCat · $toolAct",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = softBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tint,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = ext.textDim,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (trace.argumentsJson.isNotBlank() && trace.argumentsJson != "{}") {
                        Text(
                            text = "ARGUMEN",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = ext.textDim
                        )
                        Text(
                            text = trace.argumentsJson,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.codeBg, RoundedCornerShape(8.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(9.dp)
                        )
                    }
                    if (!trace.diffPreview.isNullOrBlank()) {
                        DiffView(diff = trace.diffPreview)
                    } else if (trace.output.isNotBlank()) {
                        Text(
                            text = "HASIL",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = ext.textDim
                        )
                        Text(
                            text = trace.output.take(1800),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (trace.status == ToolStatus.ERROR) ext.danger else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.codeBg, RoundedCornerShape(8.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiffView(diff: String) {
    val ext = HermesTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ext.codeBg, RoundedCornerShape(8.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        diff.lines().forEach { line ->
            val color = when {
                line.startsWith("+") -> ext.success
                line.startsWith("-") -> ext.danger
                else -> ext.textMuted
            }
            Text(
                text = line,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = color
            )
        }
    }
}

@Composable
fun ApprovalInlineCard(
    request: ApprovalRequest,
    onApproveOnce: () -> Unit,
    onAllowSession: () -> Unit,
    onDeny: () -> Unit
) {
    val ext = HermesTokens.colors
    val isDangerous = request.riskLevel == RiskLevel.DANGEROUS
    val accent = if (isDangerous) ext.danger else ext.warning
    val softBg = if (isDangerous) ext.dangerSoft else ext.warningSoft

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = softBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Konfirmasi Izin • ${request.riskLevel.label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = request.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (request.argumentsJson.isNotBlank() && request.argumentsJson != "{}") {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = request.argumentsJson.take(400),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.codeBg, RoundedCornerShape(8.dp))
                        .padding(9.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDeny) {
                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(15.dp), tint = ext.danger)
                    Spacer(Modifier.width(4.dp))
                    Text("Tolak", color = ext.danger)
                }
                if (!isDangerous) {
                    OutlinedButton(
                        onClick = onAllowSession,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text("Sesi ini", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = onApproveOnce,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Izinkan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
