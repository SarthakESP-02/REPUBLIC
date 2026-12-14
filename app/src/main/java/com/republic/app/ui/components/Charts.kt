package com.republic.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.republic.app.ui.theme.TextTertiary

/**
 * Interactive line chart backed by Vico. Callers pass real measurements only.
 * An empty or single-value series shows a clear unavailable state instead of a fake line.
 */
@Composable
fun RepublicLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    showAxes: Boolean = true,
    emptyText: String = "No readings available",
) {
    if (values.size < 2) {
        ChartPlaceholder(text = emptyText, height = height, modifier = modifier)
        return
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values) {
        modelProducer.runTransaction { lineSeries { series(values) } }
    }
    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(),
                startAxis = if (showAxes) VerticalAxis.rememberStart() else null,
                bottomAxis = if (showAxes) HorizontalAxis.rememberBottom() else null,
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(height),
        )
    }
}

@Composable
fun RepublicColumnChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    showAxes: Boolean = true,
    emptyText: String = "No data available",
) {
    if (values.isEmpty() || values.all { it <= 0f }) {
        ChartPlaceholder(text = emptyText, height = height, modifier = modifier)
        return
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values) {
        modelProducer.runTransaction { columnSeries { series(values) } }
    }
    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(),
                startAxis = if (showAxes) VerticalAxis.rememberStart() else null,
                bottomAxis = if (showAxes) HorizontalAxis.rememberBottom() else null,
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(height),
        )
    }
}

@Composable
private fun ChartPlaceholder(text: String, height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
    }
}
