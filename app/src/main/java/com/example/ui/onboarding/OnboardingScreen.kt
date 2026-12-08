package com.example.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalLittleDaysAccents
import kotlinx.coroutines.launch

private data class OnboardingPage(
  val title: String,
  val body: String,
  val imageRes: Int,
)

@Composable
fun OnboardingScreen(
  onFinishOnboarding: () -> Unit,
) {
  val accents = LocalLittleDaysAccents.current
  val pages =
    listOf(
      OnboardingPage(
        title = stringResource(R.string.onboarding_title_1),
        body = stringResource(R.string.onboarding_body_1),
        imageRes = R.drawable.img_onboarding_welcome,
      ),
      OnboardingPage(
        title = stringResource(R.string.onboarding_title_2),
        body = stringResource(R.string.onboarding_body_2),
        imageRes = R.drawable.img_empty_day,
      ),
      OnboardingPage(
        title = stringResource(R.string.onboarding_title_3),
        body = stringResource(R.string.onboarding_body_3),
        imageRes = R.drawable.img_onboarding_welcome,
      ),
    )

  val pagerState = rememberPagerState(pageCount = { pages.size })
  val scope = rememberCoroutineScope()

  val tokens = com.example.ui.theme.LocalDesignTokens.current

  com.example.ui.components.LittleDaysBackdrop {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
          onClick = onFinishOnboarding,
          modifier = Modifier.testTag("onboarding_skip_button"),
        ) {
          Text("Skip")
        }
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).widthIn(max = 600.dp),
      ) { pageIndex ->
        val page = pages[pageIndex]
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Image(
            painter = painterResource(id = page.imageRes),
            contentDescription = page.title,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(tokens.cardCornerRadius)),
          )
          Spacer(modifier = Modifier.height(28.dp))
          Text(
            text = page.title,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = page.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 24.dp),
      ) {
        repeat(pages.size) { idx ->
          val selected = pagerState.currentPage == idx
          Box(
            modifier =
              Modifier.size(width = if (selected) 24.dp else 8.dp, height = 8.dp)
                .clip(CircleShape)
                .background(
                  if (selected) tokens.accent
                  else tokens.cardBorder
                )
          )
        }
      }

      Button(
        onClick = {
          if (pagerState.currentPage < pages.lastIndex) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
          } else {
            onFinishOnboarding()
          }
        },
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 600.dp)
            .height(54.dp)
            .testTag("onboarding_continue_button"),
        shape = RoundedCornerShape(tokens.buttonCornerRadius),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tokens.buttonPrimaryBg,
            contentColor = tokens.buttonPrimaryFg,
          ),
      ) {
        Text(
          text =
            if (pagerState.currentPage == pages.lastIndex) "Begin Your Day" else "Continue",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}
