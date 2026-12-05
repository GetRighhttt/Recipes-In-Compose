package com.example.recipe_app_compose.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.inter_regular
import com.example.recipe_app_compose.shared.generated.resources.inter_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun exploreTypography(): Typography {
    val family = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    return AppTypography.copy(
        headlineMedium = AppTypography.headlineMedium.copy(fontFamily = family, fontSize = 28.sp, lineHeight = 34.sp),
        titleLarge = AppTypography.titleLarge.copy(fontFamily = family),
        bodyLarge = AppTypography.bodyLarge.copy(fontFamily = family),
        bodyMedium = AppTypography.bodyMedium.copy(fontFamily = family),
        bodySmall = AppTypography.bodySmall.copy(fontFamily = family),
        labelLarge = AppTypography.labelLarge.copy(fontFamily = family),
        labelMedium = AppTypography.labelMedium.copy(fontFamily = family),
    )
}
