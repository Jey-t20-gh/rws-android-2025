package com.rawskinn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.FirebaseApp
import com.rawskinn.app.ui.theme.RAWSKINNTheme
import com.rawskinn.app.viewmodel.CartViewModel
import com.rawskinn.app.viewmodel.ProductViewModel
import com.rawskinn.app.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Firebase
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        
        enableEdgeToEdge()
        setContent {
            RAWSKINNTheme {
                val navController = rememberNavController()
                Surface(
                    color = Color(0xFFF8F3F2)
                ) {
                    AppNavHost(navController)
                }
            }
        }
    }
}


@Composable
fun AppNavHost(navController: NavHostController) {
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.authState.collectAsState()

    // Start with splash screen first
    val startDestination = "splash"

    NavHost(navController = navController, startDestination = startDestination) {
        composable("splash") { SplashScreen(navController) }
        composable("migration") {
            DataMigrationScreen(navController)
        }
        composable("onboarding") {
            OnboardingScreen(
                onFinish = {
                    navController.navigate("login") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }
        composable("login") {
            val authViewModel: AuthViewModel = viewModel()
            LoginScreen(
                navController = navController,
                onLoginClick = {
                    navController.navigate("home") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSignUpClick = {
                    navController.navigate("signup")
                },
                onGuestLogin = {
                    navController.navigate("home") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }
        composable("signup") {
            val authViewModel: AuthViewModel = viewModel()
            SignUpScreen(
                navController = navController,
                onBackClick = { navController.navigateUp() },
                onNextClick = {
                    navController.navigate("home") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }
        composable("home") {
            val authViewModel: AuthViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            HomeScreen(navController, authViewModel = authViewModel, cartViewModel = cartViewModel)
        }
        composable("products") {
            val productViewModel: ProductViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            val authViewModel: AuthViewModel = viewModel()
            ProductsScreen(navController, productViewModel, cartViewModel, authViewModel)
        }
        composable("search") {
            val cartViewModel: CartViewModel = viewModel()
            val authViewModel: AuthViewModel = viewModel()
            SearchScreen(navController, cartViewModel, authViewModel = authViewModel)
        }
        composable("profile") {
            val authViewModel: AuthViewModel = viewModel()
            ProfileScreen(navController, authViewModel)
        }
        composable("edit_profile") {
            val authViewModel: AuthViewModel = viewModel()
            EditProfileScreen(navController, authViewModel)
        }
        composable("favorites") {
            val authViewModel: AuthViewModel = viewModel()
            val productViewModel: ProductViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            FavoritesScreen(navController, authViewModel, productViewModel, cartViewModel)
        }
        composable("categories") {
            CategoriesScreen(navController)
        }
        composable("categoryProducts/{categoryId}/{categoryName}") { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            val productViewModel: ProductViewModel = viewModel()
            CategoryProductsScreen(
                navController = navController,
                categoryId = categoryId,
                categoryName = categoryName,
                viewModel = productViewModel
            )
        }
        composable("product/{productId}") { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: ""
            val authViewModel: AuthViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            ProductDetailsScreen(navController, productId, authViewModel = authViewModel, cartViewModel = cartViewModel)
        }
        composable("cart") {
            val authViewModel: AuthViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            val productViewModel: ProductViewModel = viewModel()
            CartScreen(navController, authViewModel, cartViewModel, productViewModel)
        }
        composable("personal_info") {
            PersonalInformationScreen(navController)
        }
        /*composable("payment_methods") {
            PaymentMethodsScreen(navController)
        }*/
        composable("addresses") {
            AddressesScreen(navController)
        }
        composable("order_history") {
            val authViewModel: AuthViewModel = viewModel()
            OrderHistoryScreen(navController, authViewModel)
        }
        composable("payment") {
            val authViewModel: AuthViewModel = viewModel()
            val cartViewModel: CartViewModel = viewModel()
            PaymentScreen(navController, authViewModel, cartViewModel)
        }
    }
}
