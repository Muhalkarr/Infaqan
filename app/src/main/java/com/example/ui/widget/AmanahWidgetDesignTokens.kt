package com.example.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity

internal fun buildWidgetLaunchIntent(context: Context, destination: String): Intent {
    return Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("NAVIGATE_TO", destination)
    }
}

internal fun launchScreenAction(context: Context, destination: String): Action {
    return actionStartActivity(buildWidgetLaunchIntent(context, destination))
}

@Composable
internal fun WidgetOuterCard(
    palette: AmanahWidgetThemePalette,
    onCardClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val outerRadius = palette.cornerRadiusDp.dp
    val innerRadius = (palette.cornerRadiusDp - 2).coerceAtLeast(8).dp
    val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(palette.border))
            .cornerRadius(outerRadius)
            .padding(1.2.dp)
            .clickable(onCardClick)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surface))
                .cornerRadius(innerRadius)
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start,
            content = content
        )
    }
}

@Composable
internal fun WidgetBadgePill(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    isTactical: Boolean,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action? = null
) {
    val base = modifier
        .background(ColorProvider(backgroundColor))
        .cornerRadius(if (isTactical) 6.dp else 10.dp)
        .padding(horizontal = 7.dp, vertical = 3.dp)
    val finalModifier = if (onClick != null) base.clickable(onClick) else base

    Box(
        modifier = finalModifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = if (isTactical) FontFamily.Monospace else FontFamily.SansSerif
            ),
            maxLines = 1
        )
    }
}

@Composable
internal fun WidgetActionButton(
    label: String,
    backgroundColor: Color,
    textColor: Color,
    isTactical: Boolean,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    borderColor: Color? = null
) {
    val radius = if (isTactical) 8.dp else 12.dp
    if (borderColor != null) {
        Box(
            modifier = modifier
                .background(ColorProvider(borderColor))
                .cornerRadius(radius)
                .padding(1.dp)
                .clickable(onClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(backgroundColor))
                    .cornerRadius((radius.value - 1f).coerceAtLeast(6f).dp)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        color = ColorProvider(textColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (isTactical) FontFamily.Monospace else FontFamily.SansSerif
                    ),
                    maxLines = 1
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .background(ColorProvider(backgroundColor))
                .cornerRadius(radius)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .clickable(onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(textColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (isTactical) FontFamily.Monospace else FontFamily.SansSerif
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun WidgetSegmentedProgressBar(
    ratio: Float,
    fillColor: Color,
    trackColor: Color,
    isTactical: Boolean,
    totalSegments: Int = 10,
    barHeight: Dp = 6.dp
) {
    val filledSegments = (ratio.coerceIn(0f, 1f) * totalSegments).toInt().coerceIn(0, totalSegments)
    val segRadius = if (isTactical) 2.dp else 4.dp
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalSegments) {
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(barHeight)
                    .background(ColorProvider(if (i < filledSegments) fillColor else trackColor))
                    .cornerRadius(segRadius)
            ) {}
            if (i < totalSegments - 1) {
                Spacer(modifier = GlanceModifier.width(3.dp))
            }
        }
    }
}
