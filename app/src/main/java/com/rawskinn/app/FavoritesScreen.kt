package com.rawskinn.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.rawskinn.app.viewmodel.CartViewModel
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.rawskinn.app.AuthViewModel
import com.rawskinn.app.viewmodel.ProductViewModel
import com.rawskinn.app.AuthState
import com.rawskinn.app.model.Product
import com.rawskinn.app.ui.theme.RAWSKINNTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel(),
    productViewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsState()
    val products by productViewModel.products.collectAsState()

    // Initialize cart observation based on auth state
    LaunchedEffect(authViewModel, cartViewModel) {
        cartViewModel.initialize(authViewModel)
    }

    // Observe cart item count for badge
    val cartItemCount by cartViewModel.cartItemCount.collectAsState()

    // Get favorite product IDs from AuthViewModel
    val favoriteProductIds = remember(authState) {
        when (authState) {
            is AuthState.Authenticated -> {
                (authState as AuthState.Authenticated).user.favorites.map { it["productId"] as String }
            }
            else -> emptyList()
        }
    }

    // Get actual favorite products
    val favoriteProducts = remember(favoriteProductIds, products) {
        products.filter { it.id in favoriteProductIds }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "My Favorites", 
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black,
                    actionIconContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                ),
                actions = {
                    BadgedBox(
                        modifier = Modifier.padding(end = 8.dp),
                        badge = {
                            val safeCartCount = maxOf(0, cartItemCount)
                            if (safeCartCount > 0) {
                                Badge { Text(safeCartCount.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { navController.navigate("cart") }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                        }
                    }
                }
            )
        },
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
                        selected = item == BottomNavItem.Favorites,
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
                                is BottomNavItem.Categories -> navController.navigate("categories")
                                else -> { /* Do nothing for other items */ }
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->

        if (favoriteProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (authState) {
                    is AuthState.Authenticated -> {
                        Text(
                            text = "No favorites yet.\nStart adding some products to your favorites!",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    }
                    is AuthState.Unauthenticated -> {
                        Text(
                            text = "Sign in to view your favorites!",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    }
                    else -> {
                        Text(
                            text = "Loading favorites...",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    }
                }
            }
        } else {

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                items(favoriteProducts) { product ->
                    FavoriteProductItem(
                        product = product,
                        authViewModel = authViewModel,
                        onClick = {
                            navController.navigate("product/${product.id}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FavoriteProductItem(
    product: Product,
    authViewModel: AuthViewModel,
    onClick: () -> Unit
) {
    val authState by authViewModel.authState.collectAsState()
    val isFavorite = remember(authState, product.id) {
        when (authState) {
            is AuthState.Authenticated -> authViewModel.isFavorite(product.id)
            else -> false
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.6f),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(8.dp)
        ) {
            // Product Image with heart button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8F3F2)),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUrls.isNotEmpty()) {
                    AsyncImage(
                        model = product.imageUrls.first(),
                        contentDescription = product.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                // Heart button for removing from favorites
                if (authState is AuthState.Authenticated) {
                    IconButton(
                        onClick = { authViewModel.toggleFavorite(product.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                            tint = if (isFavorite) Color.Red else Color.Gray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Product Name
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Price
            if (product.salePrice != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${product.salePrice.toInt()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFE91E63),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "₹${product.price.toInt()}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.Gray,
                            textDecoration = TextDecoration.LineThrough
                        )
                    )
                }
            } else {
                Text(
                    text = "₹${product.price.toInt()}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFE91E63),
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewFavoritesScreen() {
    RAWSKINNTheme {
        FavoritesScreen(
            navController = rememberNavController()
        )
    }
}
