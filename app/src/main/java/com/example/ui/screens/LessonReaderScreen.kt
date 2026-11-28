package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AudioDisabledNoticeStrip
import com.example.ui.components.BrandTopBar
import com.example.ui.components.CompletedStatusBadge
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProvenanceExpandableCard
import com.example.ui.components.toArabicIndicDigits
import com.example.ui.theme.StagingBannerBg
import com.example.ui.theme.StagingBannerBorder
import com.example.ui.theme.StagingBannerText
import com.example.ui.viewmodel.LessonReaderUiState

@Composable
fun LessonReaderScreen(
    uiState: LessonReaderUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onMarkCompleted: () -> Unit,
    onIncreaseFont: () -> Unit,
    onDecreaseFont: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BrandTopBar(
                showBackButton = true,
                onBackClick = onBackClick,
                backTestTag = "reader_back_button",
                trailingContent = {
                    if (uiState is LessonReaderUiState.Success) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecreaseFont,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("font_decrease_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextDecrease,
                                    contentDescription = stringResource(R.string.font_decrease_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onIncreaseFont,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("font_increase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextIncrease,
                                    contentDescription = stringResource(R.string.font_increase_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState is LessonReaderUiState.Success) {
                LessonReaderBottomBar(
                    currentPageIndex = uiState.currentPageIndex,
                    totalPages = uiState.lesson.pages.size.coerceAtLeast(1),
                    isCompleted = uiState.isCompleted,
                    onPrevPage = { onGoToPage(uiState.currentPageIndex - 1) },
                    onNextPage = { onGoToPage(uiState.currentPageIndex + 1) },
                    onMarkCompleted = onMarkCompleted
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (uiState) {
                is LessonReaderUiState.Loading -> LoadingStateView()
                is LessonReaderUiState.Error -> ErrorStateView(
                    message = uiState.messageAr,
                    onRetry = onRetry
                )
                is LessonReaderUiState.Success -> LessonReaderBody(state = uiState)
            }
        }
    }
}

@Composable
private fun LessonReaderBody(
    state: LessonReaderUiState.Success
) {
    val lesson = state.lesson
    val page = lesson.pages.getOrNull(state.currentPageIndex)
    val scaledBodySize = (18f * state.fontScale).sp
    val scaledLineHeight = (31f * state.fontScale).sp

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = StagingBannerBg,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, StagingBannerBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "منطقة تجريبية: هذا المحتوى هيكلي مبدئي قيد المراجعة، وليس نص الكتاب الرسمي.",
                style = MaterialTheme.typography.labelMedium,
                color = StagingBannerText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lesson.titleAr,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (state.isCompleted) {
                Spacer(modifier = Modifier.width(8.dp))
                CompletedStatusBadge()
            }
        }

        AudioDisabledNoticeStrip(noticeText = lesson.audioAvailability.noticeAr)

        if (page != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = page.headingAr,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = page.printedPageRef,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = page.bodyAr,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = scaledBodySize,
                            lineHeight = scaledLineHeight
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("lesson_page_body")
                    )
                }
            }
        }

        ProvenanceExpandableCard(
            stableId = lesson.stableId,
            status = lesson.verificationStatus,
            provenance = lesson.provenance,
            toggleTestTag = "lesson_provenance_toggle"
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun LessonReaderBottomBar(
    currentPageIndex: Int,
    totalPages: Int,
    isCompleted: Boolean,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val hasPrev = currentPageIndex > 0
    val hasNext = currentPageIndex < totalPages - 1
    val progressFraction = (currentPageIndex + 1).toFloat() / totalPages.toFloat()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "صفحة ${(currentPageIndex + 1).toArabicIndicDigits()} من ${totalPages.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("reader_page_indicator")
                )
                Text(
                    text = "تقدم القراءة محفوظ محلياً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrevPage,
                    enabled = hasPrev,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("prev_page_button")
                ) {
                    Text(text = stringResource(R.string.lesson_prev_page))
                }

                if (hasNext) {
                    Button(
                        onClick = onNextPage,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("next_page_button")
                    ) {
                        Text(text = stringResource(R.string.lesson_next_page))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onMarkCompleted,
                        enabled = !isCompleted,
                        modifier = Modifier
                            .weight(1.2f)
                            .minimumInteractiveComponentSize()
                            .testTag("complete_lesson_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCompleted) {
                                stringResource(R.string.lesson_completed_badge)
                            } else {
                                stringResource(R.string.lesson_complete_action)
                            }
                        )
                    }
                }
            }
        }
    }
}
