package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.Order
import com.rawskinn.app.model.OrderStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class OrderRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val ordersCollection = firestore.collection("orders")
    private val auth = FirebaseAuth.getInstance()
    
    // Get current user ID
    private fun getCurrentUserId(): String? = auth.currentUser?.uid
    
    // Get current timestamp
    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
    
    // Get all orders for user
    suspend fun getAllOrders(): Result<List<Order>> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = ordersCollection
                .whereEqualTo("userId", userId)
                .orderBy("orderDate", Query.Direction.DESCENDING)
                .get()
                .await()
            val orders = snapshot.toObjects(Order::class.java)
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe all orders
    fun observeAllOrders(): Flow<List<Order>> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = ordersCollection
            .whereEqualTo("userId", userId)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val orders = snapshot?.toObjects(Order::class.java) ?: emptyList()
                trySend(orders)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get order by ID
    suspend fun getOrderById(orderId: String): Result<Order?> {
        return try {
            val snapshot = ordersCollection.document(orderId).get().await()
            val order = snapshot.toObject(Order::class.java)
            Result.success(order)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe order by ID
    fun observeOrderById(orderId: String): Flow<Order?> = callbackFlow {
        val listener = ordersCollection.document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val order = snapshot?.toObject(Order::class.java)
                trySend(order)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Create new order
    suspend fun createOrder(order: Order): Result<String> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            
            val newOrder = order.copy(
                userId = userId,
                orderDate = getCurrentTimestamp(),
                status = OrderStatus.PENDING.name
            )
            
            val docRef = ordersCollection.add(newOrder).await()
            
            // Update the document with its own ID
            docRef.update("id", docRef.id).await()
            
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update order status
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any>("status" to status.name)
            
            // If delivered, set delivered timestamp
            if (status == OrderStatus.DELIVERED) {
                updates["deliveredAt"] = getCurrentTimestamp()
            }
            
            ordersCollection.document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Cancel order
    suspend fun cancelOrder(orderId: String): Result<Unit> {
        return try {
            // Check if order can be cancelled
            val order = getOrderById(orderId).getOrNull()
            if (order == null || !order.canBeCancelled) {
                return Result.failure(Exception("Order cannot be cancelled"))
            }
            
            ordersCollection.document(orderId)
                .update("status", OrderStatus.CANCELLED.name)
                .await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update tracking number
    suspend fun updateTrackingNumber(orderId: String, trackingNumber: String): Result<Unit> {
        return try {
            ordersCollection.document(orderId)
                .update("trackingNumber", trackingNumber)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get orders by status
    suspend fun getOrdersByStatus(status: OrderStatus): Result<List<Order>> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = ordersCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", status.name)
                .orderBy("orderDate", Query.Direction.DESCENDING)
                .get()
                .await()
            val orders = snapshot.toObjects(Order::class.java)
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
