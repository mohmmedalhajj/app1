package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SarahAlhajApplication
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SarahAlhajApplication
    private val repo = app.repository
    private val settings = app.settingsManager

    // --- AUTH STATE ---
    val passcodeHash = settings.passcodeHashFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val isLoggedIn = settings.isLoggedInFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val selectedCurrency = settings.selectedCurrencyFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "YER")
    val autoLockMinutes = settings.autoLockMinutesFlow.stateIn(viewModelScope, SharingStarted.Eagerly, 5)
    val lastBackupTime = settings.lastBackupTimeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _passcodeChangeSuccess = MutableStateFlow(false)
    val passcodeChangeSuccess: StateFlow<Boolean> = _passcodeChangeSuccess.asStateFlow()

    init {
        viewModelScope.launch {
            settings.initializeDefaultIfNeeded()
        }
    }

    fun verifyPasscode(input: String) {
        viewModelScope.launch {
            val hash = settings.hashString(input)
            val correctHash = passcodeHash.value
            if (hash == correctHash) {
                settings.setLoggedIn(true)
                _loginError.value = null
            } else {
                _loginError.value = "رمز الدخول غير صحيح"
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            settings.setLoggedIn(false)
        }
    }

    fun selectCurrency(currency: String) {
        viewModelScope.launch {
            settings.saveSelectedCurrency(currency)
        }
    }

    fun changePasscode(oldPasscode: String, newPasscode: String) {
        viewModelScope.launch {
            val oldHash = settings.hashString(oldPasscode)
            if (oldHash == passcodeHash.value) {
                settings.savePasscode(newPasscode)
                _passcodeChangeSuccess.value = true
                _loginError.value = null
            } else {
                _loginError.value = "الرمز القديم غير صحيح"
                _passcodeChangeSuccess.value = false
            }
        }
    }

    fun resetPasscodeChangeState() {
        _passcodeChangeSuccess.value = false
        _loginError.value = null
    }

    // --- PARTIES STATE ---
    val parties = repo.allParties.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addParty(name: String, type: String, phone: String, phone2: String?, governorate: String, address: String, notes: String?) {
        viewModelScope.launch {
            val party = Party(
                name = name,
                type = type,
                phone = phone,
                phone2 = phone2,
                governorate = governorate,
                address = address,
                notes = notes
            )
            repo.insertParty(party)
        }
    }

    fun updateParty(party: Party) {
        viewModelScope.launch {
            repo.updateParty(party)
        }
    }

    fun archiveParty(partyId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repo.archiveParty(partyId)
            onResult(success)
        }
    }

    // --- ORDERS STATE ---
    val orders = repo.allOrders.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun createOrder(partyId: Long, baseCurrency: String, notes: String?, products: List<OrderProduct>) {
        viewModelScope.launch {
            val order = Order(
                partyId = partyId,
                orderDate = System.currentTimeMillis(),
                baseCurrency = baseCurrency,
                notes = notes,
                status = "جديد"
            )
            repo.createOrderWithProducts(order, products)
        }
    }

    fun updateOrder(order: Order, products: List<OrderProduct>) {
        viewModelScope.launch {
            repo.updateOrderWithProducts(order, products)
        }
    }

    fun updateOrderStatus(orderId: Long, newStatus: String) {
        viewModelScope.launch {
            repo.updateOrderStatus(orderId, newStatus)
        }
    }

    fun archiveOrder(orderId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repo.archiveOrder(orderId)
            onResult(success)
        }
    }

    fun deleteOrder(orderId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repo.deleteOrder(orderId)
            onResult(success)
        }
    }

    fun getProductsByOrder(orderId: Long): Flow<List<OrderProduct>> = repo.getProductsByOrder(orderId)

    suspend fun getProductsByOrderSuspend(orderId: Long): List<OrderProduct> {
        return repo.getProductsByOrder(orderId).first()
    }

    fun deleteProductImage(imageId: Long) {
        viewModelScope.launch {
            repo.deleteProductImage(imageId)
        }
    }

    // --- ATTACHMENTS / IMAGES ---
    fun saveProductImage(uri: Uri, productId: Long) {
        viewModelScope.launch {
            val path = repo.saveImageLocally(uri)
            if (path != null) {
                repo.addImageToProduct(productId, path, isPrimary = true)
            }
        }
    }

    fun getImagesForProduct(productId: Long): Flow<List<ProductImage>> = repo.getImagesForProduct(productId)

    // --- FINANCIAL ACCOUNTS & PAYMENTS ---
    val accounts = repo.allAccounts.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val payments = repo.allPayments.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addAccount(name: String, currency: String, initialBalance: Long) {
        viewModelScope.launch {
            val acc = Account(
                name = name,
                currency = currency,
                initialBalance = initialBalance,
                currentBalance = initialBalance
            )
            repo.insertAccount(acc)
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            repo.updateAccount(account)
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repo.deleteAccount(account)
        }
    }

    fun addPayment(orderId: Long?, partyId: Long, accountId: Long, amount: Long, currency: String, rate: Double, convertedAmount: Long, paymentMethod: String, reference: String?, notes: String?) {
        viewModelScope.launch {
            val pay = Payment(
                orderId = orderId,
                partyId = partyId,
                accountId = accountId,
                amount = amount,
                currency = currency,
                exchangeRate = (rate * 100000).toLong(),
                convertedAmount = convertedAmount,
                date = System.currentTimeMillis(),
                paymentMethod = paymentMethod,
                reference = reference,
                notes = notes
            )
            repo.insertPaymentWithTransaction(pay)
        }
    }

    fun cancelPayment(paymentId: Long) {
        viewModelScope.launch {
            repo.cancelPaymentWithTransaction(paymentId)
        }
    }

    fun getPaymentsByOrder(orderId: Long): Flow<List<Payment>> = repo.getPaymentsByOrder(orderId)
    fun getPaymentsByParty(partyId: Long): Flow<List<Payment>> = repo.getPaymentsByParty(partyId)

    // --- SHIPMENTS & MATCHING ---
    val shipments = repo.allShipments.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun createShipment(shipmentNumber: String, name: String, type: String, company: String, tracking: String?, cost: Long, notes: String?) {
        viewModelScope.launch {
            val sh = Shipment(
                shipmentNumber = shipmentNumber,
                name = name,
                type = type,
                shippingCompany = company,
                trackingNumber = tracking,
                cost = cost,
                status = "قيد التجهيز",
                notes = notes
            )
            repo.createShipment(sh)
        }
    }

    fun updateShipment(shipment: Shipment) {
        viewModelScope.launch {
            repo.updateShipment(shipment)
        }
    }

    fun deleteShipment(shipment: Shipment) {
        viewModelScope.launch {
            repo.deleteShipment(shipment)
        }
    }

    fun linkOrderToShipment(shipmentId: Long, orderId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.linkOrderToShipment(shipmentId, orderId)
            onResult(ok)
        }
    }

    fun unlinkOrderFromShipment(shipmentId: Long, orderId: Long) {
        viewModelScope.launch {
            repo.unlinkOrderFromShipment(shipmentId, orderId)
        }
    }

    fun getOrdersForShipment(shipmentId: Long): Flow<List<ShipmentOrder>> = repo.getOrdersForShipment(shipmentId)

    fun getMatchingResultsForShipment(shipmentId: Long): Flow<List<MatchingResult>> = repo.getMatchingResultsForShipment(shipmentId)

    fun saveMatchingResult(productId: Long, shipmentId: Long, status: String, reqQty: Int, matchedQty: Int, notes: String?, images: List<String>) {
        viewModelScope.launch {
            val result = MatchingResult(
                productId = productId,
                shipmentId = shipmentId,
                status = status,
                requestedQty = reqQty,
                matchedQty = matchedQty,
                notes = notes
            )
            repo.saveMatchingResult(result, images)
        }
    }

    // --- SORTING ---
    fun markProductAsSorted(product: OrderProduct, isSorted: Boolean) {
        viewModelScope.launch {
            repo.updateProduct(product.copy(isSorted = isSorted, updatedAt = System.currentTimeMillis()))
        }
    }

    // --- DELIVERIES ---
    val deliveries = repo.allDeliveries.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun saveDelivery(orderId: Long, name: String, phone: String, status: String, notes: String?) {
        viewModelScope.launch {
            val del = Delivery(
                orderId = orderId,
                recipientName = name,
                recipientPhone = phone,
                status = status,
                notes = notes
            )
            repo.saveDelivery(del)
        }
    }

    fun getDeliveryForOrder(orderId: Long, onResult: (Delivery?) -> Unit) {
        viewModelScope.launch {
            val d = repo.getDeliveryForOrder(orderId)
            onResult(d)
        }
    }

    // --- BACKUP & RESTORE UTILS (ZIP ARCHIVE) ---
    fun exportBackup(context: Context, outStream: OutputStream, onProgress: (String) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                onProgress("جاري إغلاق قاعدة البيانات...")
                app.database.close() // Close DB safely
                
                val zipOut = ZipOutputStream(outStream)
                
                // Backup Database files
                onProgress("نسخ ملفات قاعدة البيانات...")
                val dbFile = context.getDatabasePath("sarah_alhaj_business_db")
                val walFile = File(dbFile.absolutePath + "-wal")
                val shmFile = File(dbFile.absolutePath + "-shm")

                addFileToZip(zipOut, dbFile, "database.db")
                if (walFile.exists()) addFileToZip(zipOut, walFile, "database.db-wal")
                if (shmFile.exists()) addFileToZip(zipOut, shmFile, "database.db-shm")

                // Backup Images
                onProgress("نسخ صور المنتجات والمرفقات...")
                val imagesDir = File(context.filesDir, "product_images")
                if (imagesDir.exists() && imagesDir.isDirectory) {
                    imagesDir.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            addFileToZip(zipOut, file, "product_images/${file.name}")
                        }
                    }
                }

                zipOut.close()
                onProgress("اكتمل النسخ الاحتياطي بنجاح!")
                settings.saveLastBackupTime(System.currentTimeMillis())
            } catch (e: Exception) {
                e.printStackTrace()
                onProgress("فشل النسخ الاحتياطي: ${e.message}")
            } finally {
                // Re-initialize database
                app.database = AppDatabase.getDatabase(context)
                app.repository = AppRepository(app.database, context)
            }
        }
    }

    private fun addFileToZip(zipOut: ZipOutputStream, file: File, zipEntryName: String) {
        val entry = ZipEntry(zipEntryName)
        zipOut.putNextEntry(entry)
        val fis = FileInputStream(file)
        fis.copyTo(zipOut)
        fis.close()
        zipOut.closeEntry()
    }

    fun importBackup(context: Context, inStream: InputStream, onProgress: (String) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                onProgress("جاري التحقق من سلامة ملف النسخة الاحتياطية...")
                app.database.close() // Close DB safely

                val tempDir = File(context.cacheDir, "backup_restore_temp")
                if (tempDir.exists()) tempDir.deleteRecursively()
                tempDir.mkdirs()

                // Extract Zip contents
                val zipIn = ZipInputStream(inStream)
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val file = File(tempDir, entry.name)
                    if (entry.isDirectory) {
                        file.mkdirs()
                    } else {
                        file.parentFile?.mkdirs()
                        val fos = FileOutputStream(file)
                        zipIn.copyTo(fos)
                        fos.close()
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
                zipIn.close()

                // Verify critical files
                val dbTemp = File(tempDir, "database.db")
                if (!dbTemp.exists()) {
                    onProgress("ملف النسخة الاحتياطية غير صالح أو تالف!")
                    return@launch
                }

                // Restore Database files
                onProgress("جاري استعادة ملفات قاعدة البيانات...")
                val dbFile = context.getDatabasePath("sarah_alhaj_business_db")
                val walFile = File(dbFile.absolutePath + "-wal")
                val shmFile = File(dbFile.absolutePath + "-shm")

                // Delete current database files
                dbFile.delete()
                walFile.delete()
                shmFile.delete()

                dbTemp.copyTo(dbFile, overwrite = true)
                val walTemp = File(tempDir, "database.db-wal")
                if (walTemp.exists()) walTemp.copyTo(walFile, overwrite = true)
                val shmTemp = File(tempDir, "database.db-shm")
                if (shmTemp.exists()) shmTemp.copyTo(shmFile, overwrite = true)

                // Restore Images
                onProgress("جاري استعادة صور المنتجات والمرفقات...")
                val imagesDir = File(context.filesDir, "product_images")
                if (!imagesDir.exists()) imagesDir.mkdirs()

                val imagesTempDir = File(tempDir, "product_images")
                if (imagesTempDir.exists() && imagesTempDir.isDirectory) {
                    imagesTempDir.listFiles()?.forEach { file ->
                        val dest = File(imagesDir, file.name)
                        file.copyTo(dest, overwrite = true)
                    }
                }

                tempDir.deleteRecursively()
                onProgress("اكتملت استعادة النسخة الاحتياطية بنجاح!")
            } catch (e: Exception) {
                e.printStackTrace()
                onProgress("فشلت استعادة النسخة الاحتياطية: ${e.message}")
            } finally {
                // Re-initialize database
                app.database = AppDatabase.getDatabase(context)
                app.repository = AppRepository(app.database, context)
            }
        }
    }
}
