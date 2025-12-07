package com.rawskinn.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.rawskinn.app.model.Category
import com.rawskinn.app.viewmodel.CategoryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    navController: NavController = rememberNavController(),
    viewModel: CategoryViewModel = viewModel()
) {
    // Observe categories from ViewModel
    val categories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFFE91E63),
                contentColor = Color.White
            ) {
                val navItems = listOf(
                    BottomNavItem.Home,
                    BottomNavItem.Categories,
                    BottomNavItem.Search,
                    BottomNavItem.Favorites,
                    BottomNavItem.Profile
                )

                navItems.forEach { item ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = Color.White
                            )
                        },
                        label = {
                            Text(
                                text = item.title,
                                color = Color.White
                            )
                        },
                        selected = item == BottomNavItem.Categories,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            indicatorColor = Color(0xFFC2185B),
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        ),
                        onClick = {
                            when (item) {
                                is BottomNavItem.Search -> navController.navigate("search")
                                is BottomNavItem.Home -> navController.navigate("home")
                                is BottomNavItem.Profile -> navController.navigate("profile")
                                is BottomNavItem.Favorites -> navController.navigate("favorites")
                                else -> { /* Do nothing for other items */ }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        CategoriesContent(
            categories = categories,
            isLoading = isLoading,
            error = error,
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun CategoriesContent(
    categories: List<Category>,
    isLoading: Boolean,
    error: String?,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    // Separate categories into main categories and concerns
    val mainCategories = categories.filter {
        it.name !in listOf(
            "Acne",
            "Age Defying",
            "Normal Skin",
            "Dry Skin",
            "Oily Skin",
            "Pigmentation",
            "Sensitive Skin"
        )
    }
    val skinConcerns = categories.filter {
        it.name in listOf(
            "Acne",
            "Age Defying",
            "Normal Skin",
            "Dry Skin",
            "Oily Skin",
            "Pigmentation",
            "Sensitive Skin"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(15.dp)
            .padding(top = 24.dp, bottom = 20.dp)
            .then(modifier)
    ) {
        if (isLoading) {
            // Loading state
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (error != null) {
            // Error state
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Error: $error",
                        color = Color.Red,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Categories loaded: ${categories.size}",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        } else {
            // Debug: Show how many categories loaded
            if (categories.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No categories found in Firestore",
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Check if categories collection exists and has data",
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            } else {
                // Title
                Text(
                    text = "Shop By Category",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Categories Grid - First Section
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    mainCategories.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { category ->
                                CategoryCard(
                                    category = category,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        navController.navigate("categoryProducts/${category.id}/${category.name}")
                                    }
                                )
                            }
                            // Add an empty box if the row has only one item to maintain grid alignment
                            if (rowItems.size == 1) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.padding(50.dp))

                /*Text(
                    text = "Shop By Concern",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    modifier = Modifier.padding(bottom = 16.dp)
                )*/

                // Concerns Grid - Second Section
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    skinConcerns.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { category ->
                                CategoryCard(
                                    category = category,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        navController.navigate("categoryProducts/${category.id}/${category.name}")
                                    }
                                )
                            }
                            // Add an empty box if the row has only one item to maintain grid alignment
                            if (rowItems.size == 1) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

            }
        }
    }
}

@Composable
fun CategoryCard(
    category: Category,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(85.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFAFAFA), // Light gray background
            contentColor = Color.Black
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Image
            Box(
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(8.dp)), // White background
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = category.imageUrl,
                    contentDescription = category.name,
                    modifier = Modifier.size(50.dp),
                    contentScale = ContentScale.Crop, // Fill completely without space
                    // Simple placeholder - remove the complex string conversion
                    placeholder = rememberVectorPainter(Icons.Default.FavoriteBorder)
                )
            }

            Spacer(modifier = Modifier.size(8.dp))

            // Category Name
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
