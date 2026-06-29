package com.example.groceryapp

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.delay
import java.util.UUID

// ==========================================
// 1. Theme & Colors
// ==========================================
val PrimaryOrange = Color(0xFFFF6D00)
val SecondaryGreen = Color(0xFF00C853)
val BackgroundLight = Color(0xFFF8F9FA)
val SurfaceLight = Color(0xFFFFFFFF)
val BackgroundDark = Color(0xFF121212)
val SurfaceDark = Color(0xFF1E1E1E)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryOrange,
    secondary = SecondaryGreen,
    background = BackgroundLight,
    surface = SurfaceLight,
    onPrimary = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryOrange,
    secondary = SecondaryGreen,
    background = BackgroundDark,
    surface = SurfaceDark,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun SnackAppTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}

// ==========================================
// 2. Data Models & Mock Data
// ==========================================
data class Product(
    val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val imageUrl: String,
    val description: String
)

data class CartItem(val product: Product, var quantity: Int = 1)
data class Order(
    val id: String = "",
    val date: String = "",
    val total: Double = 0.0,
    val status: String = "Pending",
    val customerName: String = "",
    val customerPhone: String = "",
    val itemsSummary: String = ""
)

val categories = listOf("All", "Chips", "Soft Drinks", "Biscuits", "Chocolates", "Snacks")

val initialMockProducts = listOf(
    Product("1", "Classic Potato Chips", "Chips", 50.0, "https://images.unsplash.com/photo-1566478989037-eec170784d0b?auto=format&fit=crop&w=400&q=80", "Crispy, salty, and perfectly sliced potato chips."),
    Product("2", "Cola Soda", "Soft Drinks", 40.0, "https://images.unsplash.com/photo-1622483767028-3f66f32aef97?auto=format&fit=crop&w=400&q=80", "Refreshing carbonated cola drink. Best served cold."),
    Product("3", "Chocolate Chip Cookies", "Biscuits", 65.0, "https://images.unsplash.com/photo-1499636136210-6f4ee915583e?auto=format&fit=crop&w=400&q=80", "Delicious baked cookies packed with rich chocolate chips."),
    Product("4", "Milk Chocolate Bar", "Chocolates", 80.0, "https://images.unsplash.com/photo-1548907040-4baa42d10919?auto=format&fit=crop&w=400&q=80", "Smooth and creamy milk chocolate bar."),
    Product("5", "Caramel Popcorn", "Snacks", 120.0, "https://images.unsplash.com/photo-1585653040122-60e542c38d4a?auto=format&fit=crop&w=400&q=80", "Crunchy popcorn coated in sweet, buttery caramel."),
    Product("6", "Orange Juice", "Soft Drinks", 90.0, "https://images.unsplash.com/photo-1613478223719-2ab802602423?auto=format&fit=crop&w=400&q=80", "100% natural cold-pressed orange juice."),
    Product("7", "Spicy Nachos", "Chips", 60.0, "https://images.unsplash.com/photo-1513456852971-30c0b8199d4d?auto=format&fit=crop&w=400&q=80", "Corn tortilla chips with a fiery cheese and jalapeño flavor."),
    Product("8", "Gummy Bears", "Chocolates", 45.0, "https://images.unsplash.com/photo-1582058091505-f87a2e55a40f?auto=format&fit=crop&w=400&q=80", "Chewy, fruity, and colorful gummy candies.")
)

val mockOrders = listOf(
    Order("ORD-001", "12 Jun 2026", 245.0, "Delivered"),
    Order("ORD-002", "05 Jun 2026", 180.0, "Delivered"),
)

// ==========================================
// 3. User Preferences (Persistence)
// ==========================================
class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("SnackAppPrefs", Context.MODE_PRIVATE)

    var userName: String
        get() = prefs.getString("user_name", "Guest") ?: "Guest"
        set(value) = prefs.edit().putString("user_name", value).apply()

    var userPhone: String
        get() = prefs.getString("user_phone", "+91 ") ?: "+91 "
        set(value) = prefs.edit().putString("user_phone", value).apply()

    var darkModeEnabled: Boolean
        get() = prefs.getBoolean("dark_mode", false)
        set(value) = prefs.edit().putBoolean("dark_mode", value).apply()

    var savedAddresses: Set<String>
        get() = prefs.getStringSet("saved_addresses", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("saved_addresses", value).apply()
        
    var orderHistory: String
        get() = prefs.getString("order_history", "") ?: ""
        set(value) = prefs.edit().putString("order_history", value).apply()
        
    fun clearSession() {
        prefs.edit()
            .remove("user_name")
            .remove("user_phone")
            // Optionally could remove order history, but let's keep it tied to the device for now
            .apply()
    }
}

