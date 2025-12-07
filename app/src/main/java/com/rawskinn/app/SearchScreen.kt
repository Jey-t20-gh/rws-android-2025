package com.rawskinn.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.rawskinn.app.AuthViewModel
import com.rawskinn.app.model.Product
import com.rawskinn.app.viewmodel.CartViewModel
import com.rawskinn.app.viewmodel.ProductViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    navController: NavController,
    cartViewModel: CartViewModel = viewModel(),
    viewModel: ProductViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    
    // Observe products and search results from ViewModel
    val products by viewModel.products.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Observe auth state for cart functionality
    val authState by authViewModel.authState.collectAsState()

    // Initialize cart observation based on auth state
    LaunchedEffect(authViewModel, cartViewModel) {
        cartViewModel.initialize(authViewModel)
    }

    // Observe cart item count for badge (real-time updates)
    val cartItemCount by cartViewModel.cartItemCount.collectAsState()
    
    // Filter products based on search query using ViewModel's search function
    val searchResults = remember(searchQuery, products) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            viewModel.searchProducts(searchQuery)
        }
    }
    
    // Sample categories for popular searches
    val popularCategories = listOf(
        "Serums",
        "Eye Care", "Masks", "Cleansers"
    )
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text("Search") 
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
                        selected = item == BottomNavItem.Search,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            indicatorColor = Color(0xFFC2185B),
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        ),
                        onClick = {
                            when (item) {
                                is BottomNavItem.Home -> navController.navigate("home")
                                is BottomNavItem.Favorites -> navController.navigate("favorites")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
        ) {
            // Search Bar
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearch = { focusManager.clearFocus() },
                focusRequester = focusRequester,
                modifier = Modifier.padding(16.dp)
            )
            
            if (searchQuery.isBlank()) {
                // Show popular searches when not searching
                Text(
                    text = "Popular Searches",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
                
                // Popular search categories
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularCategories.forEach { category ->
                        CategoryChip(
                            text = category,
                            onClick = { 
                                searchQuery = category
                                focusManager.clearFocus()
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Featured Categories",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )

                // Featured categories from Firestore data
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val featuredCategories = listOf(
                        "Serums",
                        "Cleansers",
                        "Masks",
                        "Eye Care",
                        "Sunscreen",
                        "Combos"
                    )

                    featuredCategories.forEach { category ->
                        CategoryChip(
                            text = category,
                            onClick = {
                                searchQuery = category
                                focusManager.clearFocus()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                /*Text(
                    text = "Popular Products",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )

                // Featured products from Firestore data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val featuredProducts = listOf(
                        "The Glow Trio",
                        "Bio-Retinol Age Defying Firming Serum",
                        "UV Defence Gel Sunscreen SPF 50+",
                        "Pore Refining Face Serum",
                        "Brightening Face Cleanser"
                    )

                    items(featuredProducts) { productName ->
                        PopularProductChip(
                            text = productName,
                            onClick = {
                                searchQuery = productName
                                focusManager.clearFocus()
                            }
                        )
                    }
                }*/
            } else {
                // Show loading state
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    // Show search results
                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No products found for \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Gray,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResults) { product ->
                                SearchResultItem(
                                    product = product,
                                    onClick = {
                                        navController.navigate("product/${product.id}")
                                    },
                                    onAddToCart = {
                                        if (product.id.isNotEmpty()) {
                                            cartViewModel.addToCart(product, 1)
                                        }
                                    }
                                )
                                Divider()
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color.Gray
            )
        },
        placeholder = {
            Text(
                "Search Products",
                color = Color.Gray
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { onSearch() }
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color(0xFFFEDCE7),
            unfocusedContainerColor = Color(0xFFFEDCE7)
        ),
        /*colors = TextFieldDefaults.colors(
            containerColor = Color(0xFFF5F5F5),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),*/
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
    )
    
    // Request focus when the screen is first shown
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}

@Composable
private fun PopularProductChip(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFE3F2FD), // Light blue background for products
        modifier = Modifier.padding(2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF1976D2), // Blue text for products
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun CategoryChip(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFECADB),
        modifier = Modifier.padding(4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Black,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SearchResultItem(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Product Image
        if (product.imageUrls.isNotEmpty()) {
            AsyncImage(
                model = product.imageUrls.first(),
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5F5F5))
            )
        } else {
            // Placeholder if no image
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5F5F5))
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Product Details
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (product.isOnSale && product.salePrice != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${product.salePrice.toInt()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFE91E63),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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

        // Add to Cart Button
        Button(
            onClick = onAddToCart,
            modifier = Modifier
                .height(32.dp)
                .width(80.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE91E63),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text("Add", fontSize = 10.sp)
        }
    }
}