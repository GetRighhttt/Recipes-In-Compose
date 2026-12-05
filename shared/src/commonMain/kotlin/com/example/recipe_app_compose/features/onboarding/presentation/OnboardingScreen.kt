package com.example.recipe_app_compose.features.onboarding.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.action_check
import com.example.recipe_app_compose.shared.generated.resources.action_chevron_forward
import com.example.recipe_app_compose.shared.generated.resources.action_shuffle
import com.example.recipe_app_compose.shared.generated.resources.action_book
import com.example.recipe_app_compose.shared.generated.resources.crumb_mark
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail
import com.example.recipe_app_compose.shared.generated.resources.cuisine_trail_stamp_collected
import com.example.recipe_app_compose.shared.generated.resources.metadata_public
import com.example.recipe_app_compose.shared.generated.resources.next
import com.example.recipe_app_compose.shared.generated.resources.onboarding_back
import com.example.recipe_app_compose.shared.generated.resources.onboarding_brand
import com.example.recipe_app_compose.shared.generated.resources.onboarding_collect_description
import com.example.recipe_app_compose.shared.generated.resources.onboarding_collect_label
import com.example.recipe_app_compose.shared.generated.resources.onboarding_collect_tip
import com.example.recipe_app_compose.shared.generated.resources.onboarding_collect_title
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_france
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_greece
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_india
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_italy
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_japan
import com.example.recipe_app_compose.shared.generated.resources.onboarding_country_mexico
import com.example.recipe_app_compose.shared.generated.resources.onboarding_destinations
import com.example.recipe_app_compose.shared.generated.resources.onboarding_discover_description
import com.example.recipe_app_compose.shared.generated.resources.onboarding_discover_label
import com.example.recipe_app_compose.shared.generated.resources.onboarding_discover_tip
import com.example.recipe_app_compose.shared.generated.resources.onboarding_discover_title
import com.example.recipe_app_compose.shared.generated.resources.onboarding_example_progress
import com.example.recipe_app_compose.shared.generated.resources.onboarding_nearby
import com.example.recipe_app_compose.shared.generated.resources.onboarding_page_description
import com.example.recipe_app_compose.shared.generated.resources.onboarding_passport
import com.example.recipe_app_compose.shared.generated.resources.onboarding_recipe_name
import com.example.recipe_app_compose.shared.generated.resources.onboarding_recipe_origin
import com.example.recipe_app_compose.shared.generated.resources.onboarding_save
import com.example.recipe_app_compose.shared.generated.resources.onboarding_save_description
import com.example.recipe_app_compose.shared.generated.resources.onboarding_save_label
import com.example.recipe_app_compose.shared.generated.resources.onboarding_save_tip
import com.example.recipe_app_compose.shared.generated.resources.onboarding_save_title
import com.example.recipe_app_compose.shared.generated.resources.onboarding_saved_note
import com.example.recipe_app_compose.shared.generated.resources.onboarding_start
import com.example.recipe_app_compose.shared.generated.resources.skip
import com.example.recipe_app_compose.ui.theme.exploreTypography
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class Page(
    val eyebrow: StringResource,
    val title: StringResource,
    val description: StringResource,
    val tip: StringResource,
) {
    Discover(Res.string.onboarding_discover_label, Res.string.onboarding_discover_title,
        Res.string.onboarding_discover_description, Res.string.onboarding_discover_tip),
    Collect(Res.string.onboarding_collect_label, Res.string.onboarding_collect_title,
        Res.string.onboarding_collect_description, Res.string.onboarding_collect_tip),
    Save(Res.string.onboarding_save_label, Res.string.onboarding_save_title,
        Res.string.onboarding_save_description, Res.string.onboarding_save_tip),
}

@Composable
fun OnboardingScreen(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val pages = Page.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val current = pager.currentPage
    val last = current == pages.lastIndex
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    fun show(index: Int) {
        scope.launch {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
                pager.scrollToPage(index)
            } else {
                pager.animateScrollToPage(index)
            }
        }
    }

    OnboardingBackHandler(enabled = current > 0) { show(current - 1) }
    MaterialTheme(typography = exploreTypography()) {
        Scaffold(modifier.fillMaxSize()) { padding ->
            Column(
                Modifier.padding(padding).widthIn(max = 480.dp).fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(Res.drawable.crumb_mark), null, Modifier.size(22.dp))
                        Text(stringResource(Res.string.onboarding_brand),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, lineHeight = 21.sp))
                    }
                    if (!last) TextButton(onClick = onFinished) { Text(stringResource(Res.string.skip), fontSize = 15.sp, fontWeight = FontWeight.Normal) }
                }
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { index ->
                    OnboardingSlide(pages[index])
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { show(current - 1) }, enabled = current > 0,
                        modifier = Modifier.alpha(if (current > 0) 1f else 0f)
                            .then(if (current == 0) Modifier.clearAndSetSemantics {} else Modifier)) {
                        Text(stringResource(Res.string.onboarding_back), fontSize = 15.sp, fontWeight = FontWeight.Normal)
                    }
                    Row {
                        pages.forEachIndexed { index, _ ->
                            val label = stringResource(Res.string.onboarding_page_description, index + 1, pages.size)
                            IconButton(onClick = { show(index) }, modifier = Modifier.semantics {
                                contentDescription = label
                                selected = current == index
                            }) {
                                Box(Modifier.size(if (current == index) 22.dp else 7.dp, 7.dp)
                                    .background(if (current == index) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                            }
                        }
                    }
                    Text("${current + 1} / ${pages.size}", style = MaterialTheme.typography.labelMedium)
                }
                Button(onClick = { if (last) onFinished() else show(current + 1) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(contentColor = if (dark) Color(0xFF521A12) else Color.White)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (last) Res.string.onboarding_start else Res.string.next),
                            fontSize = 15.sp)
                        Icon(painterResource(Res.drawable.action_chevron_forward), null, Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSlide(page: Page) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 12.dp),
    ) {
        Text(stringResource(page.eyebrow).uppercase(), color = colors.primary,
            style = type.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.9.sp))
        Text(stringResource(page.title), modifier = Modifier.padding(top = 6.dp).semantics { heading() },
            style = type.headlineMedium.copy(fontSize = 26.sp, lineHeight = 30.sp))
        Text(stringResource(page.description), modifier = Modifier.padding(top = 10.dp),
            style = type.bodyLarge.copy(fontSize = 13.sp, lineHeight = 19.sp), color = colors.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().padding(top = 22.dp).heightIn(min = 242.dp),
            contentAlignment = Alignment.Center) {
            when (page) {
                Page.Discover -> Passport()
                Page.Collect -> StampSheet()
                Page.Save -> RecipeCard()
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(when (page) {
                Page.Discover -> Res.drawable.action_shuffle
                Page.Collect -> Res.drawable.action_book
                Page.Save -> Res.drawable.onboarding_nearby
            }), null, Modifier.size(18.dp), tint = colors.primary)
            Text(stringResource(page.tip), style = type.bodyLarge.copy(fontSize = 13.sp, lineHeight = 19.sp), color = colors.onSurfaceVariant)
        }
    }
}