// ==========================================
// 4. ViewModel
// ==========================================
class SnackViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = UserPreferences(application)
    private val db = Firebase.firestore

    var cartItems = mutableStateListOf<CartItem>()
        private set

    var userName by mutableStateOf(prefs.userName)
    var userPhone by mutableStateOf(prefs.userPhone)
    var darkModeEnabled by mutableStateOf(prefs.darkModeEnabled)

    var savedAddresses = mutableStateListOf<String>().apply { 
        addAll(prefs.savedAddresses)
    }
    
    // Dynamic Product Database from Firestore
    var products = mutableStateListOf<Product>()
        private set
        
    var storePhoneNumber by mutableStateOf("+918918009155")
        private set

    var orders = mutableStateListOf<Order>()
        private set

    var isAdmin by mutableStateOf(false)

    init {
        listenToProducts()
        listenToOrders()
        listenToSettings()
    }

    private fun listenToProducts() {
        db.collection("products")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    products.clear()
                    for (doc in snapshot.documents) {
                        val product = Product(
                            id = doc.id,
                            name = doc.getString("name") ?: "",
                            category = doc.getString("category") ?: "",
                            price = doc.getDouble("price") ?: 0.0,
                            imageUrl = doc.getString("imageUrl") ?: "",
                            description = doc.getString("description") ?: ""
                        )
                        products.add(product)
                    }
                    // Update cart items if products changed
                    for (i in cartItems.indices) {
                        val cartItem = cartItems[i]
                        val updatedProduct = products.find { it.id == cartItem.product.id }
                        if (updatedProduct != null) {
                            cartItems[i] = cartItem.copy(product = updatedProduct)
                        }
                    }
                }
            }
    }

    private fun listenToSettings() {
        db.collection("settings").document("general")
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    val phone = snapshot.getString("storePhoneNumber")
                    if (phone != null) {
                        storePhoneNumber = phone
                    }
                }
            }
    }

    private fun listenToOrders() {
        db.collection("orders")
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null) {
                    val newOrders = mutableListOf<Order>()
                    for (doc in snapshot.documents) {
                        val order = doc.toObject(Order::class.java)
                        if (order != null) {
                            if (isAdmin || order.customerPhone == userPhone) {
                                newOrders.add(order)
                            }
                        }
                    }
                    orders.clear()
                    orders.addAll(newOrders.sortedByDescending { it.id })
                }
            }
    }

    fun saveProfile(name: String, phone: String) {
        userName = name
        userPhone = phone
        prefs.userName = name
        prefs.userPhone = phone
    }

    fun setDarkMode(enabled: Boolean) {
        darkModeEnabled = enabled
        prefs.darkModeEnabled = enabled
    }

    fun addAddress(address: String) {
        if (address.isNotBlank() && !savedAddresses.contains(address)) {
            savedAddresses.add(address)
            prefs.savedAddresses = savedAddresses.toSet()
        }
    }
    
    fun logout() {
        prefs.clearSession()
        userName = "Guest"
        userPhone = "+91 "
        isAdmin = false
        clearCart()
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        val existingItem = cartItems.find { it.product.id == product.id }
        if (existingItem != null) {
            val index = cartItems.indexOf(existingItem)
            cartItems[index] = existingItem.copy(quantity = existingItem.quantity + quantity)
        } else {
            cartItems.add(CartItem(product, quantity))
        }
    }

    fun updateQuantity(product: Product, newQuantity: Int) {
        if (newQuantity <= 0) {
            cartItems.removeAll { it.product.id == product.id }
        } else {
            val existingItem = cartItems.find { it.product.id == product.id }
            if (existingItem != null) {
                val index = cartItems.indexOf(existingItem)
                cartItems[index] = existingItem.copy(quantity = newQuantity)
            }
        }
    }

    fun getCartTotal(): Double {
        return cartItems.sumOf { it.product.price * it.quantity }
    }

    fun clearCart() {
        cartItems.clear()
    }
    
    fun addOrder(total: Double) {
        val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
        val date = sdf.format(java.util.Date())
        val id = "ORD-" + System.currentTimeMillis().toString().takeLast(6)
        
        val summary = cartItems.joinToString(", ") { "${it.quantity}x ${it.product.name}" }
        val order = Order(id, date, total, "Pending", userName, userPhone, summary)
        
        db.collection("orders").document(id).set(order)
    }
    
    // Admin Functions (Write to Firestore)
    fun addProduct(name: String, category: String, price: Double, imageUrl: String, description: String) {
        val newProductRef = db.collection("products").document()
        val productMap = hashMapOf(
            "name" to name,
            "category" to category,
            "price" to price,
            "imageUrl" to imageUrl,
            "description" to description
        )
        newProductRef.set(productMap)
    }
    
    fun editProduct(id: String, name: String, category: String, price: Double, imageUrl: String, description: String) {
        val productMap = hashMapOf<String, Any>(
            "name" to name,
            "category" to category,
            "price" to price,
            "imageUrl" to imageUrl,
            "description" to description
        )
        db.collection("products").document(id).update(productMap)
    }
    
    fun deleteProduct(id: String) {
        db.collection("products").document(id).delete()
    }
    
    fun updateOrderStatus(orderId: String, newStatus: String) {
        db.collection("orders").document(orderId).update("status", newStatus)
    }
    
    fun updateStorePhoneNumber(newPhone: String) {
        db.collection("settings").document("general").set(
            hashMapOf("storePhoneNumber" to newPhone),
            com.google.firebase.firestore.SetOptions.merge()
        )
    }
}

