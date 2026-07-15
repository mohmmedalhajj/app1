package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AppRepository(
    private val db: AppDatabase,
    private val context: Context
) {
    private val dao = db.appDao()

    // --- AUDIT LOG UTILS ---
    suspend fun logAction(actionType: String, tableName: String, recordId: Long, prevValue: String?, newValue: String?) {
        val log = AuditLog(
            actionType = actionType,
            tableName = tableName,
            recordId = recordId,
            prevValue = prevValue,
            newValue = newValue
        )
        dao.insertAuditLog(log)
    }

    // --- PARTIES ---
    val allParties: Flow<List<Party>> = dao.getAllParties()

    suspend fun getPartyById(id: Long): Party? = dao.getPartyById(id)

    suspend fun insertParty(party: Party): Long {
        val id = dao.insertParty(party)
        logAction("INSERT", "parties", id, null, party.name)
        return id
    }

    suspend fun updateParty(party: Party) {
        val old = dao.getPartyById(party.id)
        dao.updateParty(party)
        logAction("UPDATE", "parties", party.id, old?.name, party.name)
    }

    suspend fun archiveParty(partyId: Long): Boolean {
        // Check if there are active associated orders first
        val orders = dao.getOrdersByParty(partyId).first()
        val hasActiveOrders = orders.any { !it.isArchived }
        if (hasActiveOrders) {
            return false // Cannot archive because they have active orders
        }
        val party = dao.getPartyById(partyId) ?: return false
        val updated = party.copy(isArchived = true, updatedAt = System.currentTimeMillis())
        dao.updateParty(updated)
        logAction("ARCHIVE", "parties", partyId, party.name, "ARCHIVED")
        return true
    }

    // --- ORDERS ---
    val allOrders: Flow<List<Order>> = dao.getAllOrders()

    suspend fun getOrderById(id: Long): Order? = dao.getOrderById(id)

    fun getOrdersByParty(partyId: Long): Flow<List<Order>> = dao.getOrdersByParty(partyId)

    suspend fun createOrderWithProducts(order: Order, products: List<OrderProduct>): Long {
        return db.withTransaction {
            val orderId = dao.insertOrder(order)
            var totalAmount = 0L
            products.forEach { prod ->
                val prodToInsert = prod.copy(orderId = orderId, totalPrice = prod.quantity * prod.unitPrice)
                totalAmount += prodToInsert.totalPrice
                dao.insertProduct(prodToInsert)
            }
            val finalOrder = order.copy(id = orderId, totalAmount = totalAmount, remainingAmount = totalAmount - order.paidAmount)
            dao.updateOrder(finalOrder)
            logAction("INSERT", "orders", orderId, null, "Total: $totalAmount")
            orderId
        }
    }

    suspend fun updateOrderWithProducts(order: Order, products: List<OrderProduct>): Boolean {
        return db.withTransaction {
            val existing = dao.getOrderById(order.id) ?: return@withTransaction false
            // Delete existing products
            dao.deleteProductsByOrder(order.id)
            var totalAmount = 0L
            products.forEach { prod ->
                val prodToInsert = prod.copy(orderId = order.id, totalPrice = prod.quantity * prod.unitPrice)
                totalAmount += prodToInsert.totalPrice
                dao.insertProduct(prodToInsert)
            }
            val finalOrder = order.copy(totalAmount = totalAmount, remainingAmount = totalAmount - order.paidAmount)
            dao.updateOrder(finalOrder)
            logAction("UPDATE", "orders", order.id, "Old Total: ${existing.totalAmount}", "New Total: $totalAmount")
            true
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String) {
        val order = dao.getOrderById(orderId) ?: return
        val updated = order.copy(status = newStatus, updatedAt = System.currentTimeMillis())
        dao.updateOrder(updated)
        logAction("STATUS_CHANGE", "orders", orderId, order.status, newStatus)
    }

    suspend fun archiveOrder(orderId: Long): Boolean {
        // Check if there are active payments associated
        val payments = dao.getPaymentsByOrder(orderId).first()
        if (payments.isNotEmpty()) {
            return false // Cannot archive order with financial transaction history directly
        }
        val order = dao.getOrderById(orderId) ?: return false
        val updated = order.copy(isArchived = true, updatedAt = System.currentTimeMillis())
        dao.updateOrder(updated)
        logAction("ARCHIVE", "orders", orderId, order.status, "ARCHIVED")
        return true
    }

    suspend fun deleteOrder(orderId: Long): Boolean {
        // Check if there are active payments associated
        val payments = dao.getPaymentsByOrder(orderId).first()
        if (payments.isNotEmpty()) {
            return false // Cannot delete order with financial transaction history
        }
        val order = dao.getOrderById(orderId) ?: return false
        dao.deleteOrderById(orderId)
        logAction("DELETE", "orders", orderId, order.status, "DELETED")
        return true
    }

    // --- ORDER PRODUCTS ---
    fun getProductsByOrder(orderId: Long): Flow<List<OrderProduct>> = dao.getProductsByOrder(orderId)

    suspend fun getProductById(id: Long): OrderProduct? = dao.getProductById(id)

    suspend fun updateProduct(product: OrderProduct) {
        val old = dao.getProductById(product.id)
        dao.updateProduct(product)
        logAction("UPDATE", "order_products", product.id, old?.name, product.name)
    }

    // --- PRODUCT IMAGES ---
    fun getImagesForProduct(productId: Long): Flow<List<ProductImage>> = dao.getImagesForProduct(productId)

    suspend fun saveImageLocally(uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val bitmap = BitmapFactory.decodeStream(inputStream) ?: return@withContext null
                
                // Compress and scale down to max 1200x1200px to avoid huge files
                val scaledBitmap = if (bitmap.width > 1200 || bitmap.height > 1200) {
                    val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                    val newWidth = if (ratio > 1) 1200 else (1200 * ratio).toInt()
                    val newHeight = if (ratio > 1) (1200 / ratio).toInt() else 1200
                    Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
                } else {
                    bitmap
                }

                val imagesDir = File(context.filesDir, "product_images")
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }

                val fileName = "img_${UUID.randomUUID()}.jpg"
                val file = File(imagesDir, fileName)
                val outStream = FileOutputStream(file)
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outStream)
                outStream.flush()
                outStream.close()
                file.absolutePath
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    suspend fun addImageToProduct(productId: Long, imagePath: String, isPrimary: Boolean = false) {
        val image = ProductImage(productId = productId, imagePath = imagePath, isPrimary = isPrimary)
        dao.insertProductImage(image)
    }

    suspend fun deleteProductImage(id: Long) {
        dao.deleteProductImageById(id)
    }

    // --- ACCOUNTS ---
    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()

    suspend fun getAccountById(id: Long): Account? = dao.getAccountById(id)

    suspend fun insertAccount(account: Account): Long {
        val id = dao.insertAccount(account)
        logAction("INSERT", "accounts", id, null, account.name)
        return id
    }

    suspend fun updateAccount(account: Account) {
        val old = dao.getAccountById(account.id)
        val sumPayments = dao.getSumOfPaymentsForAccount(account.id) ?: 0L
        val updatedWithRecalculatedBalance = account.copy(currentBalance = account.initialBalance + sumPayments)
        dao.updateAccount(updatedWithRecalculatedBalance)
        logAction("UPDATE", "accounts", account.id, old?.name, account.name)
    }

    suspend fun deleteAccount(account: Account) {
        dao.deleteAccount(account)
        logAction("DELETE", "accounts", account.id, account.name, null)
    }

    // --- PAYMENTS & FINANCES ---
    val allPayments: Flow<List<Payment>> = dao.getAllPayments()

    fun getPaymentsByOrder(orderId: Long): Flow<List<Payment>> = dao.getPaymentsByOrder(orderId)
    fun getPaymentsByParty(partyId: Long): Flow<List<Payment>> = dao.getPaymentsByParty(partyId)
    fun getPaymentsByAccount(accountId: Long): Flow<List<Payment>> = dao.getPaymentsByAccount(accountId)

    suspend fun insertPaymentWithTransaction(payment: Payment): Boolean {
        return db.withTransaction {
            val account = dao.getAccountById(payment.accountId) ?: return@withTransaction false
            val order = payment.orderId?.let { dao.getOrderById(it) }
            
            // 1. Insert payment record
            val paymentId = dao.insertPayment(payment)

            // 2. Update financial account balance
            val updatedAccount = account.copy(currentBalance = account.currentBalance + payment.amount)
            dao.updateAccount(updatedAccount)

            // 3. Update associated order paid / remaining amounts
            if (order != null) {
                val newPaid = dao.getSumOfPaymentsForOrder(order.id) ?: 0L
                val newRemaining = (order.totalAmount - newPaid).coerceAtLeast(0)
                
                val updatedOrder = order.copy(
                    paidAmount = newPaid,
                    remainingAmount = newRemaining,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateOrder(updatedOrder)
            }

            logAction("INSERT", "payments", paymentId, null, "Amount: ${payment.amount} ${payment.currency}")
            true
        }
    }

    suspend fun cancelPaymentWithTransaction(paymentId: Long): Boolean {
        return db.withTransaction {
            val payment = dao.getPaymentById(paymentId) ?: return@withTransaction false
            if (payment.isCancelled) return@withTransaction false

            val account = dao.getAccountById(payment.accountId) ?: return@withTransaction false
            val order = payment.orderId?.let { dao.getOrderById(it) }

            // 1. Cancel payment record (soft delete / cancelled status)
            val cancelledPayment = payment.copy(isCancelled = true)
            dao.updatePayment(cancelledPayment)

            // 2. Reverse financial account balance
            val updatedAccount = account.copy(currentBalance = account.currentBalance - payment.amount)
            dao.updateAccount(updatedAccount)

            // 3. Reverse associated order paid / remaining amounts
            if (order != null) {
                val newPaid = dao.getSumOfPaymentsForOrder(order.id) ?: 0L
                val newRemaining = (order.totalAmount - newPaid).coerceAtLeast(0)
                
                val updatedOrder = order.copy(
                    paidAmount = newPaid,
                    remainingAmount = newRemaining,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateOrder(updatedOrder)
            }

            logAction("CANCEL", "payments", paymentId, "Active Payment", "CANCELLED")
            true
        }
    }

    // --- SHIPMENTS ---
    val allShipments: Flow<List<Shipment>> = dao.getAllShipments()

    suspend fun getShipmentById(id: Long): Shipment? = dao.getShipmentById(id)

    suspend fun createShipment(shipment: Shipment): Long {
        val id = dao.insertShipment(shipment)
        logAction("INSERT", "shipments", id, null, shipment.shipmentNumber)
        return id
    }

    suspend fun updateShipment(shipment: Shipment) {
        val old = dao.getShipmentById(shipment.id)
        dao.updateShipment(shipment)
        logAction("UPDATE", "shipments", shipment.id, old?.name, shipment.name)
    }

    suspend fun deleteShipment(shipment: Shipment) {
        db.withTransaction {
            dao.deleteOrdersByShipment(shipment.id)
            dao.deleteShipment(shipment)
            logAction("DELETE", "shipments", shipment.id, shipment.name, null)
        }
    }

    // --- SHIPMENT ORDERS RELATION ---
    fun getOrdersForShipment(shipmentId: Long): Flow<List<ShipmentOrder>> = dao.getOrdersForShipment(shipmentId)

    suspend fun linkOrderToShipment(shipmentId: Long, orderId: Long): Boolean {
        return db.withTransaction {
            // Check if order is already linked to an active inbound shipment
            val links = dao.getShipmentsForOrder(orderId)
            if (links.any { it.shipmentId == shipmentId }) {
                return@withTransaction false // Already linked
            }
            val record = ShipmentOrder(shipmentId = shipmentId, orderId = orderId)
            dao.insertShipmentOrder(record)
            logAction("LINK_ORDER", "shipments", shipmentId, "OrderID: $orderId", "LINKED")
            true
        }
    }

    suspend fun unlinkOrderFromShipment(shipmentId: Long, orderId: Long) {
        dao.deleteShipmentOrder(shipmentId, orderId)
        logAction("UNLINK_ORDER", "shipments", shipmentId, "OrderID: $orderId", "UNLINKED")
    }

    // --- MATCHING IN SAUDI ---
    fun getMatchingResultsForShipment(shipmentId: Long): Flow<List<MatchingResult>> = dao.getMatchingResultsForShipment(shipmentId)

    suspend fun getMatchingResultForProduct(productId: Long): MatchingResult? = dao.getMatchingResultForProduct(productId)

    suspend fun saveMatchingResult(result: MatchingResult, imagePaths: List<String>): Long {
        return db.withTransaction {
            val existing = dao.getMatchingResultForProduct(result.productId)
            val resultId = if (existing != null) {
                val updated = result.copy(id = existing.id)
                dao.updateMatchingResult(updated)
                existing.id
            } else {
                dao.insertMatchingResult(result)
            }

            // Update matching status in OrderProduct
            val product = dao.getProductById(result.productId)
            if (product != null) {
                val updatedProduct = product.copy(
                    receivedQuantity = result.matchedQty,
                    matchingStatus = result.status,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateProduct(updatedProduct)
            }

            // Insert images
            imagePaths.forEach { path ->
                val img = MatchingImage(matchingResultId = resultId, imagePath = path)
                dao.insertMatchingImage(img)
            }

            logAction("MATCHING", "matching_results", resultId, null, result.status)
            resultId
        }
    }

    // --- DELIVERIES IN YEMEN ---
    val allDeliveries: Flow<List<Delivery>> = dao.getAllDeliveries()

    suspend fun getDeliveryForOrder(orderId: Long): Delivery? = dao.getDeliveryForOrder(orderId)

    suspend fun saveDelivery(delivery: Delivery): Long {
        return db.withTransaction {
            val existing = dao.getDeliveryForOrder(delivery.orderId)
            val id = if (existing != null) {
                val updated = delivery.copy(id = existing.id)
                dao.updateDelivery(updated)
                existing.id
            } else {
                dao.insertDelivery(delivery)
            }

            // Update Order Status
            val order = dao.getOrderById(delivery.orderId)
            if (order != null) {
                val updatedOrder = order.copy(
                    status = if (delivery.status == "تم التسليم") "تم التسليم" else "وصل اليمن",
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateOrder(updatedOrder)
            }

            // Update product delivery statuses
            val products = dao.getProductsByOrder(delivery.orderId).first()
            products.forEach { prod ->
                dao.updateProduct(prod.copy(deliveryStatus = delivery.status, updatedAt = System.currentTimeMillis()))
            }

            logAction("DELIVERY", "deliveries", id, null, delivery.status)
            id
        }
    }

    // --- AUDIT LOGS ---
    val allAuditLogs: Flow<List<AuditLog>> = dao.getAllAuditLogs()

    // --- STATS AND REPORTS ---
    fun getOrdersCount(): Flow<Int> = dao.getOrdersCount()
    fun getNewOrdersCount(): Flow<Int> = dao.getNewOrdersCount()
    fun getTotalOrdersAmount(): Flow<Long?> = dao.getTotalOrdersAmount()
    fun getTotalPaidAmount(): Flow<Long?> = dao.getTotalPaidAmount()
    fun getTotalRemainingAmount(): Flow<Long?> = dao.getTotalRemainingAmount()
}
