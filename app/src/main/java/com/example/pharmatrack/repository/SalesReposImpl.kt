package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*
import com.google.firebase.database.*

class SalesOrderRepoImpl : SalesOrderRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val ordersRef: DatabaseReference = database.getReference("sales_orders")

    override fun getOrders(callback: (List<SalesOrderModel>?, String?) -> Unit) {
        ordersRef.orderByChild("createdAt").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val orders = mutableListOf<SalesOrderModel>()
                for (data in snapshot.children) {
                    val order = data.getValue(SalesOrderModel::class.java)
                    if (order != null) orders.add(order)
                }
                callback(orders.sortedByDescending { it.createdAt }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getOrderById(orderId: String, callback: (SalesOrderModel?, String?) -> Unit) {
        ordersRef.child(orderId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                callback(snapshot.getValue(SalesOrderModel::class.java), null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getOrdersByCustomer(customerId: String, callback: (List<SalesOrderModel>?, String?) -> Unit) {
        ordersRef.orderByChild("customerId").equalTo(customerId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val orders = snapshot.children.mapNotNull { it.getValue(SalesOrderModel::class.java) }
                    callback(orders.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getOrdersByStatus(status: OrderStatus, callback: (List<SalesOrderModel>?, String?) -> Unit) {
        getOrders { orders, error ->
            if (error != null) callback(null, error)
            else callback(orders?.filter { it.status == status }, null)
        }
    }

    override fun createOrder(order: SalesOrderModel, callback: (Boolean, String?) -> Unit) {
        val id = ordersRef.push().key ?: return callback(false, "Failed to generate ID")
        val newOrder = order.copy(orderId = id)
        ordersRef.child(id).setValue(newOrder).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Order created" else it.exception?.message)
        }
    }

    override fun updateOrder(order: SalesOrderModel, callback: (Boolean, String?) -> Unit) {
        ordersRef.child(order.orderId).setValue(order.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Order updated" else it.exception?.message)
            }
    }

    override fun updateOrderStatus(orderId: String, status: OrderStatus, callback: (Boolean, String?) -> Unit) {
        val updates = mapOf(
            "status" to status.name,
            "updatedAt" to System.currentTimeMillis()
        )
        ordersRef.child(orderId).updateChildren(updates).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Status updated" else it.exception?.message)
        }
    }

    override fun shipOrder(orderId: String, callback: (Boolean, String?) -> Unit) {
        val updates = mapOf(
            "status" to OrderStatus.SHIPPED.name,
            "shippedAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )
        ordersRef.child(orderId).updateChildren(updates).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Order shipped" else it.exception?.message)
        }
    }

    override fun cancelOrder(orderId: String, reason: String, callback: (Boolean, String?) -> Unit) {
        val updates = mapOf(
            "status" to OrderStatus.CANCELLED.name,
            "notes" to reason,
            "updatedAt" to System.currentTimeMillis()
        )
        ordersRef.child(orderId).updateChildren(updates).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Order cancelled" else it.exception?.message)
        }
    }

    override fun getSalesSummary(callback: (SalesSummary?, String?) -> Unit) {
        getOrders { orders, error ->
            if (error != null) {
                callback(null, error)
                return@getOrders
            }
            val list = orders ?: emptyList()
            val today = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
            callback(SalesSummary(
                totalOrders = list.size,
                totalRevenue = list.sumOf { it.totalAmount },
                pendingOrders = list.count { it.status == OrderStatus.PENDING },
                processingOrders = list.count { it.status == OrderStatus.PROCESSING },
                shippedOrders = list.count { it.status == OrderStatus.SHIPPED },
                completedOrders = list.count { it.status == OrderStatus.DELIVERED },
                todayOrders = list.count { it.createdAt >= today },
                todayRevenue = list.filter { it.createdAt >= today }.sumOf { it.totalAmount }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedOrdersData() {
        val seedData = listOf(
            SalesOrderModel("ord1", "cust1", "City Pharmacy", "9801234567",
                listOf(OrderLineItem("item1", "Paracetamol 500mg", 50, 25.0, 0.0, 1250.0),
                       OrderLineItem("item2", "Amoxicillin 250mg", 20, 85.0, 0.0, 1700.0)),
                2950.0, 383.5, 0.0, 3333.5, OrderStatus.PENDING, PaymentStatus.UNPAID, "",
                "Urgent delivery needed", "Kathmandu-1", System.currentTimeMillis(), System.currentTimeMillis(), null, null, "Admin"),
            SalesOrderModel("ord2", "cust2", "HealthCare Hospital", "9812345678",
                listOf(OrderLineItem("item3", "Metformin 500mg", 100, 45.0, 0.0, 4500.0)),
                4500.0, 585.0, 200.0, 4885.0, OrderStatus.CONFIRMED, PaymentStatus.PAID, "Bank Transfer",
                "", "Lalitpur-5", System.currentTimeMillis(), System.currentTimeMillis(), null, null, "Admin")
        )
        seedData.forEach { order ->
            ordersRef.child(order.orderId).setValue(order)
        }
    }
}

class CustomerRepoImpl : CustomerRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val customersRef: DatabaseReference = database.getReference("customers")
    private val ordersRef: DatabaseReference = database.getReference("sales_orders")

    override fun getCustomers(callback: (List<CustomerModel>?, String?) -> Unit) {
        customersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val customers = snapshot.children.mapNotNull { it.getValue(CustomerModel::class.java) }
                callback(customers.sortedBy { it.name }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getCustomerById(customerId: String, callback: (CustomerModel?, String?) -> Unit) {
        customersRef.child(customerId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val customer = snapshot.getValue(CustomerModel::class.java)
                callback(customer, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getCustomersByType(type: CustomerType, callback: (List<CustomerModel>?, String?) -> Unit) {
        getCustomers { customers, error ->
            if (error != null) callback(null, error)
            else callback(customers?.filter { it.type == type }, null)
        }
    }

    override fun searchCustomers(query: String, callback: (List<CustomerModel>?, String?) -> Unit) {
        getCustomers { customers, error ->
            if (error != null) callback(null, error)
            else {
                val q = query.lowercase()
                callback(customers?.filter {
                    it.name.lowercase().contains(q) ||
                    it.phone.contains(q) ||
                    it.email.lowercase().contains(q) ||
                    it.city.lowercase().contains(q)
                }, null)
            }
        }
    }

    override fun createCustomer(customer: CustomerModel, callback: (Boolean, String?) -> Unit) {
        val id = customersRef.push().key ?: return callback(false, "Failed to generate ID")
        val newCustomer = customer.copy(customerId = id)
        customersRef.child(id).setValue(newCustomer).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Customer created" else it.exception?.message)
        }
    }

    override fun updateCustomer(customer: CustomerModel, callback: (Boolean, String?) -> Unit) {
        customersRef.child(customer.customerId).setValue(customer).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Customer updated" else it.exception?.message)
        }
    }

    override fun deleteCustomer(customerId: String, callback: (Boolean, String?) -> Unit) {
        customersRef.child(customerId).updateChildren(mapOf("isActive" to false)).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Customer deactivated" else it.exception?.message)
        }
    }

    override fun getCustomerOrders(customerId: String, callback: (List<SalesOrderModel>?, String?) -> Unit) {
        ordersRef.orderByChild("customerId").equalTo(customerId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val orders = snapshot.children.mapNotNull { it.getValue(SalesOrderModel::class.java) }
                    callback(orders.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getCustomerSummary(callback: (CustomerSummary?, String?) -> Unit) {
        getCustomers { customers, error ->
            if (error != null) {
                callback(null, error)
                return@getCustomers
            }
            val list = customers ?: emptyList()
            val monthStart = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            callback(CustomerSummary(
                totalCustomers = list.size,
                activeCustomers = list.count { it.isActive },
                newCustomersThisMonth = list.count { it.createdAt >= monthStart },
                totalOutstanding = list.sumOf { it.currentBalance },
                customersByType = list.groupBy { it.type }.mapValues { it.value.size }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedCustomersData() {
        val seedData = listOf(
            CustomerModel("cust1", "City Pharmacy", "city@pharmacy.com", "9801234567", "9801111111",
                CustomerType.PHARMACY, "New Road", "Kathmandu", "Bagmati", "44600",
                50000.0, 5000.0, 125000.0, 15, listOf("Paracetamol", "Amoxicillin"), "", true,
                System.currentTimeMillis(), System.currentTimeMillis()),
            CustomerModel("cust2", "HealthCare Hospital", "info@healthcare.com", "9812345678", "",
                CustomerType.HOSPITAL, "Ring Road", "Lalitpur", "Bagmati", "44700",
                200000.0, 45000.0, 850000.0, 52, listOf("Insulin", "Antibiotics"), "Premium customer", true,
                System.currentTimeMillis(), System.currentTimeMillis()),
            CustomerModel("cust3", "MedPlus Retail", "medplus@email.com", "9823456789", "9822222222",
                CustomerType.RETAIL, "Durbar Marg", "Bhaktapur", "Bagmati", "44800",
                25000.0, 2500.0, 45000.0, 8, emptyList(), "", true,
                System.currentTimeMillis(), System.currentTimeMillis())
        )
        seedData.forEach { customer ->
            customersRef.child(customer.customerId).setValue(customer)
        }
    }
}

class InvoiceRepoImpl : InvoiceRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val invoicesRef: DatabaseReference = database.getReference("invoices")

    override fun getInvoices(callback: (List<InvoiceModel>?, String?) -> Unit) {
        invoicesRef.orderByChild("createdAt").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val invoices = snapshot.children.mapNotNull { it.getValue(InvoiceModel::class.java) }
                callback(invoices.sortedByDescending { it.createdAt }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getInvoiceById(invoiceId: String, callback: (InvoiceModel?, String?) -> Unit) {
        invoicesRef.child(invoiceId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val invoice = snapshot.getValue(InvoiceModel::class.java)
                callback(invoice, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getInvoicesByCustomer(customerId: String, callback: (List<InvoiceModel>?, String?) -> Unit) {
        invoicesRef.orderByChild("customerId").equalTo(customerId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val invoices = snapshot.children.mapNotNull { it.getValue(InvoiceModel::class.java) }
                    callback(invoices.sortedByDescending { it.createdAt }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getInvoicesByStatus(status: InvoiceStatus, callback: (List<InvoiceModel>?, String?) -> Unit) {
        getInvoices { invoices, error ->
            if (error != null) callback(null, error)
            else callback(invoices?.filter { it.status == status }, null)
        }
    }

    override fun getOverdueInvoices(callback: (List<InvoiceModel>?, String?) -> Unit) {
        getInvoices { invoices, error ->
            if (error != null) callback(null, error)
            else callback(invoices?.filter { it.isOverdue }, null)
        }
    }

    override fun createInvoice(invoice: InvoiceModel, callback: (Boolean, String?) -> Unit) {
        val id = invoicesRef.push().key ?: return callback(false, "Failed to generate ID")
        val newInvoice = invoice.copy(invoiceId = id)
        invoicesRef.child(id).setValue(newInvoice).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Invoice created" else it.exception?.message)
        }
    }

    override fun updateInvoice(invoice: InvoiceModel, callback: (Boolean, String?) -> Unit) {
        invoicesRef.child(invoice.invoiceId).setValue(invoice.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Invoice updated" else it.exception?.message)
            }
    }

    override fun recordPayment(invoiceId: String, payment: PaymentRecord, callback: (Boolean, String?) -> Unit) {
        getInvoiceById(invoiceId) { invoice, error ->
            if (error != null || invoice == null) {
                callback(false, error ?: "Invoice not found")
                return@getInvoiceById
            }
            val newPaid = invoice.paidAmount + payment.amount
            val newDue = (invoice.totalAmount - newPaid).coerceAtLeast(0.0)
            val newStatus = when {
                newDue <= 0 -> InvoiceStatus.PAID
                newPaid > 0 -> InvoiceStatus.PARTIAL
                else -> invoice.status
            }
            val updatedInvoice = invoice.copy(
                paidAmount = newPaid,
                dueAmount = newDue,
                status = newStatus,
                payments = invoice.payments + payment.copy(paymentId = "pay_${System.currentTimeMillis()}"),
                updatedAt = System.currentTimeMillis()
            )
            updateInvoice(updatedInvoice, callback)
        }
    }

    override fun voidInvoice(invoiceId: String, reason: String, callback: (Boolean, String?) -> Unit) {
        invoicesRef.child(invoiceId).updateChildren(mapOf(
            "status" to InvoiceStatus.VOID.name,
            "notes" to reason,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Invoice voided" else it.exception?.message)
        }
    }

    override fun getInvoiceSummary(callback: (InvoiceSummary?, String?) -> Unit) {
        getInvoices { invoices, error ->
            if (error != null) {
                callback(null, error)
                return@getInvoices
            }
            val list = invoices ?: emptyList()
            val monthStart = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            val overdue = list.filter { it.isOverdue }
            callback(InvoiceSummary(
                totalInvoices = list.size,
                totalAmount = list.sumOf { it.totalAmount },
                paidAmount = list.sumOf { it.paidAmount },
                pendingAmount = list.sumOf { it.dueAmount },
                overdueCount = overdue.size,
                overdueAmount = overdue.sumOf { it.dueAmount },
                thisMonthInvoices = list.count { it.createdAt >= monthStart },
                thisMonthAmount = list.filter { it.createdAt >= monthStart }.sumOf { it.totalAmount }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedInvoicesData() {
        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val seedData = listOf(
            InvoiceModel("inv1", "INV-2026-001", "ord1", "cust1", "City Pharmacy", "New Road, Kathmandu",
                listOf(InvoiceLineItem("item1", "Paracetamol 500mg", "", 50, 25.0, 13.0, 0.0, 1412.5)),
                1250.0, 162.5, 0.0, 1412.5, 0.0, 1412.5, InvoiceStatus.SENT, now + 15 * day,
                emptyList(), "", now, now),
            InvoiceModel("inv2", "INV-2026-002", "ord2", "cust2", "HealthCare Hospital", "Ring Road, Lalitpur",
                listOf(InvoiceLineItem("item3", "Metformin 500mg", "", 100, 45.0, 13.0, 0.0, 5085.0)),
                4500.0, 585.0, 200.0, 4885.0, 4885.0, 0.0, InvoiceStatus.PAID, now - 5 * day,
                listOf(PaymentRecord("pay1", 4885.0, "Bank Transfer", "TXN123456", "", "Admin", now)),
                "", now, now),
            InvoiceModel("inv3", "INV-2026-003", "ord3", "cust3", "MedPlus Retail", "Durbar Marg, Bhaktapur",
                listOf(InvoiceLineItem("item4", "Omeprazole 20mg", "", 30, 65.0, 13.0, 0.0, 2203.5)),
                1950.0, 253.5, 0.0, 2203.5, 1000.0, 1203.5, InvoiceStatus.PARTIAL, now + 10 * day,
                listOf(PaymentRecord("pay2", 1000.0, "Cash", "", "Partial payment", "Admin", now)),
                "", now, now)
        )
        seedData.forEach { invoice ->
            invoicesRef.child(invoice.invoiceId).setValue(invoice)
        }
    }
}
