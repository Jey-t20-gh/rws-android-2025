package com.rawskinn.app

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.semantics.Role
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.withTimeoutOrNull

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(
    navController: NavController,
    onBackClick: () -> Unit,
    onNextClick: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    var currentStep by remember { mutableStateOf(0) }
    val totalSteps = 4

    // Step 1: Basic Info
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Step 2: Profile Details
    var phoneNumber by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var selectedSkinType by remember { mutableStateOf("") }
    val skinTypes = listOf("Normal", "Dry", "Oily", "Combination", "Sensitive")
    var emailNotifications by remember { mutableStateOf(true) }
    var smsNotifications by remember { mutableStateOf(false) }
    var customPreferences by remember { mutableStateOf("") }

    // Step 3: Address Details (Automated)
    var addressLine1 by remember { mutableStateOf("") }
    var addressLine2 by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }

    // Location states
    var locationGranted by remember { mutableStateOf(false) }
    var isLocationLoading by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var showManualEntry by remember { mutableStateOf(false) }

    // Step 4: Terms
    var acceptTerms by remember { mutableStateOf(false) }
    var acceptPrivacy by remember { mutableStateOf(false) }

    val skinTypeOptions = skinTypes.map { it }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Account") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Progress Indicator
            LinearProgressIndicator(
                progress = (currentStep + 1).toFloat() / totalSteps,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                color = Color(0xFFE91E63)
            )

            // Step Title
            Text(
                text = when (currentStep) {
                    0 -> "Basic Information"
                    1 -> "Profile Details"
                    2 -> "Address Details"
                    3 -> "Terms & Conditions"
                    else -> ""
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                ),
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Step Content - Fixed height container with scrolling
            Box(
                modifier = Modifier
                    .weight(1f) // Take remaining space
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (currentStep) {
                    0 -> BasicInfoStep(
                        fullName = fullName,
                        onFullNameChange = { fullName = it },
                        email = email,
                        onEmailChange = { email = it },
                        password = password,
                        onPasswordChange = { password = it },
                        confirmPassword = confirmPassword,
                        onConfirmPasswordChange = { confirmPassword = it }
                    )

                    1 -> ProfileDetailsStep(
                        phoneNumber = phoneNumber,
                        onPhoneNumberChange = { phoneNumber = it },
                        dateOfBirth = dateOfBirth,
                        onDateOfBirthChange = { dateOfBirth = it },
                        selectedSkinType = selectedSkinType,
                        onSkinTypeSelected = { selectedSkinType = it },
                        skinTypeOptions = skinTypeOptions,
                        emailNotifications = emailNotifications,
                        onEmailNotificationsChange = { emailNotifications = it },
                        smsNotifications = smsNotifications,
                        onSmsNotificationsChange = { smsNotifications = it },
                        customPreferences = customPreferences,
                        onCustomPreferencesChange = { customPreferences = it }
                    )

                    2 -> {
                        val context = LocalContext.current
                        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                        val geocoder = Geocoder(context)

                        // Location permission launcher with automatic location fetch
                        val locationPermissionLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.RequestMultiplePermissions()
                        ) { permissions ->
                            val fineLocationGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
                            val coarseLocationGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

                            if (fineLocationGranted || coarseLocationGranted) {
                                locationGranted = true
                                isLocationLoading = true
                                locationError = null
                                
                                // Automatically fetch location after permission is granted
                                coroutineScope.launch {
                                    try {
                                        val location = withTimeoutOrNull(10000) { // 10 second timeout
                                            val locationRequest = com.google.android.gms.location.LocationRequest.create().apply {
                                                priority = if (fineLocationGranted) {
                                                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY
                                                } else {
                                                    com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY
                                                }
                                                interval = 10000
                                                fastestInterval = 5000
                                                numUpdates = 1
                                            }
                                            
                                            val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                                                override fun onLocationResult(locationResult: com.google.android.gms.location.LocationResult) {
                                                    locationResult.lastLocation?.let { location ->
                                                        // Location obtained
                                                        val addresses = geocoder.getFromLocation(
                                                            location.latitude, 
                                                            location.longitude, 
                                                            1
                                                        )
                                                        
                                                        if (addresses?.isNotEmpty() == true) {
                                                            val address = addresses[0]
                                                            addressLine1 = address.getAddressLine(0) ?: ""
                                                            city = address.locality ?: ""
                                                            state = address.adminArea ?: ""
                                                            pincode = address.postalCode ?: ""
                                                            showManualEntry = false
                                                        } else {
                                                            locationError = "Could not determine address from location"
                                                            showManualEntry = true
                                                        }
                                                    } ?: run {
                                                        locationError = "Could not get location. Please try again."
                                                        showManualEntry = true
                                                    }
                                                    isLocationLoading = false
                                                }
                                            }
                                            
                                            try {
                                                fusedLocationClient.requestLocationUpdates(
                                                    locationRequest,
                                                    locationCallback,
                                                    null
                                                ).await()
                                            } catch (e: Exception) {
                                                locationError = "Error fetching location: ${e.message}"
                                                showManualEntry = true
                                                isLocationLoading = false
                                            }
                                        }
                                        
                                        if (location == null) {
                                            locationError = "Location request timed out"
                                            showManualEntry = true
                                            isLocationLoading = false
                                        }
                                    } catch (e: Exception) {
                                        locationError = "Error: ${e.message}"
                                        showManualEntry = true
                                        isLocationLoading = false
                                    }
                                }
                            } else {
                                locationError = "Location permission is required for address auto-fill"
                                showManualEntry = true
                            }
                        }

                        // Check if we need to show manual entry or location UI
                        if (showManualEntry) {
                            ManualAddressEntry(
                                addressLine1 = addressLine1,
                                onAddressLine1Change = { addressLine1 = it },
                                addressLine2 = addressLine2,
                                onAddressLine2Change = { addressLine2 = it },
                                city = city,
                                onCityChange = { city = it },
                                state = state,
                                onStateChange = { state = it },
                                pincode = pincode,
                                onPincodeChange = { pincode = it },
                                landmark = landmark,
                                onLandmarkChange = { landmark = it },
                                onRetryLocation = {
                                    showManualEntry = false
                                    locationError = null
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            )
                        } else {
                            AddressDetailsStep(
                                onLocationRequest = {
                                    isLocationLoading = true
                                    locationError = null
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                isLocationLoading = isLocationLoading,
                                locationGranted = locationGranted,
                                locationError = locationError,
                                addressLine1 = addressLine1,
                                city = city,
                                state = state,
                                pincode = pincode,
                                onManualEntryClick = { showManualEntry = true }
                            )
                        }
                    }

                    3 -> TermsStep(
                        acceptTerms = acceptTerms,
                        onAcceptTermsChange = { acceptTerms = it },
                        acceptPrivacy = acceptPrivacy,
                        onAcceptPrivacyChange = { acceptPrivacy = it },
                        fullName = fullName,
                        email = email,
                        phoneNumber = phoneNumber,
                        selectedSkinType = selectedSkinType,
                        addressLine1 = addressLine1,
                        city = city,
                        state = state,
                        pincode = pincode
                    )
                }
            }

            // Navigation Buttons - Always visible at bottom
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back")
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Button(
                    onClick = {
                        when (currentStep) {
                            0 -> {
                                if (validateBasicInfo(fullName, email, password, confirmPassword)) {
                                    currentStep++
                                }
                            }
                            1 -> {
                                if (validateProfileDetails(phoneNumber, selectedSkinType)) {
                                    currentStep++
                                }
                            }
                            2 -> {
                                // For automated address, check if location was processed
                                if (addressLine1.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank()) {
                                    currentStep++
                                } else {
                                    // Location not yet processed, don't allow proceeding
                                }
                            }
                            3 -> {
                                if (acceptTerms && acceptPrivacy) {
                                    coroutineScope.launch {
                                        try {
                                            // Use AuthRepository for signup (includes new fields automatically)
                                            val result = com.rawskinn.app.repository.AuthRepository().signUp(
                                                email = email,
                                                password = password,
                                                name = fullName
                                            )

                                            result.onSuccess { firebaseUser ->
                                                // Update additional user data in Firestore
                                                val currentTime = com.google.firebase.Timestamp.now()
                                                val additionalData = mapOf(
                                                    "phoneNumber" to phoneNumber,
                                                    "profileImageUrl" to null,
                                                    "skinType" to selectedSkinType,
                                                    "preferences" to customPreferences,
                                                    "emailNotifications" to emailNotifications,
                                                    "smsNotifications" to smsNotifications,
                                                    "address" to mapOf(
                                                        "line1" to addressLine1,
                                                        "line2" to addressLine2,
                                                        "city" to city,
                                                        "state" to state,
                                                        "pincode" to pincode,
                                                        "landmark" to landmark
                                                    )
                                                )

                                                // Update user document with additional fields
                                                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                    .collection("users")
                                                    .document(firebaseUser.uid)
                                                    .update(additionalData)
                                                    .await()

                                                // Show success message and navigate
                                                Toast.makeText(context, "Account created successfully!", Toast.LENGTH_SHORT).show()
                                                // Refresh user data in ViewModels
                                                authViewModel.refreshUserData()
                                                onNextClick()

                                            }.onFailure { exception ->
                                                Toast.makeText(context, "Signup failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                                            }

                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Signup failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (currentStep == 2 && (addressLine1.isBlank() || city.isBlank() || state.isBlank() || pincode.isBlank())) {
                            Color.Gray // Disable button until location is processed
                        } else {
                            Color(0xFFE91E63)
                        }
                    ),
                    enabled = !(currentStep == 2 && (addressLine1.isBlank() || city.isBlank() || state.isBlank() || pincode.isBlank()))
                ) {
                    Text(
                        when (currentStep) {
                            totalSteps - 1 -> "Create Account"
                            else -> "Next"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicInfoStep(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = fullName,
            onValueChange = onFullNameChange,
            label = { Text("Full Name") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("Confirm Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )
    }
}

@Composable
private fun ProfileDetailsStep(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    dateOfBirth: String,
    onDateOfBirthChange: (String) -> Unit,
    selectedSkinType: String,
    onSkinTypeSelected: (String) -> Unit,
    skinTypeOptions: List<String>,
    emailNotifications: Boolean,
    onEmailNotificationsChange: (Boolean) -> Unit,
    smsNotifications: Boolean,
    onSmsNotificationsChange: (Boolean) -> Unit,
    customPreferences: String,
    onCustomPreferencesChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp), // Add bottom padding for scrolling
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = onPhoneNumberChange,
            label = { Text("Phone Number (Optional)") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )

        OutlinedTextField(
            value = dateOfBirth,
            onValueChange = onDateOfBirthChange,
            label = { Text("Date of Birth (Optional)") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )

        Text(
            text = "Skin Type",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Column(modifier = Modifier.selectableGroup()) {
            skinTypeOptions.forEach { skinType ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = (skinType == selectedSkinType),
                            onClick = { onSkinTypeSelected(skinType) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = (skinType == selectedSkinType),
                        onClick = { onSkinTypeSelected(skinType) }
                    )
                    Text(
                        text = skinType,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Text(
            text = "Preferences",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FilterChip(
                selected = emailNotifications,
                onClick = { onEmailNotificationsChange(!emailNotifications) },
                label = { Text("Email Notifications") }
            )
            FilterChip(
                selected = smsNotifications,
                onClick = { onSmsNotificationsChange(!smsNotifications) },
                label = { Text("SMS Notifications") }
            )
        }

        // Reduced size text field to prevent overflow
        OutlinedTextField(
            value = customPreferences,
            onValueChange = onCustomPreferencesChange,
            label = { Text("Any specific preferences or concerns?") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp), // Fixed height instead of minLines/maxLines
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFE91E63),
                focusedLabelColor = Color(0xFFE91E63)
            )
        )
    }
}

@Composable
private fun AddressDetailsStep(
    onLocationRequest: () -> Unit,
    isLocationLoading: Boolean,
    locationGranted: Boolean,
    locationError: String?,
    addressLine1: String,
    city: String,
    state: String,
    pincode: String,
    onManualEntryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isLocationLoading) {
            // Show loading state
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 32.dp)
            ) {
                CircularProgressIndicator(
                    color = Color(0xFFE91E63),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Fetching your location...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Please wait while we determine your address",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        } else if (locationError != null) {
            // Show error state
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Error",
                    tint = Color.Red,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Couldn't get your location",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = locationError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onLocationRequest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Text("Try Again")
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onManualEntryClick) {
                    Text("Enter Address Manually")
                }
            }
        } else if (addressLine1.isNotBlank()) {
            // Show success state with address preview
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF0F8FF)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detected Address",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(
                            onClick = onLocationRequest,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh location"
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Display the detected address
                    Text(
                        text = addressLine1,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (addressLine1.isNotBlank()) {
                        Text(
                            text = "$city, $state $pincode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onManualEntryClick) {
                            Text("Edit Address")
                        }
                    }
                }
            }
        } else {
            // Initial state - request location permission
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = Color(0xFF2196F3),
                    modifier = Modifier.size(64.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Location Access Required",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "To automatically fill your shipping address, we need access to your location. This helps us provide faster delivery and better service.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Button(
                    onClick = onLocationRequest,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use My Current Location")
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                TextButton(
                    onClick = onManualEntryClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enter Address Manually")
                }
            }
        }
    }
}

@Composable
private fun ManualAddressEntry(
    addressLine1: String,
    onAddressLine1Change: (String) -> Unit,
    addressLine2: String,
    onAddressLine2Change: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    state: String,
    onStateChange: (String) -> Unit,
    pincode: String,
    onPincodeChange: (String) -> Unit,
    landmark: String,
    onLandmarkChange: (String) -> Unit,
    onRetryLocation: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Enter Your Address",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        
        OutlinedTextField(
            value = addressLine1,
            onValueChange = onAddressLine1Change,
            label = { Text("Address Line 1") },
            modifier = Modifier.fillMaxWidth()
        )
        
        OutlinedTextField(
            value = addressLine2,
            onValueChange = onAddressLine2Change,
            label = { Text("Address Line 2 (Optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = city,
                onValueChange = onCityChange,
                label = { Text("City") },
                modifier = Modifier.weight(1f)
            )
            
            OutlinedTextField(
                value = state,
                onValueChange = onStateChange,
                label = { Text("State") },
                modifier = Modifier.weight(1f)
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = pincode,
                onValueChange = {
                    if (it.length <= 6 && (it.isEmpty() || it.all { c -> c.isDigit() })) {
                        onPincodeChange(it)
                    }
                },
                label = { Text("Pincode") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        
        OutlinedTextField(
            value = landmark,
            onValueChange = onLandmarkChange,
            label = { Text("Landmark (Optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = onRetryLocation,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFF5F5F5),
                contentColor = Color.Black
            )
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = Color(0xFF2196F3)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Try Auto-Detecting Location Again")
        }
    }
}

@Composable
private fun TermsStep(
    acceptTerms: Boolean,
    onAcceptTermsChange: (Boolean) -> Unit,
    acceptPrivacy: Boolean,
    onAcceptPrivacyChange: (Boolean) -> Unit,
    // Pass all collected data for summary
    fullName: String,
    email: String,
    phoneNumber: String,
    selectedSkinType: String,
    addressLine1: String,
    city: String,
    state: String,
    pincode: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF5F5F5)
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Account Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Basic Information Summary
                Text(
                    text = "Basic Information:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text("Name: $fullName", style = MaterialTheme.typography.bodyMedium)
                Text("Email: $email", style = MaterialTheme.typography.bodyMedium)

                Spacer(modifier = Modifier.height(8.dp))

                // Profile Details Summary
                Text(
                    text = "Profile Details:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text("Phone: $phoneNumber", style = MaterialTheme.typography.bodyMedium)
                Text("Skin Type: $selectedSkinType", style = MaterialTheme.typography.bodyMedium)

                Spacer(modifier = Modifier.height(8.dp))

                // Address Details Summary
                Text(
                    text = "Shipping Address:",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text("Address: $addressLine1", style = MaterialTheme.typography.bodyMedium)
                Text("City: $city, $state $pincode", style = MaterialTheme.typography.bodyMedium)

                Text(
                    text = "Please review your information before creating your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = acceptTerms,
                onCheckedChange = onAcceptTermsChange
            )
            Text(
                text = "I accept the Terms and Conditions",
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = acceptPrivacy,
                onCheckedChange = onAcceptPrivacyChange
            )
            Text(
                text = "I accept the Privacy Policy",
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        if (!acceptTerms || !acceptPrivacy) {
            Text(
                text = "Please accept the terms to continue",
                color = Color.Red,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// Validation functions
private fun validateBasicInfo(
    fullName: String,
    email: String,
    password: String,
    confirmPassword: String
): Boolean {
    return fullName.isNotBlank() &&
           email.isNotBlank() &&
           password.length >= 6 &&
           password == confirmPassword
}

private fun validateProfileDetails(
    phoneNumber: String,
    selectedSkinType: String
): Boolean {
    return selectedSkinType.isNotBlank()
}

private fun validateAddressDetails(
    addressLine1: String,
    city: String,
    state: String,
    pincode: String
): Boolean {
    return addressLine1.isNotBlank() &&
           city.isNotBlank() &&
           state.isNotBlank() &&
           pincode.isNotBlank() &&
           pincode.length == 6
}

@Preview(showBackground = true)
@Composable
fun PreviewSignUpScreen() {
    SignUpScreen(
        navController = rememberNavController(),
        onBackClick = {},
        onNextClick = {}
    )
}
