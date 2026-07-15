package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// 1. Party (الأطراف)
@Entity(
    tableName = "parties"
)
data class Party(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "MANDOUB" (مندوبة) or "CUSTOMER" (زبون مباشر)
    val phone: String,
    val phone2: String? = null,
    val governorate: String,
    val address: String,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

// 2. Order (الطلبات)
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = Party::class,
            parentColumns = ["id"],
            childColumns = ["partyId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("partyId")]
)
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partyId: Long,
    val orderDate: Long,
    val baseCurrency: String, // "YER", "SAR", "USD"
    val notes: String? = null,
    val status: String, // State machine status
    val totalAmount: Long = 0,
    val paidAmount: Long = 0,
    val remainingAmount: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

// 3. OrderProduct (منتجات الطلبات)
@Entity(
    tableName = "order_products",
    foreignKeys = [
        ForeignKey(
            entity = Order::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class OrderProduct(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val name: String,
    val sku: String? = null,
    val url: String? = null,
    val color: String? = null,
    val size: String? = null,
    val quantity: Int,
    val receivedQuantity: Int = 0,
    val unitPrice: Long, // stored in minor units (e.g. cents)
    val totalPrice: Long, // stored in minor units
    val notes: String? = null,
    val matchingStatus: String = "لم تتم مطابقته",
    val isSorted: Boolean = false,
    val deliveryStatus: String = "بانتظار الاستلام",
    val category: String? = null,
    val categoryFields: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 4. ProductImage (صور المنتجات)
@Entity(
    tableName = "product_images",
    foreignKeys = [
        ForeignKey(
            entity = OrderProduct::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class ProductImage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val imagePath: String,
    val isPrimary: Boolean = false,
    val orderIndex: Int = 0
)

// 5. Account (الحسابات المالية)
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currency: String, // YER, SAR, USD
    val initialBalance: Long = 0,
    val currentBalance: Long = 0,
    val notes: String? = null,
    val status: String = "ACTIVE" // ACTIVE, DISABLED
)

// 6. Payment (المدفوعات)
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Order::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Party::class,
            parentColumns = ["id"],
            childColumns = ["partyId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("orderId"), Index("partyId"), Index("accountId")]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long?,
    val partyId: Long,
    val accountId: Long,
    val amount: Long,
    val currency: String,
    val exchangeRate: Long, // rate * 100000
    val convertedAmount: Long, // in order's base currency
    val date: Long,
    val paymentMethod: String,
    val reference: String? = null,
    val notes: String? = null,
    val isCancelled: Boolean = false
)

// 7. Shipment (الشحنات)
@Entity(tableName = "shipments")
data class Shipment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shipmentNumber: String,
    val name: String,
    val type: String, // "INBOUND_SA" or "OUTBOUND_YE"
    val dateCreated: Long = System.currentTimeMillis(),
    val expectedArrivalDate: Long? = null,
    val actualArrivalDate: Long? = null,
    val shippingCompany: String,
    val trackingNumber: String? = null,
    val status: String, // Under preparation, Shipped, Arrived, etc.
    val cost: Long = 0,
    val notes: String? = null,
    val bagsCount: Int? = null,
    val weight: Double? = null
)

// 8. ShipmentOrder (ربط الطلبات بالشحنات)
@Entity(
    tableName = "shipment_orders",
    foreignKeys = [
        ForeignKey(
            entity = Shipment::class,
            parentColumns = ["id"],
            childColumns = ["shipmentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Order::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("shipmentId"), Index("orderId")]
)
data class ShipmentOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shipmentId: Long,
    val orderId: Long
)

// 9. MatchingResult (نتائج المطابقة)
@Entity(
    tableName = "matching_results",
    foreignKeys = [
        ForeignKey(
            entity = OrderProduct::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Shipment::class,
            parentColumns = ["id"],
            childColumns = ["shipmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId"), Index("shipmentId")]
)
data class MatchingResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val shipmentId: Long,
    val status: String,
    val requestedQty: Int,
    val matchedQty: Int,
    val notes: String? = null,
    val dateMatched: Long = System.currentTimeMillis()
)

// 10. MatchingImage (صور المرفقات للمطابقة والتالف)
@Entity(
    tableName = "matching_images",
    foreignKeys = [
        ForeignKey(
            entity = MatchingResult::class,
            parentColumns = ["id"],
            childColumns = ["matchingResultId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchingResultId")]
)
data class MatchingImage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchingResultId: Long,
    val imagePath: String
)

// 11. Delivery (التسليم في اليمن)
@Entity(
    tableName = "deliveries",
    foreignKeys = [
        ForeignKey(
            entity = Order::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class Delivery(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val dateDelivered: Long = System.currentTimeMillis(),
    val recipientName: String,
    val recipientPhone: String,
    val status: String, // Pending, Connected, Partial, Delivered, Failed, Returned
    val notes: String? = null
)

// 12. AuditLog (سجل العمليات والتدقيق)
@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String, // INSERT, UPDATE, DELETE, CANCEL, BACKUP, RESTORE
    val tableName: String,
    val recordId: Long,
    val prevValue: String? = null,
    val newValue: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val operator: String = "سارة الحاج"
)
