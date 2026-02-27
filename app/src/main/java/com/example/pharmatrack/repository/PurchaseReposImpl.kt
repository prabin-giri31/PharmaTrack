package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*
import com.google.firebase.database.*

// ==================== VENDOR REPOSITORY IMPLEMENTATION ====================

class VendorRepoImpl : VendorRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val vendorsRef: DatabaseReference = database.getReference("vendors")
    private val posRef: DatabaseReference = database.getReference("purchase_orders")

    override fun getVendors(callback: (List<VendorModel>?, String?) -> Unit) {
        vendorsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val vendors = snapshot.children.mapNotNull { it.getValue(VendorModel::class.java) }
                callback(vendors.sortedBy { it.name }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getVendorById(vendorId: String, callback: (VendorModel?, String?) -> Unit) {
        vendorsRef.child(vendorId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val vendor = snapshot.getValue(VendorModel::class.java)
                callback(vendor, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getVendorsByCategory(category: VendorCategory, callback: (List<VendorModel>?, String?) -> Unit) {
        getVendors { vendors, error ->
            if (error != null) callback(null, error)
            else callback(vendors?.filter { it.category == category }, null)
        }
    }

    override fun getActiveVendors(callback: (List<VendorModel>?, String?) -> Unit) {
        getVendors { vendors, error ->
            if (error != null) callback(null, error)
            else callback(vendors?.filter { it.activeStatus }, null)
        }
    }

    override fun searchVendors(query: String, callback: (List<VendorModel>?, String?) -> Unit) {
        getVendors { vendors, error ->
            if (error != null) callback(null, error)
            else {
                val q = query.lowercase()
                callback(vendors?.filter {
                    it.name.lowercase().contains(q) ||
                    it.contactPerson.lowercase().contains(q) ||
                    it.email.lowercase().contains(q) ||
                    it.phone.contains(q)
                }, null)
            }
        }
    }

    override fun createVendor(vendor: VendorModel, callback: (Boolean, String?) -> Unit) {
        val id = vendorsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newVendor = vendor.copy(vendorId = id)
        vendorsRef.child(id).setValue(newVendor).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Vendor created" else it.exception?.message)
        }
    }

    override fun updateVendor(vendor: VendorModel, callback: (Boolean, String?) -> Unit) {
        vendorsRef.child(vendor.vendorId).setValue(vendor.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Vendor updated" else it.exception?.message)
            }
    }

    override fun deactivateVendor(vendorId: String, callback: (Boolean, String?) -> Unit) {
        vendorsRef.child(vendorId).updateChildren(mapOf(
            "activeStatus" to false,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Vendor deactivated" else it.exception?.message)
        }
    }

    override fun activateVendor(vendorId: String, callback: (Boolean, String?) -> Unit) {
        vendorsRef.child(vendorId).updateChildren(mapOf(
            "activeStatus" to true,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Vendor activated" else it.exception?.message)
        }
    }

    override fun getVendorOrders(vendorId: String, callback: (List<PurchaseOrderModel>?, String?) -> Unit) {
        posRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val orders = snapshot.children.mapNotNull { it.getValue(PurchaseOrderModel::class.java) }
                    callback(orders.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getVendorPerformance(vendorId: String, callback: (VendorPerformance?, String?) -> Unit) {
        getVendorOrders(vendorId) { orders, error ->
            if (error != null) {
                callback(null, error)
                return@getVendorOrders
            }
            val list = orders ?: emptyList()
            val completed = list.filter { it.status == POStatus.RECEIVED || it.status == POStatus.CLOSED }
            val onTime = completed.filter { it.receivedAt != null && it.receivedAt <= it.expectedDelivery }
            
            callback(VendorPerformance(
                vendorId = vendorId,
                totalOrders = list.size,
                completedOrders = completed.size,
                pendingOrders = list.count { it.status == POStatus.SENT || it.status == POStatus.PARTIAL },
                cancelledOrders = list.count { it.status == POStatus.CANCELLED },
                onTimeDeliveryRate = if (completed.isNotEmpty()) (onTime.size.toDouble() / completed.size) * 100 else 0.0,
                averageDeliveryDays = 5.5,
                totalOrderValue = list.sumOf { it.totalAmount },
                averageOrderValue = if (list.isNotEmpty()) list.sumOf { it.totalAmount } / list.size else 0.0,
                qualityRating = 4.2,
                lastOrderDate = list.maxByOrNull { it.createdAt }?.createdAt,
                creditBalance = 0.0
            ), null)
        }
    }

    override fun getVendorSummary(callback: (VendorSummary?, String?) -> Unit) {
        getVendors { vendors, error ->
            if (error != null) {
                callback(null, error)
                return@getVendors
            }
            val list = vendors ?: emptyList()
            callback(VendorSummary(
                totalVendors = list.size,
                activeVendors = list.count { it.activeStatus },
                inactiveVendors = list.count { !it.activeStatus },
                totalOutstanding = list.sumOf { it.currentBalance },
                vendorsByCategory = list.groupBy { it.category }.mapValues { it.value.size },
                topRatedVendors = list.sortedByDescending { it.rating }.take(5)
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedVendorsData() {
        val seedData = listOf(
            VendorModel("ven1", "PharmaCorp Nepal", "Rajesh Kumar", "sales@pharmacorp.com", "9801234567", "",
                "Industrial Area", "Kathmandu", "Bagmati", "44600", VendorCategory.PHARMACEUTICAL,
                PaymentTerms.NET_30, 500000.0, 125000.0, 4.5, 45, true, "Reliable supplier",
                System.currentTimeMillis()),
            VendorModel("ven2", "MediSupply Pvt Ltd", "Anita Sharma", "anita@medisupply.com", "9812345678", "9811111111",
                "Thamel Road", "Kathmandu", "Bagmati", "44600", VendorCategory.MEDICAL_EQUIPMENT,
                PaymentTerms.NET_45, 300000.0, 45000.0, 4.2, 28, true, "",
                System.currentTimeMillis()),
            VendorModel("ven3", "HealthCare Distributors", "Suresh Thapa", "info@hcdist.com", "9823456789", "",
                "Ring Road", "Lalitpur", "Bagmati", "44700", VendorCategory.PHARMACEUTICAL,
                PaymentTerms.NET_30, 750000.0, 200000.0, 4.8, 62, true, "Premium partner",
                System.currentTimeMillis())
        )
        seedData.forEach { vendor ->
            vendorsRef.child(vendor.vendorId).setValue(vendor)
        }
    }
}

// ==================== PURCHASE ORDER REPOSITORY IMPLEMENTATION ====================

class PurchaseOrderRepoImpl : PurchaseOrderRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val posRef: DatabaseReference = database.getReference("purchase_orders")

    override fun getPurchaseOrders(callback: (List<PurchaseOrderModel>?, String?) -> Unit) {
        posRef.orderByChild("createdAt").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val orders = snapshot.children.mapNotNull { it.getValue(PurchaseOrderModel::class.java) }
                callback(orders.sortedByDescending { it.createdAt }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getPurchaseOrderById(poId: String, callback: (PurchaseOrderModel?, String?) -> Unit) {
        posRef.child(poId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val po = snapshot.getValue(PurchaseOrderModel::class.java)
                callback(po, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getPurchaseOrdersByVendor(vendorId: String, callback: (List<PurchaseOrderModel>?, String?) -> Unit) {
        posRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val orders = snapshot.children.mapNotNull { it.getValue(PurchaseOrderModel::class.java) }
                    callback(orders.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getPurchaseOrdersByStatus(status: POStatus, callback: (List<PurchaseOrderModel>?, String?) -> Unit) {
        getPurchaseOrders { orders, error ->
            if (error != null) callback(null, error)
            else callback(orders?.filter { it.status == status }, null)
        }
    }

    override fun getOverduePOs(callback: (List<PurchaseOrderModel>?, String?) -> Unit) {
        getPurchaseOrders { orders, error ->
            if (error != null) callback(null, error)
            else {
                val now = System.currentTimeMillis()
                callback(orders?.filter {
                    it.expectedDelivery < now && it.status in listOf(POStatus.SENT, POStatus.PARTIAL)
                }, null)
            }
        }
    }

    override fun createPurchaseOrder(po: PurchaseOrderModel, callback: (Boolean, String?) -> Unit) {
        val id = posRef.push().key ?: return callback(false, "Failed to generate ID")
        val newPO = po.copy(poId = id)
        posRef.child(id).setValue(newPO).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Purchase order created" else it.exception?.message)
        }
    }

    override fun updatePurchaseOrder(po: PurchaseOrderModel, callback: (Boolean, String?) -> Unit) {
        posRef.child(po.poId).setValue(po.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Purchase order updated" else it.exception?.message)
            }
    }

    override fun updatePOStatus(poId: String, status: POStatus, notes: String, callback: (Boolean, String?) -> Unit) {
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "updatedAt" to System.currentTimeMillis()
        )
        when (status) {
            POStatus.SENT -> updates["sentAt"] = System.currentTimeMillis()
            POStatus.RECEIVED -> updates["receivedAt"] = System.currentTimeMillis()
            POStatus.CANCELLED -> {
                updates["cancelledAt"] = System.currentTimeMillis()
                updates["cancellationReason"] = notes
            }
            else -> {}
        }
        posRef.child(poId).updateChildren(updates).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Status updated" else it.exception?.message)
        }
    }

    override fun sendToVendor(poId: String, callback: (Boolean, String?) -> Unit) {
        updatePOStatus(poId, POStatus.SENT, "", callback)
    }

    override fun cancelPO(poId: String, reason: String, callback: (Boolean, String?) -> Unit) {
        updatePOStatus(poId, POStatus.CANCELLED, reason, callback)
    }

    override fun approvePO(poId: String, approvedBy: String, callback: (Boolean, String?) -> Unit) {
        posRef.child(poId).updateChildren(mapOf(
            "status" to POStatus.APPROVED.name,
            "approvedBy" to approvedBy,
            "approvedAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "PO approved" else it.exception?.message)
        }
    }

    override fun getPOSummary(callback: (POSummary?, String?) -> Unit) {
        getPurchaseOrders { orders, error ->
            if (error != null) {
                callback(null, error)
                return@getPurchaseOrders
            }
            val list = orders ?: emptyList()
            val now = System.currentTimeMillis()
            val monthStart = now - (30L * 24 * 60 * 60 * 1000)
            val overdue = list.filter { it.expectedDelivery < now && it.status in listOf(POStatus.SENT, POStatus.PARTIAL) }
            
            callback(POSummary(
                totalPOs = list.size,
                draftPOs = list.count { it.status == POStatus.DRAFT },
                pendingPOs = list.count { it.status == POStatus.PENDING_APPROVAL },
                sentPOs = list.count { it.status == POStatus.SENT },
                partialPOs = list.count { it.status == POStatus.PARTIAL },
                receivedPOs = list.count { it.status == POStatus.RECEIVED },
                cancelledPOs = list.count { it.status == POStatus.CANCELLED },
                totalValue = list.sumOf { it.totalAmount },
                pendingValue = list.filter { it.status in listOf(POStatus.SENT, POStatus.PARTIAL) }.sumOf { it.totalAmount },
                overdueDeliveries = overdue.size,
                thisMonthPOs = list.count { it.createdAt >= monthStart },
                thisMonthValue = list.filter { it.createdAt >= monthStart }.sumOf { it.totalAmount }
            ), null)
        }
    }

    override fun getPOTimeline(poId: String, callback: (List<POStatusTimeline>?, String?) -> Unit) {
        getPurchaseOrderById(poId) { po, error ->
            if (error != null || po == null) {
                callback(null, error ?: "PO not found")
                return@getPurchaseOrderById
            }
            val timeline = mutableListOf(
                POStatusTimeline(POStatus.DRAFT, po.createdAt, po.createdBy, "Order created")
            )
            po.approvedAt?.let {
                timeline.add(POStatusTimeline(POStatus.APPROVED, it, po.approvedBy, "Order approved"))
            }
            po.sentAt?.let {
                timeline.add(POStatusTimeline(POStatus.SENT, it, "System", "Sent to vendor"))
            }
            po.receivedAt?.let {
                timeline.add(POStatusTimeline(POStatus.RECEIVED, it, "System", "Goods received"))
            }
            po.cancelledAt?.let {
                timeline.add(POStatusTimeline(POStatus.CANCELLED, it, "Admin", po.cancellationReason))
            }
            callback(timeline.sortedBy { it.timestamp }, null)
        }
    }

    // Seed data function for development/testing
    fun seedPurchaseOrdersData() {
        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val seedData = listOf(
            PurchaseOrderModel("po1", "PO-2026-001", "ven1", "PharmaCorp Nepal", now, now + 10 * day,
                POStatus.SENT, listOf(
                    POLineItem("l1", "item1", "Paracetamol 500mg", "PARA500", 500, 0, 20.0, 0.0, 0.13, 11300.0)
                ), 10000.0, 1300.0, 0.0, 0.0, 11300.0, PaymentTerms.NET_30, "Urgent requirement",
                "Kathmandu Warehouse", "Admin", "", null, now, null, null, ""),
            PurchaseOrderModel("po2", "PO-2026-002", "ven3", "HealthCare Distributors", now, now + 15 * day,
                POStatus.APPROVED, listOf(
                    POLineItem("l3", "item3", "Metformin 500mg", "MET500", 300, 0, 40.0, 0.0, 0.13, 13560.0)
                ), 12000.0, 1560.0, 0.0, 0.0, 13560.0, PaymentTerms.NET_30, "",
                "Lalitpur Branch", "Admin", "Manager", now, null, null, null, ""),
            PurchaseOrderModel("po3", "PO-2026-003", "ven2", "MediSupply Pvt Ltd", now, now + 20 * day,
                POStatus.DRAFT, listOf(
                    POLineItem("l5", "item5", "Digital Thermometer", "DTHERM", 50, 0, 350.0, 0.0, 0.13, 19775.0)
                ), 17500.0, 2275.0, 0.0, 0.0, 19775.0, PaymentTerms.NET_45, "Medical equipment order",
                "Main Store", "Admin", "", null, null, null, null, "")
        )
        seedData.forEach { po ->
            posRef.child(po.poId).setValue(po)
        }
    }
}

// ==================== PURCHASE RECEIVE REPOSITORY IMPLEMENTATION ====================

class PurchaseReceiveRepoImpl : PurchaseReceiveRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val receivesRef: DatabaseReference = database.getReference("purchase_receives")
    private val posRef: DatabaseReference = database.getReference("purchase_orders")

    override fun getPurchaseReceives(callback: (List<PurchaseReceiveModel>?, String?) -> Unit) {
        receivesRef.orderByChild("createdAt").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val receives = snapshot.children.mapNotNull { it.getValue(PurchaseReceiveModel::class.java) }
                callback(receives.sortedByDescending { it.createdAt }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getPurchaseReceiveById(receiveId: String, callback: (PurchaseReceiveModel?, String?) -> Unit) {
        receivesRef.child(receiveId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val receive = snapshot.getValue(PurchaseReceiveModel::class.java)
                callback(receive, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getPurchaseReceivesByPO(poId: String, callback: (List<PurchaseReceiveModel>?, String?) -> Unit) {
        receivesRef.orderByChild("poId").equalTo(poId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val receives = snapshot.children.mapNotNull { it.getValue(PurchaseReceiveModel::class.java) }
                    callback(receives.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getPurchaseReceivesByVendor(vendorId: String, callback: (List<PurchaseReceiveModel>?, String?) -> Unit) {
        receivesRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val receives = snapshot.children.mapNotNull { it.getValue(PurchaseReceiveModel::class.java) }
                    callback(receives.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getPurchaseReceivesByStatus(status: ReceiveStatus, callback: (List<PurchaseReceiveModel>?, String?) -> Unit) {
        getPurchaseReceives { receives, error ->
            if (error != null) callback(null, error)
            else callback(receives?.filter { it.status == status }, null)
        }
    }

    override fun getPendingReceives(callback: (List<PurchaseReceiveModel>?, String?) -> Unit) {
        getPurchaseReceives { receives, error ->
            if (error != null) callback(null, error)
            else callback(receives?.filter { it.status in listOf(ReceiveStatus.PENDING, ReceiveStatus.PARTIAL) }, null)
        }
    }

    override fun createPurchaseReceive(receive: PurchaseReceiveModel, callback: (Boolean, String?) -> Unit) {
        val id = receivesRef.push().key ?: return callback(false, "Failed to generate ID")
        val newReceive = receive.copy(receiveId = id)
        receivesRef.child(id).setValue(newReceive).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Receipt recorded" else it.exception?.message)
        }
    }

    override fun updatePurchaseReceive(receive: PurchaseReceiveModel, callback: (Boolean, String?) -> Unit) {
        receivesRef.child(receive.receiveId).setValue(receive.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Receipt updated" else it.exception?.message)
            }
    }

    override fun confirmReceipt(receiveId: String, confirmedBy: String, callback: (Boolean, String?) -> Unit) {
        receivesRef.child(receiveId).updateChildren(mapOf(
            "status" to ReceiveStatus.CONFIRMED.name,
            "confirmedBy" to confirmedBy,
            "confirmedAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Receipt confirmed" else it.exception?.message)
        }
    }

    override fun reportDiscrepancy(receiveId: String, notes: String, callback: (Boolean, String?) -> Unit) {
        receivesRef.child(receiveId).updateChildren(mapOf(
            "status" to ReceiveStatus.DISCREPANCY_REPORTED.name,
            "hasDiscrepancy" to true,
            "discrepancyNotes" to notes,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Discrepancy reported" else it.exception?.message)
        }
    }

    override fun getReceiveSummary(callback: (ReceiveSummary?, String?) -> Unit) {
        getPurchaseReceives { receives, error ->
            if (error != null) {
                callback(null, error)
                return@getPurchaseReceives
            }
            val list = receives ?: emptyList()
            callback(ReceiveSummary(
                totalReceives = list.size,
                pendingReceives = list.count { it.status == ReceiveStatus.PENDING },
                partialReceives = list.count { it.status == ReceiveStatus.PARTIAL },
                completedReceives = list.count { it.status == ReceiveStatus.COMPLETE },
                confirmedReceives = list.count { it.status == ReceiveStatus.CONFIRMED },
                withDiscrepancies = list.count { it.hasDiscrepancy },
                totalItemsReceived = list.sumOf { it.totalReceived },
                totalDamagedItems = list.sumOf { it.totalDamaged },
                pendingConfirmation = list.count { it.status in listOf(ReceiveStatus.COMPLETE, ReceiveStatus.PARTIAL) }
            ), null)
        }
    }

    override fun createReceiveFromPO(poId: String, callback: (PurchaseReceiveModel?, String?) -> Unit) {
        posRef.child(poId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val po = snapshot.getValue(PurchaseOrderModel::class.java)
                if (po == null) {
                    callback(null, "Purchase order not found")
                    return
                }
                val receive = PurchaseReceiveModel(
                    receiveId = "",
                    receiveNumber = "RCV-${System.currentTimeMillis()}",
                    poId = po.poId,
                    poNumber = po.poNumber,
                    vendorId = po.vendorId,
                    vendorName = po.vendorName,
                    receivedDate = System.currentTimeMillis(),
                    status = ReceiveStatus.PENDING,
                    lineItems = po.lineItems.map { line ->
                        ReceiveLineItem(
                            lineId = line.lineId,
                            itemId = line.itemId,
                            itemName = line.itemName,
                            itemSku = line.itemSku,
                            orderedQty = line.quantity,
                            receivedQty = 0,
                            damagedQty = 0,
                            acceptedQty = 0,
                            unitPrice = line.unitPrice
                        )
                    },
                    totalOrdered = po.lineItems.sumOf { it.quantity },
                    totalReceived = 0,
                    totalDamaged = 0
                )
                callback(receive, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    // Seed data function for development/testing
    fun seedPurchaseReceivesData() {
        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val seedData = listOf(
            PurchaseReceiveModel("rcv1", "RCV-2026-001", "po1", "PO-2026-001", "ven1", "PharmaCorp Nepal",
                now, ReceiveStatus.PENDING, listOf(
                    ReceiveLineItem("rl1", "item1", "Paracetamol 500mg", "PARA500", 500, 0, 0, 0, 20.0, "", null)
                ), 500, 0, 0, "Awaiting delivery", "Warehouse Staff", "", null, false, ""),
            PurchaseReceiveModel("rcv2", "RCV-2026-002", "po2", "PO-2026-002", "ven3", "HealthCare Distributors",
                now, ReceiveStatus.PARTIAL, listOf(
                    ReceiveLineItem("rl2", "item3", "Metformin 500mg", "MET500", 300, 150, 0, 150, 40.0, "BATCH001", now + 365 * day)
                ), 300, 150, 0, "Partial delivery", "Warehouse Staff", "", null, false, "")
        )
        seedData.forEach { receive ->
            receivesRef.child(receive.receiveId).setValue(receive)
        }
    }
}
