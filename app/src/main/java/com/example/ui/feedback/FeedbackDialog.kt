package com.example.ui.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.FeedbackEntity
import com.example.ui.MainViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackDialog(
    viewModel: MainViewModel,
    initialTab: Int = 0, // 0: Community, 1: Submit Form
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val feedbacks by viewModel.feedbacks.collectAsState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
                .testTag("dialog_feedback")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.feedbackSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.feedbackSectionSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Navigation Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${strings.communityFeedbacksTab} (${feedbacks.size})",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        },
                        modifier = Modifier.testTag("tab_community_feedbacks")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = strings.shareFeedbackTab,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        },
                        modifier = Modifier.testTag("tab_submit_feedback")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> CommunityFeedbacksView(
                            feedbacks = feedbacks,
                            isHindi = isHindi,
                            onGoToSubmit = { selectedTab = 1 }
                        )
                        1 -> SubmitFeedbackForm(
                            viewModel = viewModel,
                            isHindi = isHindi,
                            onSuccess = { selectedTab = 0 }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityFeedbacksView(
    feedbacks: List<FeedbackEntity>,
    isHindi: Boolean,
    onGoToSubmit: () -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    val categories = listOf("All", "AI Nutrition", "Recipes & Cooking", "Food Assessment", "Feature Request")

    val filteredFeedbacks = remember(feedbacks, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") {
            feedbacks
        } else {
            feedbacks.filter { it.category.contains(selectedCategoryFilter, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter Chips
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            categories.forEach { cat ->
                val isSelected = selectedCategoryFilter == cat
                val displayCat = when (cat) {
                    "All" -> if (isHindi) "सभी" else "All"
                    "AI Nutrition" -> if (isHindi) "एआई पोषण" else "AI Nutrition"
                    "Recipes & Cooking" -> if (isHindi) "व्यंजन एवं पाककला" else "Recipes & Cooking"
                    "Food Assessment" -> if (isHindi) "खाद्य उपयुक्तता" else "Food Assessment"
                    "Feature Request" -> if (isHindi) "सुझाव / नई सुविधा" else "Feature Request"
                    else -> cat
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategoryFilter = cat },
                    label = { Text(displayCat, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        if (filteredFeedbacks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (isHindi) "अभी तक कोई प्रतिक्रिया नहीं मिली है।" else "No feedback found in this category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onGoToSubmit) {
                        Text(if (isHindi) "पहली प्रतिक्रिया दें" else "Be the first to share")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredFeedbacks, key = { it.id }) { item ->
                    FeedbackItemCard(item = item, isHindi = isHindi)
                }
            }
        }
    }
}

@Composable
private fun FeedbackItemCard(
    item: FeedbackEntity,
    isHindi: Boolean
) {
    val formattedDate = remember(item.timestamp) {
        try {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(item.timestamp))
        } catch (_: Exception) {
            ""
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Top Row: User Avatar, Name, Category, Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.userName.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                    }
                    Column {
                        Text(
                            text = item.userName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Category Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    val displayBadgeCat = when (item.category) {
                        "AI Nutrition" -> if (isHindi) "एआई पोषण" else "AI Nutrition"
                        "Recipes & Cooking" -> if (isHindi) "व्यंजन एवं पाककला" else "Recipes & Cooking"
                        "Food Assessment" -> if (isHindi) "खाद्य उपयुक्तता" else "Food Assessment"
                        "Diet Tracking" -> if (isHindi) "आहार ट्रैकिंग" else "Diet Tracking"
                        "Feature Request" -> if (isHindi) "सुझाव / नई सुविधा" else "Feature Request"
                        "Bug Report" -> if (isHindi) "समस्या रिपोर्ट" else "Bug Report"
                        else -> item.category
                    }
                    Text(
                        text = displayBadgeCat,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Star Rating Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(5) { starIndex ->
                    val isFilled = starIndex < item.rating
                    Icon(
                        imageVector = if (isFilled) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (isFilled) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                // Status tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (item.status) {
                        "Implemented" -> Color(0xFF10B981).copy(alpha = 0.16f)
                        "Planned" -> Color(0xFF3B82F6).copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                ) {
                    Text(
                        text = when (item.status) {
                            "Implemented" -> if (isHindi) "स्वीकृत एवं लागू" else "Implemented"
                            "Planned" -> if (isHindi) "योजना में शामिल" else "Planned"
                            else -> if (isHindi) "समीक्षाधीन" else "Under Review"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (item.status) {
                            "Implemented" -> Color(0xFF047857)
                            "Planned" -> Color(0xFF1D4ED8)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Title
            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Comment
            Text(
                text = item.comment,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitFeedbackForm(
    viewModel: MainViewModel,
    isHindi: Boolean,
    onSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    var rating by remember { mutableIntStateOf(5) }
    var selectedCategory by remember { mutableStateOf("AI Nutrition") }
    var title by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "AI Nutrition",
        "Recipes & Cooking",
        "Food Assessment",
        "Diet Tracking",
        "Feature Request",
        "Bug Report"
    )

    val ratingLabels = if (isHindi) {
        listOf("बुरा", "सामान्य", "अच्छा", "बहुत अच्छा", "उत्कृष्ट")
    } else {
        listOf("Poor", "Fair", "Good", "Very Good", "Excellent")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Rating Section
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = strings.feedbackRatingLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..5).forEach { starIndex ->
                    IconButton(
                        onClick = { rating = starIndex },
                        modifier = Modifier.size(36.dp).testTag("star_rating_$starIndex")
                    ) {
                        Icon(
                            imageVector = if (starIndex <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Rating $starIndex",
                            tint = if (starIndex <= rating) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = ratingLabels[(rating - 1).coerceIn(0, 4)],
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Category Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = strings.feedbackCategoryLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    val displayCat = when (cat) {
                        "AI Nutrition" -> if (isHindi) "एआई पोषण" else "AI Nutrition"
                        "Recipes & Cooking" -> if (isHindi) "व्यंजन एवं पाककला" else "Recipes & Cooking"
                        "Food Assessment" -> if (isHindi) "खाद्य उपयुक्तता" else "Food Assessment"
                        "Diet Tracking" -> if (isHindi) "आहार ट्रैकिंग" else "Diet Tracking"
                        "Feature Request" -> if (isHindi) "सुझाव / नई सुविधा" else "Feature Request"
                        "Bug Report" -> if (isHindi) "समस्या रिपोर्ट" else "Bug Report"
                        else -> cat
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = { Text(displayCat, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Title Field
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                formError = null
            },
            label = { Text(if (isHindi) "शीर्षक" else "Title") },
            placeholder = { Text(strings.feedbackTitleHint, fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_feedback_title"),
            shape = RoundedCornerShape(12.dp)
        )

        // Comment Field
        OutlinedTextField(
            value = comment,
            onValueChange = {
                comment = it
                formError = null
            },
            label = { Text(if (isHindi) "विस्तृत प्रतिक्रिया" else "Detailed Feedback") },
            placeholder = { Text(strings.feedbackCommentHint, fontSize = 12.sp) },
            minLines = 4,
            maxLines = 6,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_feedback_comment"),
            shape = RoundedCornerShape(12.dp)
        )

        // Error message if any
        formError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Submit Button
        Button(
            onClick = {
                if (comment.trim().length < 5) {
                    formError = if (isHindi) "कृपया कम से कम 5 अक्षरों की प्रतिक्रिया दर्ज करें।" else "Please enter at least 5 characters for your feedback."
                    return@Button
                }
                isSubmitting = true
                viewModel.submitFeedback(
                    category = selectedCategory,
                    rating = rating,
                    title = if (title.isBlank()) selectedCategory else title.trim(),
                    comment = comment.trim()
                ) { success ->
                    isSubmitting = false
                    if (success) {
                        onSuccess()
                    }
                }
            },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_submit_feedback")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(strings.submitFeedbackBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}
