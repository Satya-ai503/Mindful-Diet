package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FitVerdict
import com.example.ui.AppDestination
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FitAdjustAmber
import com.example.ui.theme.FitAdjustContainer
import com.example.ui.theme.FitCheckContainer
import com.example.ui.theme.FitCheckRed
import com.example.ui.theme.FitGoodContainer
import com.example.ui.theme.FitGoodGreen

@Composable
fun MindfulBottomNav(
    currentDestination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    onQuickLogClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomEnd
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Tab 1: Home
            NavigationBarItem(
                selected = currentDestination == AppDestination.HOME,
                onClick = { onNavigate(AppDestination.HOME) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == AppDestination.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                        contentDescription = strings.navHome
                    )
                },
                label = { Text(strings.navHome) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("nav_home")
            )

            // Tab 2: Meals
            NavigationBarItem(
                selected = currentDestination == AppDestination.MEALS,
                onClick = { onNavigate(AppDestination.MEALS) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == AppDestination.MEALS) Icons.Filled.Restaurant else Icons.Outlined.Restaurant,
                        contentDescription = strings.navMeals
                    )
                },
                label = { Text(strings.navMeals) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("nav_meals")
            )

            // Tab 3: Nutri Guide
            NavigationBarItem(
                selected = currentDestination == AppDestination.AI_STUDIO,
                onClick = { onNavigate(AppDestination.AI_STUDIO) },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = strings.navNutriGuide,
                        tint = if (currentDestination == AppDestination.AI_STUDIO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = { Text(strings.navNutriGuide, maxLines = 1, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("nav_ai_studio")
            )

            // Tab 4: Progress
            NavigationBarItem(
                selected = currentDestination == AppDestination.PROGRESS,
                onClick = { onNavigate(AppDestination.PROGRESS) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == AppDestination.PROGRESS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                        contentDescription = strings.navProgress
                    )
                },
                label = { Text(strings.navProgress) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("nav_progress")
            )

            // Tab 5: Profile
            NavigationBarItem(
                selected = currentDestination == AppDestination.PROFILE,
                onClick = { onNavigate(AppDestination.PROFILE) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == AppDestination.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                        contentDescription = strings.navProfile
                    )
                },
                label = { Text(strings.navProfile) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("nav_profile")
            )
        }

        // Floating Quick-Log Button above BottomBar on Home and Meals
        if (currentDestination == AppDestination.HOME || currentDestination == AppDestination.MEALS) {
            FloatingActionButton(
                onClick = onQuickLogClick,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .padding(bottom = 92.dp, end = 16.dp)
                    .size(52.dp)
                    .testTag("btn_quick_log_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Quick Log Meal",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun FoodFitBadge(
    verdict: FitVerdict,
    modifier: Modifier = Modifier,
    statusLabelOverride: String? = null
) {
    val strings = LocalAppStrings.current
    val (bgColor, textColor, icon, defaultLabel) = when (verdict) {
        FitVerdict.GOOD_FIT -> Quadruple(
            FitGoodContainer,
            FitGoodGreen,
            Icons.Default.CheckCircle,
            strings.goodFitBadge
        )
        FitVerdict.COULD_ADJUST -> Quadruple(
            FitAdjustContainer,
            FitAdjustAmber,
            Icons.Default.Tune,
            strings.couldAdjustBadge
        )
        FitVerdict.CHECK_FIRST -> Quadruple(
            FitCheckContainer,
            FitCheckRed,
            Icons.Default.Warning,
            strings.checkFirstBadge
        )
    }
    val label = statusLabelOverride?.takeIf { it.isNotBlank() } ?: defaultLabel

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun MacroPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun SimpleDailyBarChart(
    data: List<Pair<String, Float>>,
    target: Float?,
    barColor: Color,
    modifier: Modifier = Modifier,
    unit: String = "kcal"
) {
    val strings = LocalAppStrings.current
    if (data.isEmpty()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(if (strings.language == AppLanguage.HINDI) "अभी कोई रुझान रिकॉर्ड उपलब्ध नहीं है।" else "No trend records available yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val maxVal = ((data.maxOfOrNull { it.second } ?: 100f).coerceAtLeast(target ?: 100f) * 1.15f).coerceAtLeast(50f)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { item ->
                val ratio = (item.second / maxVal).coerceIn(0.04f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (item.second > 0) "${item.second.toInt()}" else "-",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .fillMaxHeight(ratio)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (item.second > 0) barColor else barColor.copy(alpha = 0.2f))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.first,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

data class InteractiveBarPoint(
    val dateString: String,
    val label: String,
    val value: Float?,
    val hasRecord: Boolean,
    val isPartial: Boolean = false
)

@Composable
fun InteractiveSevenDayBarChart(
    points: List<InteractiveBarPoint>,
    selectedDate: String,
    target: Float?,
    barColor: Color,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    if (points.isEmpty()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (strings.language == AppLanguage.HINDI) "अभी कोई रुझान रिकॉर्ड उपलब्ध नहीं है।" else "No trend records available yet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxRecorded = points.mapNotNull { it.value }.maxOrNull() ?: 0f
    val maxVal = (maxRecorded.coerceAtLeast(target ?: 0f) * 1.15f).coerceAtLeast(100f)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { pt ->
                val isSelected = pt.dateString == selectedDate
                val numeric = pt.value ?: 0f
                val ratio = if (!pt.hasRecord) 0.04f else (numeric / maxVal).coerceIn(0.08f, 1f)
                val valueLabel = when {
                    !pt.hasRecord -> "—"
                    pt.value == null -> "?"
                    else -> "${pt.value.toInt()}${if (pt.isPartial) "*" else ""}"
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) barColor.copy(alpha = 0.14f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.5.dp, barColor) else null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectDate(pt.dateString) }
                        .testTag("chart_bar_${pt.dateString}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = valueLabel,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(
                                        when {
                                            !pt.hasRecord -> barColor.copy(alpha = 0.16f)
                                            isSelected -> barColor
                                            else -> barColor.copy(alpha = 0.72f)
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pt.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) barColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
