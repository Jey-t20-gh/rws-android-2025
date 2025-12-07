package com.rawskinn.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.rawskinn.app.AuthViewModel
import com.rawskinn.app.viewmodel.CartViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel()
) {
    val context = LocalContext.current
    var isProcessingPayment by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.background(Color(0xffffffff)),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Payment",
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
                    navigationIconContentColor = Color.Black
                )
            )
        },
        containerColor = Color(0xffffffff)
    ) { paddingValues ->
        // Main Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Business Name
            /*Text(
                text = "RAWSKINN",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )*/

            Spacer(modifier = Modifier.padding(10.dp))

            // Amount Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, bottom = 24.dp, end = 30.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9C8D9)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Amount to Pay",
                        fontSize = 16.sp,
                        color = Color(0xFFE91E63)
                    )
                    Text(
                        text = "₹%.2f".format(550.50f),  // todo : amount to be retrieved from cart screen
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE91E63),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // QR Code
            Card(
                modifier = Modifier
                    .size(250.dp)
                    .padding(vertical = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Replace R.drawable.qr_code with your actual QR code resource
                    Image(
                        painter = painterResource(id = R.drawable.qr_code),
                        contentDescription = "Payment QR Code",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            // Transaction Details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Transaction ID",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = generateRandomQRCodeText(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.padding(10.dp))

            // Payment Status (Optional)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, bottom = 24.dp, end = 30.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9C8D9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color(0xFFE91E63),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Waiting for payment...",
                        fontSize = 16.sp,
                        color = Color(0xFFE91E63)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Complete Payment Button
            Button(
                onClick = {
                    if (!isProcessingPayment) {
                        isProcessingPayment = true
                        // Create order from cart and clear cart
                        authViewModel.createOrderFromCart()

                        // Show success message and navigate to home
                        android.widget.Toast.makeText(
                            context,
                            "Payment completed successfully!",
                            android.widget.Toast.LENGTH_LONG
                        ).show()

                        // Navigate to home after a short delay to ensure order is processed
                        navController.navigate("home") {
                            popUpTo("cart") { inclusive = true }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, end = 30.dp)
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isProcessingPayment) Color.Gray else Color(0xFFE91E63),
                    contentColor = Color.White
                ),
                enabled = !isProcessingPayment
            ) {
                if (isProcessingPayment) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processing...")
                } else {
                    Text(
                        "Complete Payment",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            /*Text(
                text = "Payment will be processed securely",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.Gray,
                    fontSize = 12.sp
                ),
                textAlign = TextAlign.Center
            )*/
        }
    }
}

fun generateRandomQRCodeText(prefix: String = "TXN-", length: Int = 10): String {
    val allowedChars = ('A'..'Z') + ('0'..'9')
    val randomPart = (1..(length - prefix.length))
        .map { allowedChars.random() }
        .joinToString("")
    return prefix + randomPart
}
