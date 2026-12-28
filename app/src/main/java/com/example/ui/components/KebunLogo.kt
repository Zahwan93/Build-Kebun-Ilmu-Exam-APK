package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ExamConstants

@Composable
fun KebunLogoBadge(
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(size * 0.28f),
    backgroundColor: Color = Color.White,
    borderColor: Color = Color.White.copy(alpha = 0.35f),
    borderWidth: Dp = 1.5.dp,
    innerPadding: Dp = 4.dp,
    elevation: Dp = 0.dp,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .size(size)
            .border(width = borderWidth, color = borderColor, shape = shape),
        shape = shape,
        color = backgroundColor,
        shadowElevation = elevation,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(ExamConstants.BRAND_LOGO_URL)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Image(
                        painter = painterResource(R.drawable.ic_kebun_ilmu_foreground_1798426847051),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                },
                error = {
                    Image(
                        painter = painterResource(R.drawable.ic_kebun_ilmu_foreground_1798426847051),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                },
            )
        }
    }
}
