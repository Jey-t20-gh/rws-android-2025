package com.rawskinn.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview

data class OnboardingPage(
    val imageRes: Int,
    val title: String,
    val description: String
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit = {}
) {
    val pages = listOf(
        OnboardingPage(
            imageRes = R.drawable.img_7,
            title = "Welcome to RAW SKINN",
            description = "Discover clean, plant-based skincare made with love."
        ),
        OnboardingPage(
            imageRes = R.drawable.img_10,
            title = "Pure Ingredients",
            description = "Our products use only plant-derived and safe ingredients."
        ),
        OnboardingPage(
            imageRes = R.drawable.img_6,
            title = "Your Skin, Your Truth",
            description = "Experience transparency and care with every product."
        )
    )

    var pageIndex by remember { mutableStateOf(0) }
    val currentPage = pages[pageIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 35.dp)
            .background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(50.dp))

        // Center circular image
        Image(
            painter = painterResource(id = currentPage.imageRes),
            contentDescription = currentPage.title,
            modifier = Modifier
                .size(330.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        // Bottom section with text, dots, buttons
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 60.dp)
        ) {
            // Title
            Text(
                text = currentPage.title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = currentPage.description,
                fontSize = 18.sp,
                modifier = Modifier.padding(horizontal = 30.dp),
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Dot Indicators
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                pages.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (index == pageIndex) 12.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (index == pageIndex) Color(0xFFE91E63) else Color.Gray)
                    )
                    if (index != pages.lastIndex) {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Buttons
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp)
            ) {
                if (pageIndex > 0) {
                    Button(
                        onClick = { pageIndex-- },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE91E63)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back", fontSize = 18.sp,modifier = Modifier.padding(10.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (pageIndex < pages.lastIndex) {
                    Button(
                        onClick = { pageIndex++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE91E63)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next", color = Color(0xFFFFFFFF), fontSize = 18.sp,modifier = Modifier.padding(10.dp))
                    }
                } else {
                    Button(
                        onClick = onFinish,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE91E63)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Finish", fontSize = 18.sp,modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewOnboardingScreen() {
    OnboardingScreen()
}
