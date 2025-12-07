package com.rawskinn.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.rawskinn.app.AuthState
import com.rawskinn.app.AuthViewModel
import com.rawskinn.app.model.Product
import com.rawskinn.app.viewmodel.CartViewModel
import com.rawskinn.app.viewmodel.ProductViewModel

data class CartItemWithDetails(
    val product: Product,
    val quantity: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel(),
    productViewModel: ProductViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsState()
    val isLoading by cartViewModel.isLoading.collectAsState()
    val error by cartViewModel.error.collectAsState()
    val products by productViewModel.products.collectAsState()

    // Initialize cart
    LaunchedEffect(authViewModel, cartViewModel) {
        cartViewModel.initialize(authViewModel)
    }

    // Get cart items from embedded system
    val cartItems = when (authState) {
        is AuthState.Authenticated -> {
            val user = (authState as AuthState.Authenticated).user
            user.cartItems
        }
        else -> emptyMap()
    }

    // Get product IDs from cart
    val productIds = cartItems.keys.toList()

    // Get full product details for cart items
    val cartProducts = productViewModel.getProductsByIds(productIds)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Cart",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black,
                    actionIconContentColor = Color.Black
                )
            )
        }
    ) { paddingValues ->
        when (authState) {
            is AuthState.Unauthenticated -> {
                // Show login prompt for unauthenticated users
                UnauthenticatedCartView(navController)
            }
            is AuthState.Authenticated -> {
                // Show cart content for authenticated users
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF8F3F2))
                        .padding(paddingValues)
                ) {
                    if (isLoading) {
                        // Loading state
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFFE91E63))
                        }
                    } else if (error != null) {
                        // Error state
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Error loading cart",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.Red
                                )
                                Text(
                                    text = error!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                                Button(
                                    onClick = { cartViewModel.refreshCart() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE91E63)
                                    )
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    } else {
                        if (cartItems.isEmpty()) {
                            // Empty cart state
                            EmptyCartView(navController)
                        } else {
                            // Cart with items - combine cart data with product details
                            val cartItemList = cartItems.mapNotNull { (productId, itemData) ->
                                // Find product details
                                val product = cartProducts.find { it.id == productId }
                                if (product != null) {
                                    // Create cart item with full product details
                                    CartItemWithDetails(
                                        product = product,
                                        quantity = (itemData["quantity"] as? Number)?.toInt() ?: 1
                                    )
                                } else null
                            }

                            if (cartItemList.isEmpty()) {
                                EmptyCartView(navController)
                            } else {
                                // Cart with items
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(Color.White)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Cart Items
                                    items(cartItemList) { cartItemWithDetails ->
                                        CartItemCard(
                                            cartItemWithDetails = cartItemWithDetails,
                                            onIncrease = {
                                                cartViewModel.addToCart(cartItemWithDetails.product, 1)
                                            },
                                            onDecrease = {
                                                if (cartItemWithDetails.quantity > 1) {
                                                    cartViewModel.updateItemQuantity(cartItemWithDetails.product.id, cartItemWithDetails.quantity - 1)
                                                } else {
                                                    cartViewModel.removeFromCart(cartItemWithDetails.product.id)
                                                }
                                            },
                                            onRemove = {
                                                cartViewModel.removeFromCart(cartItemWithDetails.product.id)
                                            }
                                        )
                                    }

                                    // Summary Section
                                    item {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            "Summary",
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            ),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )

                                        val totalAmount = cartItemList.sumOf { it.product.price * it.quantity }
                                        val safeTotalAmount = maxOf(0.0, totalAmount)

                                        SummaryRow("Subtotal", "₹${"%.2f".format(safeTotalAmount)}")
                                        SummaryRow("Shipping", "₹50.00")
                                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                                        SummaryRow("Total", "₹${"%.2f".format(safeTotalAmount + 50.00)}", true)
                                    }

                                    // Discount Code Section
                                    item {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        var discountCode by remember { mutableStateOf("") }
                                        OutlinedTextField(
                                            value = discountCode,
                                            onValueChange = { discountCode = it },
                                            label = { Text("Discount Code") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp)),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFFE91E63),
                                                unfocusedBorderColor = Color(0xFFE91E63),
                                                cursorColor = Color(0xFFE91E63),
                                                unfocusedLabelColor = Color(0xFFF8407F),
                                                focusedLabelColor = Color(0xFFE91E63)
                                            )
                                        )
                                    }

                                    // Checkout Button
                                    item {
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Button(
                                            onClick = { navController.navigate("payment") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFE91E63),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Text(
                                                "Proceed to Checkout",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is AuthState.Loading -> {
                // Show loading while checking auth
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFE91E63))
                }
            }
        }
    }
}

@Composable
fun UnauthenticatedCartView(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F3F2))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.ShoppingCart,
            contentDescription = "Cart requires login",
            tint = Color(0xFFE91E63),
            modifier = Modifier.size(80.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Sign in to view your cart",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.Black
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Create an account or sign in to view and manage your cart items.",
            style = MaterialTheme.typography.bodyLarge.copy(
                color = Color.Gray,
                fontSize = 16.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Buttons to navigate to auth
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { navController.navigate("login") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFE91E63)
                )
            ) {
                Text("Sign In")
            }

            Button(
                onClick = { navController.navigate("signup") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE91E63)
                )
            ) {
                Text("Sign Up")
            }
        }
    }
}

@Composable
fun EmptyCartView(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Empty cart image placeholder
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ShoppingCart,
                contentDescription = "Empty Cart",
                modifier = Modifier.size(60.dp),
                tint = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Your cart is empty",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.Black
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Looks like you haven't added anything to your cart yet. Start shopping to fill it up!",
            style = MaterialTheme.typography.bodyLarge.copy(
                color = Color.Gray,
                fontSize = 16.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Button to navigate to products
        Button(
            onClick = { navController.navigate("products") },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE91E63),
                contentColor = Color.White
            )
        ) {
            Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = "Go to Products"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Browse Products",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun CartItemCard(
    cartItemWithDetails: CartItemWithDetails,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Image
            AsyncImage(
                model = cartItemWithDetails.product.imageUrls.firstOrNull(),
                contentDescription = cartItemWithDetails.product.name,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Product Details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    cartItemWithDetails.product.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )

                Text(
                    "₹${"%.2f".format(cartItemWithDetails.product.price)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color(0xFFE91E63),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Quantity Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Quantity selector
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecrease,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "Decrease quantity",
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = cartItemWithDetails.quantity.toString(),
                        modifier = Modifier.width(24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
                    )

                    IconButton(
                        onClick = onIncrease,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Increase quantity",
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