private val stampCountries = listOf(
    Res.string.onboarding_country_italy, Res.string.onboarding_country_mexico,
    Res.string.onboarding_country_japan, Res.string.onboarding_country_france,
    Res.string.onboarding_country_india, Res.string.onboarding_country_greece,
)
private val flags = listOf("🇮🇹", "🇲🇽", "🇯🇵")

@Composable
private fun Passport() {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val paper = passportPaper(dark)
    val ink = colors.onSurface
    Surface(shape = RoundedCornerShape(20.dp), color = paper, contentColor = ink) {
        Column(Modifier.fillMaxWidth().padding(10.dp)
            .border(1.dp, ink.copy(alpha = .15f), RoundedCornerShape(13.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.onboarding_passport).uppercase(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp))
                Icon(painterResource(Res.drawable.metadata_public), null, Modifier.size(16.dp))
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                flags.forEachIndexed { index, flag ->
                    val shape = RoundedCornerShape(22.dp)
                    Column(
                        Modifier.weight(1f).rotate(listOf(-7f, 3f, 8f)[index])
                            .background(if (index == 0) colors.surfaceContainerLow else paper, shape)
                            .border(1.dp, ink.copy(alpha = .3f), shape).padding(vertical = 12.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(flag, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
                        Text(stringResource(stampCountries[index]),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
                            color = if (index == 0) colors.onSurface else ink, textAlign = TextAlign.Center)
                    }
                }
            }
            HorizontalDivider(color = ink.copy(alpha = .22f))
            Text(stringResource(Res.string.onboarding_destinations),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal),
                color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun StampSheet() {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.cuisine_trail), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp))
                Text(stringResource(Res.string.onboarding_example_progress),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal),
                    color = colors.onSurfaceVariant)
            }
            repeat(2) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    repeat(3) { col ->
                        val index = row * 3 + col
                        Column(Modifier.weight(1f).heightIn(min = 54.dp)
                            .background(if (index == 0) colors.primary.copy(alpha = 0.12f) else Color.Transparent, CircleShape)
                            .border(1.dp, if (index == 0) colors.primary else colors.outlineVariant, CircleShape)
                            .padding(vertical = 7.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (index == 0) flags[0] else "+",
                                color = if (index == 0) colors.primary else colors.onSurfaceVariant, fontSize = 17.sp,
                                modifier = Modifier.clearAndSetSemantics {})
                            Text(stringResource(stampCountries[index]),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal),
                                color = if (index == 0) colors.primary else colors.onSurfaceVariant,
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(Res.drawable.action_check), null, Modifier.size(15.dp), tint = colors.primary)
                Text(stringResource(Res.string.cuisine_trail_stamp_collected, stringResource(stampCountries[0])),
                    color = colors.primary, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, lineHeight = 16.sp))
            }
        }
    }
}

@Composable
private fun RecipeCard() {
    val colors = MaterialTheme.colorScheme
    val paper = passportPaper(colors.background.luminance() < 0.5f)
    Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)) {
        Box(Modifier.matchParentSize().rotate(4f)
            .background(paper, RoundedCornerShape(20.dp)))
        Surface(Modifier.fillMaxWidth(), color = colors.surfaceContainerLow,
            shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.onboarding_recipe_origin).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp))
                    Icon(painterResource(Res.drawable.onboarding_save), null, Modifier.size(20.dp), tint = colors.primary)
                }
                Box(Modifier.align(Alignment.CenterHorizontally).size(104.dp)
                    .background(paper, CircleShape), contentAlignment = Alignment.Center) {
                    Text("🍝", fontSize = 58.sp, modifier = Modifier.clearAndSetSemantics {})
                }
                Text(stringResource(Res.string.onboarding_recipe_name), style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(Res.drawable.action_check), null, Modifier.size(15.dp), tint = colors.primary)
                    Text(stringResource(Res.string.onboarding_saved_note), color = colors.primary,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, lineHeight = 16.sp))
                }
            }
        }
    }
}

private fun passportPaper(dark: Boolean): Color =
    if (dark) Color(0xFF423321) else Color(0xFFF2DEB5)
