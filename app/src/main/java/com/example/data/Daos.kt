package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- PARTIES (الأطراف) ---
    @Query("SELECT * FROM parties WHERE isArchived = 0 ORDER BY name ASC")
    fun getAllParties(): Flow<List<Party>>

    @Query("SELECT * FROM parties WHERE id = :id")
    suspend fun getPartyById(id: Long): Party?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParty(party: Party): Long

    @Update
    suspend fun updateParty(party: Party)

    // --- ORDERS (الطلبات) ---
    @Query("SELECT * FROM orders WHERE isArchived = 0 ORDER BY orderDate DESC")
    fun getAllOrders(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderById(id: Long): Order?

    @Query("SELECT * FROM orders WHERE partyId = :partyId AND isArchived = 0 ORDER BY orderDate DESC")
    fun getOrdersByParty(partyId: Long): Flow<List<Order>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order): Long

    @Update
    suspend fun updateOrder(order: Order)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteOrderById(id: Long)

    // --- ORDER PRODUCTS (منتجات الطلب) ---
    @Query("SELECT * FROM order_products WHERE orderId = :orderId ORDER BY id ASC")
    fun getProductsByOrder(orderId: Long): Flow<List<OrderProduct>>

    @Query("SELECT * FROM order_products WHERE id = :id")
    suspend fun getProductById(id: Long): OrderProduct?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: OrderProduct): Long

    @Update
    suspend fun updateProduct(product: OrderProduct)

    @Delete
    suspend fun deleteProduct(product: OrderProduct)

    @Query("DELETE FROM order_products WHERE orderId = :orderId")
    suspend fun deleteProductsByOrder(orderId: Long)

    // --- PRODUCT IMAGES (صور المنتجات) ---
    @Query("SELECT * FROM product_images WHERE productId = :productId ORDER BY orderIndex ASC")
    fun getImagesForProduct(productId: Long): Flow<List<ProductImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductImage(image: ProductImage): Long

    @Query("DELETE FROM product_images WHERE id = :id")
    suspend fun deleteProductImageById(id: Long)

    @Query("DELETE FROM product_images WHERE productId = :productId")
    suspend fun deleteImagesForProduct(productId: Long)

    // --- ACCOUNTS (الحسابات المالية) ---
    @Query("SELECT * FROM accounts ORDER BY name ASC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): Account?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Delete
    suspend fun deleteAccount(account: Account)

    // --- PAYMENTS (المدفوعات) ---
    @Query("SELECT * FROM payments WHERE isCancelled = 0 ORDER BY date DESC")
    fun getAllPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getPaymentById(id: Long): Payment?

    @Query("SELECT * FROM payments WHERE orderId = :orderId AND isCancelled = 0 ORDER BY date DESC")
    fun getPaymentsByOrder(orderId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE partyId = :partyId AND isCancelled = 0 ORDER BY date DESC")
    fun getPaymentsByParty(partyId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE accountId = :accountId AND isCancelled = 0 ORDER BY date DESC")
    fun getPaymentsByAccount(accountId: Long): Flow<List<Payment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: Payment): Long

    @Update
    suspend fun updatePayment(payment: Payment)

    @Query("SELECT SUM(convertedAmount) FROM payments WHERE orderId = :orderId AND isCancelled = 0")
    suspend fun getSumOfPaymentsForOrder(orderId: Long): Long?

    @Query("SELECT SUM(amount) FROM payments WHERE accountId = :accountId AND isCancelled = 0")
    suspend fun getSumOfPaymentsForAccount(accountId: Long): Long?

    // --- SHIPMENTS (الشحنات) ---
    @Query("SELECT * FROM shipments ORDER BY dateCreated DESC")
    fun getAllShipments(): Flow<List<Shipment>>

    @Query("SELECT * FROM shipments WHERE id = :id")
    suspend fun getShipmentById(id: Long): Shipment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShipment(shipment: Shipment): Long

    @Update
    suspend fun updateShipment(shipment: Shipment)

    @Delete
    suspend fun deleteShipment(shipment: Shipment)

    // --- SHIPMENT ORDERS (ربط الطلبات بالشحنات) ---
    @Query("SELECT * FROM shipment_orders WHERE shipmentId = :shipmentId")
    fun getOrdersForShipment(shipmentId: Long): Flow<List<ShipmentOrder>>

    @Query("SELECT * FROM shipment_orders WHERE orderId = :orderId")
    suspend fun getShipmentsForOrder(orderId: Long): List<ShipmentOrder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShipmentOrder(shipmentOrder: ShipmentOrder): Long

    @Query("DELETE FROM shipment_orders WHERE shipmentId = :shipmentId AND orderId = :orderId")
    suspend fun deleteShipmentOrder(shipmentId: Long, orderId: Long)

    @Query("DELETE FROM shipment_orders WHERE shipmentId = :shipmentId")
    suspend fun deleteOrdersByShipment(shipmentId: Long)

    // --- MATCHING RESULTS (نتائج المطابقة) ---
    @Query("SELECT * FROM matching_results WHERE shipmentId = :shipmentId")
    fun getMatchingResultsForShipment(shipmentId: Long): Flow<List<MatchingResult>>

    @Query("SELECT * FROM matching_results WHERE productId = :productId")
    suspend fun getMatchingResultForProduct(productId: Long): MatchingResult?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchingResult(result: MatchingResult): Long

    @Update
    suspend fun updateMatchingResult(result: MatchingResult)

    // --- MATCHING IMAGES (صور المطابقة) ---
    @Query("SELECT * FROM matching_images WHERE matchingResultId = :matchingResultId")
    fun getImagesForMatchingResult(matchingResultId: Long): Flow<List<MatchingImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchingImage(image: MatchingImage): Long

    // --- DELIVERIES (التسليم في اليمن) ---
    @Query("SELECT * FROM deliveries ORDER BY dateDelivered DESC")
    fun getAllDeliveries(): Flow<List<Delivery>>

    @Query("SELECT * FROM deliveries WHERE orderId = :orderId")
    suspend fun getDeliveryForOrder(orderId: Long): Delivery?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDelivery(delivery: Delivery): Long

    @Update
    suspend fun updateDelivery(delivery: Delivery)

    // --- AUDIT LOGS (سجل التدقيق) ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLog): Long

    // --- COMPLEX QUERIES FOR STATS & REPORTS ---
    @Query("SELECT COUNT(*) FROM orders WHERE isArchived = 0")
    fun getOrdersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM orders WHERE status = 'جديد' AND isArchived = 0")
    fun getNewOrdersCount(): Flow<Int>

    @Query("SELECT SUM(totalAmount) FROM orders WHERE isArchived = 0")
    fun getTotalOrdersAmount(): Flow<Long?>

    @Query("SELECT SUM(paidAmount) FROM orders WHERE isArchived = 0")
    fun getTotalPaidAmount(): Flow<Long?>

    @Query("SELECT SUM(remainingAmount) FROM orders WHERE isArchived = 0")
    fun getTotalRemainingAmount(): Flow<Long?>
}
