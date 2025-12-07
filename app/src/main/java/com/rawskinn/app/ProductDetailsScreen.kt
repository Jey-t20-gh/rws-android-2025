package com.rawskinn.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.rawskinn.app.model.Product
import com.rawskinn.app.model.Review
import com.rawskinn.app.ui.theme.RAWSKINNTheme
import com.rawskinn.app.viewmodel.CartViewModel
import com.rawskinn.app.viewmodel.ProductViewModel
import com.rawskinn.app.AuthState
import kotlinx.coroutines.delay

// Mock reviews helper - TODO: Replace with real reviews from Firestore after authentication
fun getMockReviews(productId: String): List<Review> {
    return listOf(
        Review(
            id = "rev_${productId}_001",
            productId = productId,
            userId = "user_001",
            userName = "Priya S.",
            rating = 5,
            comment = "Absolutely love this product! My skin feels amazing.",
            date = "2024-12-15",
            verified = true,
            helpful = 24
        ),
        Review(
            id = "rev_${productId}_002",
            productId = productId,
            userId = "user_002",
            userName = "Rahul M.",
            rating = 4,
            comment = "Great quality! Noticed visible results in 2 weeks.",
            date = "2024-12-10",
            verified = true,
            helpful = 18
        ),
        Review(
            id = "rev_${productId}_003",
            productId = productId,
            userId = "user_003",
            userName = "Ananya K.",
            rating = 5,
            comment = "Best purchase ever! Highly recommend to everyone.",
            date = "2024-12-05",
            verified = false,
            helpful = 12
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    navController: NavController,
    productId: String,
    viewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    // Observe auth state for cart functionality
    val authState by authViewModel.authState.collectAsState()

    // Get product from ViewModel
    val products by viewModel.products.collectAsState()
    val product = remember(productId, products) { 
        products.find { it.id == productId }
    }
    
    if (product == null) {
        // Show error state
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Product not found")
        }
        return
    }
    
    val scrollState = rememberScrollState()
    var selectedImageIndex by remember { mutableStateOf(0) }
    var quantity by remember { mutableStateOf(1) }

    // Get favorite status from AuthViewModel
    val isFavorite = remember(authState, productId) {
        when (authState) {
            is com.rawskinn.app.AuthState.Authenticated -> authViewModel.isFavorite(productId)
            else -> false
        }
    }

    // Initialize cart observation based on auth state
    LaunchedEffect(authViewModel, cartViewModel) {
        cartViewModel.initialize(authViewModel)
    }

    // Observe cart item count for badge
    val cartItemCount by cartViewModel.cartItemCount.collectAsState()
    
    // Get related products from ViewModel
    val relatedProducts = remember(product.relatedProductIds, products) {
        products.filter { it.id in product.relatedProductIds }
    }
    
    // Get mock reviews - TODO: Replace with real reviews after authentication
    val reviews = remember(productId) { getMockReviews(productId) }

    // Calculate average rating
    val averageRating = if (reviews.isNotEmpty()) {
        reviews.map { it.rating }.average()
    } else {
        0.0
    }
    
    // Calculate rating distribution
    val ratingDistribution = (5 downTo 1).map { star ->
        star to reviews.count { it.rating == star }
    }
    
    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Product Details",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black,
                    actionIconContentColor = Color.Black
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
            when (authState) {
                is com.rawskinn.app.AuthState.Authenticated -> {
                    // Show cart buttons for authenticated users
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .padding(bottom = 45.dp)
                            .background(Color.White)
                            .height(60.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = {
                                if (product.id.isNotEmpty()) {
                                    cartViewModel.addToCart(product, maxOf(1, quantity))
                                }
                                // Show success feedback
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFFE91E63)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFE91E63)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("ADD TO CART")
                        }

                        Button(
                            onClick = { /* Handle buy now */ },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE91E63),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("BUY NOW")
                        }
                    }
                }
                is com.rawskinn.app.AuthState.Unauthenticated -> {
                    // Show login prompt for unauthenticated users
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .padding(bottom = 45.dp)
                            .background(Color.White)
                            .height(60.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = { navController.navigate("login") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFE91E63)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFE91E63)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("SIGN IN")
                        }

                        Button(
                            onClick = { navController.navigate("signup") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE91E63),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("SIGN UP")
                        }
                    }
                }
                is com.rawskinn.app.AuthState.Loading -> {
                    // Show loading state
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .padding(bottom = 45.dp)
                            .background(Color.White)
                            .height(60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFFE91E63))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .background(Color.White)
        ) {
            // Main Product Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                if (product.imageUrls.isNotEmpty()) {
                    AsyncImage(
                        model = product.imageUrls[0],
                        contentDescription = "Product Image 1",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().padding(start = 18.dp,end = 18.dp)
                    )
                }
                
                // Favorite button
                if (authState is com.rawskinn.app.AuthState.Authenticated) {
                    IconButton(
                        onClick = { authViewModel.toggleFavorite(productId) },
                        modifier = Modifier
                            .padding(16.dp)
                            .background(Color.White.copy(alpha = 0.7f), CircleShape)
                            .size(40.dp)
                            .align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.Favorite,
                            contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                            tint = if (isFavorite) Color.Red else Color.Gray
                        )
                    }
                }
            }
            
            // Additional product images (2nd and 3rd)
            if (product.imageUrls.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Second image
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 4.dp)
                    ) {
                        AsyncImage(
                            model = product.imageUrls[1],
                            contentDescription = "Product Image 2",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    
                    // Third image or placeholder
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 4.dp)
                    ) {
                        if (product.imageUrls.size > 2) {
                            AsyncImage(
                                model = product.imageUrls[2],
                                contentDescription = "Product Image 3",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            
                            // Show +X more indicator if there are more than 3 images
                            if (product.imageUrls.size > 3) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .clickable { /* Handle click to view all images */ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${product.imageUrls.size - 3}",
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            // Placeholder if only 2 images
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.LightGray.copy(alpha = 0.3f))
                            )
                        }
                    }
                }
            }
            
            // Product Info Section
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Product Title
                Text(
                    product.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Short Description
                Text(
                    text = product.shortDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                // Size
                Text(
                    text = "Size",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Size chip
                Box(
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${product.size} ml",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                
                // Price
                Text(
                    text = "Price",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "₹${if (product.isOnSale && product.salePrice != null) product.salePrice.toInt() else product.price.toInt()}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = Color(0xFFE91E63),
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                if (product.isOnSale && product.salePrice != null) {
                    Text(
                        text = "₹${product.price.toInt()}",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = TextDecoration.LineThrough,
                            color = Color.Gray
                        ),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
                
                // Quantity
                Text(
                    text = "Quantity",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Quantity selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    IconButton(
                        onClick = { if (quantity > 1) quantity-- },
                        modifier = Modifier
                            .size(36.dp)
                            .border(1.dp, Color.Gray, RoundedCornerShape(4.dp))
                    ) {
                        Text("-", style = MaterialTheme.typography.titleMedium)
                    }
                    
                    Text(
                        text = "$quantity",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    
                    IconButton(
                        onClick = { if (quantity < 10) quantity++ },
                        modifier = Modifier
                            .size(36.dp)
                            .border(1.dp, Color.Gray, RoundedCornerShape(4.dp))
                    ) {
                        Text("+", style = MaterialTheme.typography.titleMedium)
                    }
                }
                
                // Subtotal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtotal",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = "₹${(if (product.isOnSale && product.salePrice != null) product.salePrice else product.price) * quantity}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE91E63)
                    )
                }
                
                Divider(modifier = Modifier.padding(vertical = 16.dp))
                
                // Customer Reviews
                Text(
                    text = "Customer Reviews",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                // Rating summary (using mock reviews)
                val displayRating = if (reviews.isNotEmpty()) {
                    reviews.map { it.rating }.average().toFloat()
                } else 4.5f // Default rating if no reviews
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    // Left column - Average rating
                    Column(
                        horizontalAlignment = CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = String.format("%.1f", displayRating),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            repeat(5) { index ->
                                Icon(
                                    imageVector = if (index < displayRating) Icons.Default.Star else Icons.Outlined.Star,
                                    contentDescription = "Rating",
                                    tint = if (index < displayRating) Color(0xFFFFC107) else Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        
                        Text(
                            text = "${reviews.size} reviews",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                    
                    // Right column - Rating breakdown
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp)
                    ) {
                        // Generate rating bars for 5 to 1 stars
                        (5 downTo 1).forEach { stars ->
                            val count = reviews.count { it.rating >= stars }
                            val percentage = if (reviews.isNotEmpty()) count.toFloat() / reviews.size else 0f
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$stars",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.width(16.dp)
                                )
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .padding(horizontal = 8.dp)
                                        .background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(percentage)
                                            .fillMaxHeight()
                                            .background(Color(0xFFFFC107), RoundedCornerShape(4.dp))
                                    )
                                }
                                
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.width(24.dp)
                                )
                            }
                        }
                    }
                }
                
                // Pairs Well With Section
                Text(
                    text = "Pairs Well With",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                
                // Related Products
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(relatedProducts) { relatedProduct ->
                        RelatedProductItem(
                            product = relatedProduct,
                            authViewModel = authViewModel,
                            onClick = {
                                navController.navigate("product/${relatedProduct.id}") {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
                
                // Add some bottom padding to account for the bottom bar
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun RelatedProductItem(
    product: Product,
    authViewModel: AuthViewModel,
    onClick: () -> Unit = {}
) {
    val authState by authViewModel.authState.collectAsState()
    val isFavorite = remember(authState, product.id) {
        when (authState) {
            is com.rawskinn.app.AuthState.Authenticated -> authViewModel.isFavorite(product.id)
            else -> false
        }
    }

    Column(
        modifier = Modifier
            .width(120.dp)
            .padding(4.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            if (product.imageUrls.isNotEmpty()) {
                AsyncImage(
                    model = product.imageUrls.first(),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Favorite button for related product
            if (authState is com.rawskinn.app.AuthState.Authenticated) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.Favorite,
                    contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                    tint = if (isFavorite) Color.Red else Color.Gray,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clickable { authViewModel.toggleFavorite(product.id) }
                )
            }

            // Sale badge
            if (product.isOnSale) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(Color.Red, RoundedCornerShape(bottomEnd = 4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SALE",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            product.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
        
        if (product.isOnSale && product.salePrice != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "₹${product.salePrice.toInt()}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFE91E63),
                        fontWeight = FontWeight.Bold
                    )
                )
                
                Text(
                    text = "₹${product.price.toInt()}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.Gray,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    modifier = Modifier.padding(start = 4.dp)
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