// ==========================================
// 5. Main Activity & Navigation
// ==========================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: SnackViewModel = viewModel()
            
            SnackAppTheme(darkTheme = viewModel.darkModeEnabled) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SnackAppNavigation(viewModel)
                }
            }
        }
    }
}

@Composable
fun SnackAppNavigation(viewModel: SnackViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") { SplashScreen(navController) }
        composable("home") { HomeScreen(navController, viewModel) }
        composable(
            "details/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId")
            val product = viewModel.products.find { it.id == productId }
            if (product != null) {
                ProductDetailsScreen(navController, viewModel, product)
            }
        }
        composable("cart") { CartScreen(navController, viewModel) }
        composable("checkout") { CheckoutScreen(navController, viewModel) }
        composable("profile") { ProfileScreen(navController, viewModel) }
        composable("history") { OrderHistoryScreen(navController, viewModel) }
        composable("settings") { SettingsScreen(navController, viewModel) }
        composable("addresses") { AddressesScreen(navController, viewModel) }
        composable("admin") { AdminDashboardScreen(navController, viewModel) }
    }
}

// ==========================================
// 6. Screens
// ==========================================

@Composable
fun SplashScreen(navController: NavController) {
    val scale = remember { androidx.compose.animation.core.Animatable(0f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(key1 = true) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessLow
            )
        )
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 800)
        )
        delay(800)
        navController.navigate("home") {
            popUpTo("splash") { inclusive = true }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "🛒", 
                fontSize = 80.sp,
                modifier = Modifier.scale(scale.value)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "SnackDash",
                color = Color.White.copy(alpha = alpha.value),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Cravings delivered fast.",
                color = Color.White.copy(alpha = alpha.value * 0.8f),
                fontSize = 16.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, viewModel: SnackViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredProducts = viewModel.products.filter {
        (selectedCategory == "All" || it.category == selectedCategory) &&
        it.name.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hi, ${viewModel.userName.split(" ").firstOrNull() ?: "Lover"} 👋", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { navController.navigate("profile") }) {
                        Icon(Icons.Outlined.Person, contentDescription = "Profile")
                    }
                    Box {
                        IconButton(onClick = { navController.navigate("cart") }) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = "Cart")
                        }
                        if (viewModel.cartItems.isNotEmpty()) {
                            Badge(
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 8.dp),
                                containerColor = MaterialTheme.colorScheme.primary
                            ) { Text(viewModel.cartItems.size.toString()) }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search for snacks, drinks...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                ),
                singleLine = true
            )

            // Categories
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            // Product Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredProducts) { product ->
                    ProductCard(product = product, onClick = {
                        navController.navigate("details/${product.id}")
                    }, onAddClick = {
                        viewModel.addToCart(product)
                    })
                }
            }
        }
    }
}

