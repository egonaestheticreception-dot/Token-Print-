package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EscPosPrinter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTokenStatusColors
import kotlinx.coroutines.delay

/**
 * Custom thermal receipt paper shape with rounded top corners and a serrated zig-zag bottom edge.
 */
class ReceiptTicketShape(
    private val cornerRadius: Dp = 18.dp,
    private val toothWidth: Dp = 14.dp,
    private val toothHeight: Dp = 8.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = with(density) { cornerRadius.toPx() }
        val tw = with(density) { toothWidth.toPx() }
        val th = with(density) { toothHeight.toPx() }
        val width = size.width
        val bottomBase = (size.height - th).coerceAtLeast(radius)

        val path = Path().apply {
            moveTo(0f, radius)
            quadraticTo(0f, 0f, radius, 0f)
            lineTo(width - radius, 0f)
            quadraticTo(width, 0f, width, radius)
            lineTo(width, bottomBase)

            val teethCount = (width / tw).toInt().coerceAtLeast(6)
            val actualToothWidth = width / teethCount
            var currentX = width
            for (i in 0 until teethCount) {
                val midX = currentX - actualToothWidth / 2f
                val nextX = currentX - actualToothWidth
                lineTo(midX, size.height)
                lineTo(nextX.coerceAtLeast(0f), bottomBase)
                currentX = nextX
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun ReceiptPreviewCard(
    shopName: String,
    nextToken: Int,
    maxToken: Int,
    customerName: String,
    customerPhone: String,
    isPrinting: Boolean,
    printSuccessPulse: Int,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalTokenStatusColors.current
    val receiptShape = remember { ReceiptTicketShape() }
    val previewDate = remember(nextToken, printSuccessPulse) { EscPosPrinter.formatTimestamp() }

    var pulseActive by remember { mutableStateOf(false) }
    LaunchedEffect(printSuccessPulse) {
        if (printSuccessPulse > 0) {
            pulseActive = true
            delay(260)
            pulseActive = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isPrinting -> 0.98f
            pulseActive -> 1.025f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "receipt_scale"
    )

    val offsetY by animateFloatAsState(
        targetValue = if (isPrinting) 10f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "receipt_offset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = offsetY
            }
            .shadow(
                elevation = 10.dp,
                shape = receiptShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .background(color = statusColors.receiptPaper, shape = receiptShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle thermal slip accent bar at top
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.28f)
                    .height(4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(2.dp)
                    )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Top receipt metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.receipt_preview_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColors.receiptMuted
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.max_token_caption, maxToken),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Shop name preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (shopName.isBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = statusColors.receiptMuted.copy(alpha = 0.65f),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp)
                    )
                }
                Text(
                    text = shopName.ifBlank { stringResource(R.string.shop_name_label) },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (shopName.isBlank()) {
                        statusColors.receiptMuted.copy(alpha = 0.7f)
                    } else {
                        statusColors.receiptInk
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            DashedReceiptDivider(color = statusColors.receiptMuted.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.token_label),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = statusColors.receiptMuted
            )

            AnimatedContent(
                targetState = nextToken,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "token_number_transition"
            ) { number ->
                Text(
                    text = number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.displayLarge,
                    color = statusColors.receiptInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            DashedReceiptDivider(color = statusColors.receiptMuted.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(10.dp))

            // Live customer name & phone preview
            val hasName = customerName.isNotBlank()
            val hasPhone = customerPhone.isNotBlank()
            Text(
                text = if (hasName) customerName.trim() else stringResource(R.string.sample_customer_name),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (hasName) FontWeight.Bold else FontWeight.Normal,
                fontSize = 15.sp,
                color = if (hasName) statusColors.receiptInk else statusColors.receiptMuted.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (hasPhone) customerPhone.trim() else stringResource(R.string.sample_customer_phone),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = if (hasPhone) statusColors.receiptInk else statusColors.receiptMuted.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = previewDate,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                color = statusColors.receiptMuted
            )
        }
    }
}

@Composable
fun DashedReceiptDivider(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
    }
}
