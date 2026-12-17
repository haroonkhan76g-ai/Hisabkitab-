package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.theme.ChampagneGold
import com.hisabkitab.app.theme.EmeraldBright
import com.hisabkitab.app.theme.EmeraldPrimary
import com.hisabkitab.app.theme.ExpenseCrimson
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.theme.TealSlate
import com.hisabkitab.app.theme.WalletMintJade
import com.hisabkitab.app.theme.WalletSlateNavy
import com.hisabkitab.app.theme.WalletWarmBronze
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.IncomeSourceReportItem
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.TrendBucketPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

val reportChartPalette = listOf(
    EmeraldPrimary,
    TealSlate,
    ChampagneGold,
    ExpenseCrimson,
    WalletMintJade,
    WalletSlateNavy,
    WalletWarmBronze,
    EmeraldBright
)

@Composable
fun InteractiveCategoryDonutChart(
    items: List<CategoryReportItem>,
    currency: CurrencyOption,
    language: ReportLanguage,
    selectedCategoryName: String?,
    onSelectCategory: (CategoryReportItem?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeItems = remember(items) { items.filter { it.amountRupees > 0L }.take(7) }
    val total = remember(activeItems) { activeItems.sumOf { it.amountRupees }.coerceAtLeast(1L) }

    if (activeItems.isEmpty()) {
        Text(
            text = ReportStrings.forLanguage(language).noRecordsMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val selectedItem = activeItems.firstOrNull { it.categoryName == selectedCategoryName }
    val slices = remember(activeItems, total, themeColors.chartPalette) {
        var startDeg = -90f
        activeItems.mapIndexed { idx, item ->
            val sweep = ((item.amountRupees.toFloat() / total.toFloat()) * 360f).coerceAtLeast(4f)
            val sliceColor = item.color?.toAccentColor()
                ?: themeColors.chartPalette[idx % themeColors.chartPalette.size]
            val slice = Triple(item, startDeg to sweep, sliceColor)
            startDeg += sweep
            slice
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(196.dp)
                    .pointerInput(slices) {
                        detectTapGestures { offset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            val dist = hypot(dx, dy)
                            val outerR = size.width / 2f
                            if (dist in (outerR * 0.35f)..outerR) {
                                var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                                if (angle < -90f) angle += 360f
                                val hit = slices.firstOrNull { (_, range, _) ->
                                    val start = range.first
                                    val end = range.first + range.second
                                    angle in start..end
                                }
                                onSelectCategory(hit?.first)
                            } else {
                                onSelectCategory(null)
                            }
                        }
                    }
            ) {
                val strokeBase = 34.dp.toPx()
                val inset = strokeBase / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                slices.forEach { (item, range, color) ->
                    val isSelected = selectedCategoryName == null || selectedCategoryName == item.categoryName
                    drawArc(
                        color = if (isSelected) color else color.copy(alpha = 0.25f),
                        startAngle = range.first,
                        sweepAngle = (range.second - 2f).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (selectedCategoryName == item.categoryName) strokeBase * 1.15f else strokeBase,
                            cap = StrokeCap.Butt
                        )
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(116.dp)
            ) {
                Text(
                    text = selectedItem?.categoryName ?: ReportStrings.forLanguage(language).categoryHeader,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ReportStrings.formatRupees(
                        selectedItem?.amountRupees ?: total,
                        currency,
                        language
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                selectedItem?.let {
                    Text(
                        text = "${it.sharePercentage}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { (item, _, color) ->
                val isSelected = selectedCategoryName == item.categoryName
                Surface(
                    shape = appearance.innerShape,
                    color = if (isSelected) {
                        color.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (isSelected) BorderStroke(1.dp, color) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(appearance.innerShape)
                        .clickable { onSelectCategory(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${item.sharePercentage}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ReportStrings.formatRupees(item.amountRupees, currency, language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveIncomeSourceDonutChart(
    items: List<IncomeSourceReportItem>,
    currency: CurrencyOption,
    language: ReportLanguage,
    selectedSourceName: String?,
    onSelectSource: (IncomeSourceReportItem?) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapped = remember(items) {
        items.map { src ->
            CategoryReportItem(
                categoryId = src.sourceId,
                categoryName = src.sourceName,
                amountRupees = src.amountRupees,
                previousAmountRupees = src.previousAmountRupees,
                deltaRupees = src.deltaRupees,
                deltaPercent = src.deltaPercent,
                transactionCount = src.transactionCount,
                sharePercentage = src.sharePercentage,
                iconKey = src.iconKey,
                color = src.color
            )
        }
    }
    InteractiveCategoryDonutChart(
        items = mapped,
        currency = currency,
        language = language,
        selectedCategoryName = selectedSourceName,
        onSelectCategory = { picked ->
            val matched = picked?.let { p ->
                items.firstOrNull { it.sourceName == p.categoryName && it.sourceId == p.categoryId }
            }
            onSelectSource(matched)
        },
        modifier = modifier
    )
}

@Composable
fun InteractiveGroupedBarChart(
    points: List<TrendBucketPoint>,
    primaryLabel: String,
    secondaryLabel: String,
    currency: CurrencyOption,
    language: ReportLanguage,
    selectedBucketKey: String?,
    onSelectBucket: (TrendBucketPoint?) -> Unit,
    modifier: Modifier = Modifier,
    primaryColor: Color = LocalHisabKitabColors.current.income,
    secondaryColor: Color = LocalHisabKitabColors.current.expense
) {
    if (points.isEmpty()) {
        Text(
            text = ReportStrings.forLanguage(language).noRecordsMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val maxValue = remember(points) {
        points.maxOf { max(it.primaryValueRupees, it.secondaryValueRupees) }.coerceAtLeast(1L)
    }
    val selectedPoint = points.firstOrNull { it.key == selectedBucketKey }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = primaryColor, label = primaryLabel)
            ChartLegendDot(color = secondaryColor, label = secondaryLabel)
        }

        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val slotWidth = size.width / points.size.coerceAtLeast(1).toFloat()
                                val idx = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                                onSelectBucket(points[idx])
                            }
                        }
                ) {
                    val count = points.size.coerceAtLeast(1)
                    val slotW = size.width / count.toFloat()
                    val chartBottom = size.height - 8.dp.toPx()
                    val chartTop = 8.dp.toPx()
                    val usableH = (chartBottom - chartTop).coerceAtLeast(16f)

                    for (step in 0..3) {
                        val y = chartTop + (usableH / 3f) * step
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    points.forEachIndexed { idx, pt ->
                        val slotLeft = idx * slotW
                        if (pt.key == selectedBucketKey) {
                            drawRoundRect(
                                color = highlightColor,
                                topLeft = Offset(slotLeft + 2.dp.toPx(), chartTop),
                                size = Size((slotW - 4.dp.toPx()).coerceAtLeast(8f), usableH),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }

                        val barW = (slotW * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                        val gap = 4.dp.toPx()
                        val pairLeft = slotLeft + (slotW - (barW * 2f + gap)) / 2f

                        val h1 = ((pt.primaryValueRupees.coerceAtLeast(0L).toFloat() / maxValue.toFloat()) * usableH)
                            .coerceAtLeast(if (pt.primaryValueRupees > 0L) 4.dp.toPx() else 0f)
                        val h2 = ((pt.secondaryValueRupees.coerceAtLeast(0L).toFloat() / maxValue.toFloat()) * usableH)
                            .coerceAtLeast(if (pt.secondaryValueRupees > 0L) 4.dp.toPx() else 0f)

                        if (h1 > 0f) {
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(pairLeft, chartBottom - h1),
                                size = Size(barW, h1),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                        if (h2 > 0f) {
                            drawRoundRect(
                                color = secondaryColor,
                                topLeft = Offset(pairLeft + barW + gap, chartBottom - h2),
                                size = Size(barW, h2),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pt.key == selectedBucketKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (pt.key == selectedBucketKey) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectBucket(pt) }
                                .padding(horizontal = 2.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        selectedPoint?.let { pt ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$primaryLabel: ${ReportStrings.formatRupees(pt.primaryValueRupees, currency, language)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor
                        )
                        Text(
                            text = "$secondaryLabel: ${ReportStrings.formatRupees(pt.secondaryValueRupees, currency, language)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveSingleBarChart(
    points: List<TrendBucketPoint>,
    seriesLabel: String,
    currency: CurrencyOption,
    language: ReportLanguage,
    selectedBucketKey: String?,
    onSelectBucket: (TrendBucketPoint?) -> Unit,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    if (points.isEmpty()) {
        Text(
            text = ReportStrings.forLanguage(language).noRecordsMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val maxVal = remember(points) { points.maxOf { it.primaryValueRupees }.coerceAtLeast(1L) }
    val selectedPoint = points.firstOrNull { it.key == selectedBucketKey }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val slotW = size.width / points.size.coerceAtLeast(1).toFloat()
                                val idx = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                                onSelectBucket(points[idx])
                            }
                        }
                ) {
                    val count = points.size.coerceAtLeast(1)
                    val slotW = size.width / count.toFloat()
                    val chartBottom = size.height - 6.dp.toPx()
                    val chartTop = 8.dp.toPx()
                    val usableH = (chartBottom - chartTop).coerceAtLeast(16f)

                    for (step in 0..2) {
                        val y = chartTop + (usableH / 2f) * step
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    points.forEachIndexed { idx, pt ->
                        val barW = (slotW * 0.52f).coerceIn(6.dp.toPx(), 28.dp.toPx())
                        val left = idx * slotW + (slotW - barW) / 2f
                        val h = ((pt.primaryValueRupees.coerceAtLeast(0L).toFloat() / maxVal.toFloat()) * usableH)
                            .coerceAtLeast(if (pt.primaryValueRupees > 0L) 4.dp.toPx() else 0f)
                        val color = if (selectedBucketKey == null || selectedBucketKey == pt.key) {
                            barColor
                        } else {
                            barColor.copy(alpha = 0.35f)
                        }
                        if (h > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, chartBottom - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val stride = if (points.size > 8) 3 else 1
                    points.forEachIndexed { idx, pt ->
                        Text(
                            text = if (idx % stride == 0 || idx == points.lastIndex) pt.label else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        selectedPoint?.let { pt ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pt.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "$seriesLabel: ${ReportStrings.formatRupees(pt.primaryValueRupees, currency, language)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = barColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveTrendLineChart(
    points: List<TrendBucketPoint>,
    seriesLabel: String,
    currency: CurrencyOption,
    language: ReportLanguage,
    selectedBucketKey: String?,
    onSelectBucket: (TrendBucketPoint?) -> Unit,
    modifier: Modifier = Modifier,
    lineColor: Color = LocalHisabKitabColors.current.income
) {
    if (points.isEmpty()) {
        Text(
            text = ReportStrings.forLanguage(language).noRecordsMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val minVal = remember(points) { points.minOf { it.primaryValueRupees }.coerceAtMost(0L) }
    val maxVal = remember(points) { points.maxOf { it.primaryValueRupees }.coerceAtLeast(minVal + 1L) }
    val selectedPoint = points.firstOrNull { it.key == selectedBucketKey }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val surfaceBg = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val stepX = if (points.size <= 1) size.width.toFloat() else size.width / (points.size - 1).toFloat()
                                val idx = ((offset.x / stepX) + 0.5f).toInt().coerceIn(0, points.lastIndex)
                                onSelectBucket(points[idx])
                            }
                        }
                ) {
                    val top = 12.dp.toPx()
                    val bottom = size.height - 12.dp.toPx()
                    val usableH = (bottom - top).coerceAtLeast(16f)
                    val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

                    for (i in 0..2) {
                        val y = top + (usableH / 2f) * i
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) size.width / 2f else (idx.toFloat() / (points.size - 1).toFloat()) * size.width
                        val ratio = ((pt.primaryValueRupees - minVal).toFloat() / span).coerceIn(0f, 1f)
                        val y = bottom - ratio * usableH
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(coords.first().x, bottom)
                            coords.forEach { lineTo(it.x, it.y) }
                            lineTo(coords.last().x, bottom)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEachIndexed { idx, ptOffset ->
                        val isSelected = points[idx].key == selectedBucketKey
                        drawCircle(
                            color = if (isSelected) lineColor else surfaceBg,
                            radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = ptOffset
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = ptOffset,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val stride = if (points.size > 8) 3 else 1
                    points.forEachIndexed { idx, pt ->
                        Text(
                            text = if (idx % stride == 0 || idx == points.lastIndex) pt.label else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        selectedPoint?.let { pt ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pt.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "$seriesLabel: ${ReportStrings.formatRupees(pt.primaryValueRupees, currency, language)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = lineColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Spacer(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