@Composable
fun ProductCard(product: Product, onClick: () -> Unit, onAddClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = product.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = product.category,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${product.price.toInt()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier
                        .size(32.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(navController: NavController, viewModel: SnackViewModel, product: Product) {
    var quantity by remember { mutableStateOf(1) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Price", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = "₹${(product.price * quantity).toInt()}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.addToCart(product, quantity)
                            Toast.makeText(context, "Added to cart!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .padding(start = 16.dp)
                            .fillMaxWidth()
                    ) {
                        Text("Add to Cart", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = product.name,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.category,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Description",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.description,
                color = Color.Gray,
                lineHeight = 24.sp
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Quantity Selector
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Quantity", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = { if (quantity > 1) quantity-- }) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Decrease")
                    }
                    Text(
                        text = quantity.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(onClick = { quantity++ }) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Increase")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(navController: NavController, viewModel: SnackViewModel) {
    val cartItems = viewModel.cartItems
    val total = viewModel.getCartTotal()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Cart", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    shadowElevation = 16.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total:", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "₹${total.toInt()}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.navigate("checkout") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Proceed to Checkout", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (cartItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(80.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Your cart is empty", fontSize = 18.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(cartItems) { item ->
                    CartItemRow(
                        item = item,
                        onIncrease = { viewModel.updateQuantity(item.product, item.quantity + 1) },
                        onDecrease = { viewModel.updateQuantity(item.product, item.quantity - 1) }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun CartItemRow(item: CartItem, onIncrease: () -> Unit, onDecrease: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.product.imageUrl,
                contentDescription = item.product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    text = "₹${item.product.price.toInt()}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
            ) {
                IconButton(onClick = onDecrease, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minus", modifier = Modifier.size(16.dp))
                }
                Text(item.quantity.toString(), fontWeight = FontWeight.Bold)
                IconButton(onClick = onIncrease, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(navController: NavController, viewModel: SnackViewModel) {
    val context = LocalContext.current
    var selectedAddress by remember { mutableStateOf(viewModel.savedAddresses.firstOrNull() ?: "") }
    var customAddress by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val total = viewModel.getCartTotal()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order Summary", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp)
        ) {
            Text("Delivery Details", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (viewModel.savedAddresses.isNotEmpty()) {
                Text("Select Address", fontWeight = FontWeight.SemiBold)
                viewModel.savedAddresses.forEach { addr ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAddress = addr }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedAddress == addr),
                            onClick = { selectedAddress = addr }
                        )
                        Text(addr, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAddress = "Custom" }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = (selectedAddress == "Custom" || selectedAddress == ""),
                        onClick = { selectedAddress = "Custom" }
                    )
                    Text("Enter a new address", modifier = Modifier.padding(start = 8.dp))
                }
            }

            if (selectedAddress == "Custom" || selectedAddress == "") {
                OutlinedTextField(
                    value = customAddress,
                    onValueChange = { customAddress = it },
                    label = { Text("Delivery Address") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Any notes? (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Order Items", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    viewModel.cartItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.quantity}x ${item.product.name}", color = Color.Gray)
                            Text("₹${(item.product.price * item.quantity).toInt()}")
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total to Pay", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("₹${total.toInt()}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val finalAddress = if (selectedAddress == "Custom" || selectedAddress == "") customAddress else selectedAddress
                    if (finalAddress.isNotBlank()) {
                        if (selectedAddress == "Custom" && customAddress.isNotBlank()) {
                            viewModel.addAddress(customAddress)
                        }
                        viewModel.addOrder(total)
                        sendWhatsAppOrder(context, viewModel.cartItems, total, finalAddress, notes, viewModel.storePhoneNumber)
                        viewModel.clearCart()
                        navController.navigate("home") {
                            popUpTo("home") { inclusive = true }
                        }
                    } else {
                        Toast.makeText(context, "Please enter an address", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SecondaryGreen) // WhatsApp Green
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Order via WhatsApp", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, viewModel: SnackViewModel) {
    var isEditing by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(viewModel.userName) }
    var editPhone by remember { mutableStateOf(viewModel.userPhone) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditing) {
                        TextButton(onClick = {
                            viewModel.saveProfile(editName, editPhone)
                            isEditing = false
                        }) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        TextButton(onClick = { isEditing = true }) {
                            Text("Edit")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(50.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(24.dp))
            
            if (isEditing) {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = editPhone,
                    onValueChange = { editPhone = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Text(viewModel.userName, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(viewModel.userPhone, color = Color.Gray)
            }
            
            Spacer(modifier = Modifier.height(40.dp))
            
            ProfileMenuItem(title = "Order History", icon = Icons.AutoMirrored.Filled.List) {
                navController.navigate("history")
            }
            ProfileMenuItem(title = "Saved Addresses", icon = Icons.Default.LocationOn) {
                navController.navigate("addresses")
            }
            ProfileMenuItem(title = "Settings", icon = Icons.Default.Settings) {
                navController.navigate("settings")
            }
            if (viewModel.isAdmin) {
                ProfileMenuItem(title = "Admin Dashboard", icon = Icons.Default.Build) {
                    navController.navigate("admin")
                }
            }
        }
    }
}

@Composable
fun ProfileMenuItem(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(navController: NavController, viewModel: SnackViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order History", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (viewModel.orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("No orders placed yet.", color = Color.Gray, fontSize = 16.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.orders) { order ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.id, fontWeight = FontWeight.Bold)
                            Text(order.date, color = Color.Gray, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total: ₹${order.total.toInt()}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                            Text(order.status, color = SecondaryGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            } // Close LazyColumn
        } // Close else
    } // Close Scaffold
}

// Settings Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController, viewModel: SnackViewModel) {
    var notificationsEnabled by remember { mutableStateOf(true) }
    
    // Admin Password Logic
    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    val OWNER_PASSWORD = "admin"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Push Notifications", fontSize = 18.sp)
                Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
            }
            HorizontalDivider()
            
            // Dark Mode Toggle
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dark Mode", fontSize = 18.sp)
                Switch(
                    checked = viewModel.darkModeEnabled, 
                    onCheckedChange = { viewModel.setDarkMode(it) }
                )
            }
            HorizontalDivider()
            
            // Admin Toggle
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Owner Mode", fontSize = 18.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Switch(
                    checked = viewModel.isAdmin, 
                    onCheckedChange = { isChecked -> 
                        if (isChecked) {
                            showPasswordDialog = true 
                        } else {
                            viewModel.isAdmin = false 
                        }
                    }
                )
            }
            HorizontalDivider()
            
            if (viewModel.isAdmin) {
                var phoneInput by remember { mutableStateOf(viewModel.storePhoneNumber) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Store WhatsApp Number") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { 
                        viewModel.updateStorePhoneNumber(phoneInput)
                        Toast.makeText(navController.context, "WhatsApp number updated!", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("Update")
                    }
                }
                HorizontalDivider()
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { 
                    viewModel.logout()
                    navController.navigate("splash") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Log Out")
            }
        }
        
        // Password Dialog
        if (showPasswordDialog) {
            val context = LocalContext.current
            AlertDialog(
                onDismissRequest = { 
                    showPasswordDialog = false 
                    passwordInput = ""
                },
                title = { Text("Enter Owner Password") },
                text = {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (passwordInput == OWNER_PASSWORD) {
                            viewModel.isAdmin = true
                            showPasswordDialog = false
                            passwordInput = ""
                            Toast.makeText(context, "Owner Mode Enabled!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Incorrect Password", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("Submit")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        showPasswordDialog = false 
                        passwordInput = ""
                    }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// Addresses Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressesScreen(navController: NavController, viewModel: SnackViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var newAddress by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Addresses", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, contentDescription = "Add Address", tint = Color.White)
            }
        }
    ) { paddingValues ->
        if (viewModel.savedAddresses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("No saved addresses yet.", color = Color.Gray, fontSize = 16.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.savedAddresses) { addr ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(addr, fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text("Add New Address") },
                text = {
                    OutlinedTextField(
                        value = newAddress,
                        onValueChange = { newAddress = it },
                        label = { Text("Full Address") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.addAddress(newAddress)
                        newAddress = ""
                        showDialog = false
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// Admin Dashboard Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(navController: NavController, viewModel: SnackViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var currentTab by remember { mutableStateOf(0) }
    val tabs = listOf("Products", "Orders")
    val context = LocalContext.current

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Admin Dashboard", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                TabRow(selectedTabIndex = currentTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = currentTab == index,
                            onClick = { currentTab = index },
                            text = { Text(title) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentTab == 0) {
                FloatingActionButton(
                    onClick = { 
                        editingProduct = null
                        showDialog = true 
                    }, 
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Product", tint = Color.White)
                }
            }
        }
    ) { paddingValues ->
        if (currentTab == 0) {
            if (viewModel.products.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Text("Database is empty.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.products) { product ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.LightGray.copy(alpha = 0.3f))
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("₹${product.price.toInt()} - ${product.category}", color = Color.Gray, fontSize = 12.sp)
                                }
                                IconButton(onClick = { 
                                    editingProduct = product
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { viewModel.deleteProduct(product.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        } else {
            if (viewModel.orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Text("No orders yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.orders) { order ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(order.id, fontWeight = FontWeight.Bold)
                                    Text(order.date, color = Color.Gray, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Customer: ${order.customerName} (${order.customerPhone})", fontSize = 14.sp)
                                Text("Items: ${order.itemsSummary}", fontSize = 14.sp, color = Color.DarkGray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Total: ₹${order.total.toInt()}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                    
                                    if (order.status == "Pending") {
                                        Button(onClick = { 
                                            viewModel.updateOrderStatus(order.id, "Confirmed")
                                            sendWhatsAppConfirmation(context, order.customerPhone, order.customerName, order.id, order.total)
                                        }) {
                                            Text("Confirm")
                                        }
                                    } else {
                                        Text(order.status, color = SecondaryGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }

        if (showDialog) {
            AddEditProductDialog(
                product = editingProduct,
                onDismiss = { showDialog = false },
                onSave = { name, category, price, imageUrl, desc ->
                    if (editingProduct != null) {
                        viewModel.editProduct(editingProduct!!.id, name, category, price, imageUrl, desc)
                    } else {
                        viewModel.addProduct(name, category, price, imageUrl, desc)
                    }
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun AddEditProductDialog(
    product: Product?,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String) -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var category by remember { mutableStateOf(product?.category ?: categories[1]) }
    var priceStr by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var imageUrl by remember { mutableStateOf(product?.imageUrl ?: "") }
    var desc by remember { mutableStateOf(product?.description ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product != null) "Edit Product" else "Add Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(
                    value = priceStr, 
                    onValueChange = { priceStr = it }, 
                    label = { Text("Price (₹)") }, 
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = {
                val price = priceStr.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank() && imageUrl.isNotBlank()) {
                    onSave(name, category, price, imageUrl, desc)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ==========================================
// 6. WhatsApp Integration Logic
// ==========================================
fun sendWhatsAppOrder(context: Context, items: List<CartItem>, total: Double, address: String, notes: String, storePhoneNumber: String) {

    val messageBuilder = StringBuilder()
    messageBuilder.append("🛒 *New Order from SnackDash* 🛒\n\n")
    
    items.forEach { item ->
        messageBuilder.append("- ${item.quantity}x ${item.product.name} (₹${(item.product.price * item.quantity).toInt()})\n")
    }
    
    messageBuilder.append("\n💰 *Total: ₹${total.toInt()}*\n\n")
    messageBuilder.append("📍 *Delivery Address:*\n$address\n")
    
    if (notes.isNotBlank()) {
        messageBuilder.append("📝 *Notes:*\n$notes\n")
    }

    try {
        val url = "https://api.whatsapp.com/send?phone=$storePhoneNumber&text=${Uri.encode(messageBuilder.toString())}"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(url)
            setPackage("com.whatsapp")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "WhatsApp not installed. Trying browser.", Toast.LENGTH_SHORT).show()
        val url = "https://wa.me/$storePhoneNumber?text=${Uri.encode(messageBuilder.toString())}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

fun sendWhatsAppConfirmation(context: Context, customerPhone: String, customerName: String, orderId: String, total: Double) {
    val messageBuilder = StringBuilder()
    messageBuilder.append("✅ *Order Confirmed!* ✅\n\n")
    messageBuilder.append("Hi $customerName,\n")
    messageBuilder.append("Your order ($orderId) for ₹${total.toInt()} has been confirmed by SnackDash and is now being processed!\n\n")
    messageBuilder.append("Thank you for shopping with us! 🚀")

    val formattedPhone = if (customerPhone.startsWith("+")) customerPhone else "+91$customerPhone"

    try {
        val url = "https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(messageBuilder.toString())}"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(url)
            setPackage("com.whatsapp")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "WhatsApp not installed. Trying browser.", Toast.LENGTH_SHORT).show()
        val url = "https://wa.me/$formattedPhone?text=${Uri.encode(messageBuilder.toString())}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}
