package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*
import com.google.firebase.database.*

// ==================== BILL REPOSITORY IMPLEMENTATION ====================

class BillRepoImpl : BillRepo {
    private val database = FirebaseDatabase.getInstance()
    private val billsRef = database.getReference("bills")

    override fun getAllBills(callback: (List<BillModel>?, String?) -> Unit) {
        billsRef.orderByChild("billDate").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val bills = snapshot.children.mapNotNull { it.getValue(BillModel::class.java) }
                callback(bills.sortedByDescending { it.billDate }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getBillById(billId: String, callback: (BillModel?, String?) -> Unit) {
        billsRef.child(billId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val bill = snapshot.getValue(BillModel::class.java)
                callback(bill, if (bill == null) "Bill not found" else null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun createBill(bill: BillModel, callback: (Boolean, String?) -> Unit) {
        val id = billsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newBill = bill.copy(id = id)
        billsRef.child(id).setValue(newBill).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Bill created" else it.exception?.message)
        }
    }

    override fun updateBill(bill: BillModel, callback: (Boolean, String?) -> Unit) {
        billsRef.child(bill.id).setValue(bill.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Bill updated" else it.exception?.message)
            }
    }

    override fun deleteBill(billId: String, callback: (Boolean, String?) -> Unit) {
        billsRef.child(billId).removeValue().addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Bill deleted" else it.exception?.message)
        }
    }

    override fun getBillsByStatus(status: BillStatus, callback: (List<BillModel>?, String?) -> Unit) {
        getAllBills { bills, error ->
            if (error != null) callback(null, error)
            else callback(bills?.filter { it.status == status }, null)
        }
    }

    override fun getBillsByVendor(vendorId: String, callback: (List<BillModel>?, String?) -> Unit) {
        billsRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val bills = snapshot.children.mapNotNull { it.getValue(BillModel::class.java) }
                    callback(bills.sortedByDescending { it.billDate }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getOverdueBills(callback: (List<BillModel>?, String?) -> Unit) {
        getAllBills { bills, error ->
            if (error != null) callback(null, error)
            else callback(bills?.filter { it.status == BillStatus.OVERDUE }, null)
        }
    }

    override fun getUpcomingDueBills(daysAhead: Int, callback: (List<BillModel>?, String?) -> Unit) {
        val now = System.currentTimeMillis()
        val cutoff = now + (daysAhead * 24 * 60 * 60 * 1000L)
        getAllBills { bills, error ->
            if (error != null) callback(null, error)
            else callback(bills?.filter {
                it.status in listOf(BillStatus.OPEN, BillStatus.PARTIAL) &&
                it.dueDate in now..cutoff
            }, null)
        }
    }

    override fun getBillsByPO(poId: String, callback: (List<BillModel>?, String?) -> Unit) {
        billsRef.orderByChild("linkedPOId").equalTo(poId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val bills = snapshot.children.mapNotNull { it.getValue(BillModel::class.java) }
                    callback(bills, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun recordPayment(billId: String, payment: BillPaymentRecord, callback: (Boolean, String?) -> Unit) {
        getBillById(billId) { bill, error ->
            if (error != null || bill == null) {
                callback(false, error ?: "Bill not found")
                return@getBillById
            }
            val newPaidAmount = bill.paidAmount + payment.amount
            val newAmountDue = bill.totalAmount - newPaidAmount
            val newStatus = when {
                newAmountDue <= 0 -> BillStatus.PAID
                newPaidAmount > 0 -> BillStatus.PARTIAL
                else -> bill.status
            }
            val updatedBill = bill.copy(
                paidAmount = newPaidAmount,
                amountDue = newAmountDue,
                status = newStatus,
                paymentHistory = bill.paymentHistory + payment,
                updatedAt = System.currentTimeMillis()
            )
            updateBill(updatedBill, callback)
        }
    }

    override fun markAsPaid(billId: String, callback: (Boolean, String?) -> Unit) {
        getBillById(billId) { bill, error ->
            if (error != null || bill == null) {
                callback(false, error ?: "Bill not found")
                return@getBillById
            }
            val updatedBill = bill.copy(
                status = BillStatus.PAID,
                paidAmount = bill.totalAmount,
                amountDue = 0.0,
                updatedAt = System.currentTimeMillis()
            )
            updateBill(updatedBill, callback)
        }
    }

    override fun voidBill(billId: String, callback: (Boolean, String?) -> Unit) {
        getBillById(billId) { bill, error ->
            if (error != null || bill == null) {
                callback(false, error ?: "Bill not found")
                return@getBillById
            }
            val updatedBill = bill.copy(
                status = BillStatus.VOID,
                updatedAt = System.currentTimeMillis()
            )
            updateBill(updatedBill, callback)
        }
    }

    override fun getBillSummary(callback: (BillSummary?, String?) -> Unit) {
        getAllBills { bills, error ->
            if (error != null) {
                callback(null, error)
                return@getAllBills
            }
            val activeBills = bills?.filter { it.status != BillStatus.VOID } ?: emptyList()
            val now = System.currentTimeMillis()
            val sevenDaysLater = now + (7 * 24 * 60 * 60 * 1000L)
            callback(BillSummary(
                totalBills = activeBills.size,
                openBills = activeBills.count { it.status == BillStatus.OPEN },
                overdueBills = activeBills.count { it.status == BillStatus.OVERDUE },
                partialBills = activeBills.count { it.status == BillStatus.PARTIAL },
                paidBills = activeBills.count { it.status == BillStatus.PAID },
                totalPayables = activeBills.filter { it.status in listOf(BillStatus.OPEN, BillStatus.PARTIAL, BillStatus.OVERDUE) }.sumOf { it.amountDue },
                overdueAmount = activeBills.filter { it.status == BillStatus.OVERDUE }.sumOf { it.amountDue },
                upcomingDueAmount = activeBills.filter { it.status in listOf(BillStatus.OPEN, BillStatus.PARTIAL) && it.dueDate in now..sevenDaysLater }.sumOf { it.amountDue },
                thisPeriodPayments = activeBills.sumOf { it.paidAmount }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedBillsData() {
        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val seedData = listOf(
            BillModel(
                id = "bill_001", billNumber = "BILL-2026-001", vendorId = "ven1", vendorName = "PharmaCorp Nepal",
                billDate = now, dueDate = now + 15 * day, status = BillStatus.OPEN,
                lineItems = listOf(BillLineItem("item_001", "Paracetamol 500mg", 100, "Strip", 15.0, 1500.0)),
                subTotal = 1500.0, tax = 195.0, totalAmount = 1695.0, paidAmount = 0.0, amountDue = 1695.0,
                linkedPOId = "po1", linkedPONumber = "PO-2026-001"
            ),
            BillModel(
                id = "bill_002", billNumber = "BILL-2026-002", vendorId = "ven2", vendorName = "MediSupply Pvt Ltd",
                billDate = now, dueDate = now + 30 * day, status = BillStatus.OPEN,
                lineItems = listOf(BillLineItem("item_002", "Metformin 500mg", 200, "Strip", 8.0, 1600.0)),
                subTotal = 1600.0, tax = 208.0, totalAmount = 1808.0, paidAmount = 0.0, amountDue = 1808.0,
                linkedPOId = "po2", linkedPONumber = "PO-2026-002"
            )
        )
        seedData.forEach { bill ->
            billsRef.child(bill.id).setValue(bill)
        }
    }
}

// ==================== PAYMENT MADE REPOSITORY IMPLEMENTATION ====================

class PaymentMadeRepoImpl : PaymentMadeRepo {
    private val database = FirebaseDatabase.getInstance()
    private val paymentsRef = database.getReference("payments_made")

    override fun getAllPayments(callback: (List<PaymentMadeModel>?, String?) -> Unit) {
        paymentsRef.orderByChild("paymentDate").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val payments = snapshot.children.mapNotNull { it.getValue(PaymentMadeModel::class.java) }
                callback(payments.sortedByDescending { it.paymentDate }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getPaymentById(paymentId: String, callback: (PaymentMadeModel?, String?) -> Unit) {
        paymentsRef.child(paymentId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val payment = snapshot.getValue(PaymentMadeModel::class.java)
                callback(payment, if (payment == null) "Payment not found" else null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun createPayment(payment: PaymentMadeModel, callback: (Boolean, String?) -> Unit) {
        val id = paymentsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newPayment = payment.copy(id = id)
        paymentsRef.child(id).setValue(newPayment).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Payment created" else it.exception?.message)
        }
    }

    override fun updatePayment(payment: PaymentMadeModel, callback: (Boolean, String?) -> Unit) {
        paymentsRef.child(payment.id).setValue(payment)
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Payment updated" else it.exception?.message)
            }
    }

    override fun getPaymentsByVendor(vendorId: String, callback: (List<PaymentMadeModel>?, String?) -> Unit) {
        paymentsRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val payments = snapshot.children.mapNotNull { it.getValue(PaymentMadeModel::class.java) }
                    callback(payments.sortedByDescending { it.paymentDate }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getPaymentsByDateRange(startDate: Long, endDate: Long, callback: (List<PaymentMadeModel>?, String?) -> Unit) {
        getAllPayments { payments, error ->
            if (error != null) callback(null, error)
            else callback(payments?.filter { it.paymentDate in startDate..endDate }, null)
        }
    }

    override fun getPaymentsByMode(mode: PaymentMode, callback: (List<PaymentMadeModel>?, String?) -> Unit) {
        getAllPayments { payments, error ->
            if (error != null) callback(null, error)
            else callback(payments?.filter { it.paymentMode == mode }, null)
        }
    }

    override fun getPaymentsByStatus(status: PaymentMadeStatus, callback: (List<PaymentMadeModel>?, String?) -> Unit) {
        getAllPayments { payments, error ->
            if (error != null) callback(null, error)
            else callback(payments?.filter { it.status == status }, null)
        }
    }

    override fun confirmPayment(paymentId: String, callback: (Boolean, String?) -> Unit) {
        paymentsRef.child(paymentId).updateChildren(mapOf(
            "status" to PaymentMadeStatus.COMPLETED.name,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Payment confirmed" else it.exception?.message)
        }
    }

    override fun cancelPayment(paymentId: String, callback: (Boolean, String?) -> Unit) {
        paymentsRef.child(paymentId).updateChildren(mapOf(
            "status" to PaymentMadeStatus.CANCELLED.name,
            "updatedAt" to System.currentTimeMillis()
        )).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Payment cancelled" else it.exception?.message)
        }
    }

    override fun getPaymentSummary(callback: (PaymentSummary?, String?) -> Unit) {
        getAllPayments { payments, error ->
            if (error != null) {
                callback(null, error)
                return@getAllPayments
            }
            val activePayments = payments?.filter { it.status != PaymentMadeStatus.CANCELLED } ?: emptyList()
            val thisMonth = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
            callback(PaymentSummary(
                totalPayments = activePayments.size,
                pendingPayments = activePayments.count { it.status == PaymentMadeStatus.PENDING },
                completedPayments = activePayments.count { it.status == PaymentMadeStatus.COMPLETED },
                totalPaidAmount = activePayments.filter { it.status == PaymentMadeStatus.COMPLETED }.sumOf { it.amount },
                thisPeriodAmount = activePayments.filter { it.paymentDate >= thisMonth && it.status == PaymentMadeStatus.COMPLETED }.sumOf { it.amount }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedPaymentsData() {
        val now = System.currentTimeMillis()
        val seedData = listOf(
            PaymentMadeModel(
                id = "pay_001", paymentNumber = "PAY-2026-001", vendorId = "ven1", vendorName = "PharmaCorp Nepal",
                paymentDate = now, paymentMode = PaymentMode.BANK_TRANSFER, referenceNumber = "TXN12345",
                amount = 1695.0, linkedBills = listOf(BillAllocation("bill_001", "BILL-2026-001", 1695.0, 1695.0)),
                notes = "Full payment", status = PaymentMadeStatus.COMPLETED, createdBy = "Admin"
            )
        )
        seedData.forEach { payment ->
            paymentsRef.child(payment.id).setValue(payment)
        }
    }
}

// ==================== VENDOR CREDIT REPOSITORY IMPLEMENTATION ====================

class VendorCreditRepoImpl : VendorCreditRepo {
    private val database = FirebaseDatabase.getInstance()
    private val creditsRef = database.getReference("vendor_credits")

    override fun getAllCredits(callback: (List<VendorCreditModel>?, String?) -> Unit) {
        creditsRef.orderByChild("creditDate").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val credits = snapshot.children.mapNotNull { it.getValue(VendorCreditModel::class.java) }
                callback(credits.sortedByDescending { it.creditDate }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getCreditById(creditId: String, callback: (VendorCreditModel?, String?) -> Unit) {
        creditsRef.child(creditId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val credit = snapshot.getValue(VendorCreditModel::class.java)
                callback(credit, if (credit == null) "Credit not found" else null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun createCredit(credit: VendorCreditModel, callback: (Boolean, String?) -> Unit) {
        val id = creditsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newCredit = credit.copy(id = id)
        creditsRef.child(id).setValue(newCredit).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Credit created" else it.exception?.message)
        }
    }

    override fun updateCredit(credit: VendorCreditModel, callback: (Boolean, String?) -> Unit) {
        creditsRef.child(credit.id).setValue(credit.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Credit updated" else it.exception?.message)
            }
    }

    override fun getCreditsByVendor(vendorId: String, callback: (List<VendorCreditModel>?, String?) -> Unit) {
        creditsRef.orderByChild("vendorId").equalTo(vendorId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val credits = snapshot.children.mapNotNull { it.getValue(VendorCreditModel::class.java) }
                    callback(credits.sortedByDescending { it.creditDate }, null)
                }
                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getCreditsByStatus(status: CreditStatus, callback: (List<VendorCreditModel>?, String?) -> Unit) {
        getAllCredits { credits, error ->
            if (error != null) callback(null, error)
            else callback(credits?.filter { it.status == status }, null)
        }
    }

    override fun getCreditsByReason(reason: CreditReason, callback: (List<VendorCreditModel>?, String?) -> Unit) {
        getAllCredits { credits, error ->
            if (error != null) callback(null, error)
            else callback(credits?.filter { it.reason == reason }, null)
        }
    }

    override fun getAvailableCredits(vendorId: String, callback: (List<VendorCreditModel>?, String?) -> Unit) {
        getCreditsByVendor(vendorId) { credits, error ->
            if (error != null) callback(null, error)
            else callback(credits?.filter {
                it.status in listOf(CreditStatus.OPEN, CreditStatus.PARTIAL) && it.balanceAmount > 0
            }, null)
        }
    }

    override fun applyToBill(creditId: String, application: CreditApplication, callback: (Boolean, String?) -> Unit) {
        getCreditById(creditId) { credit, error ->
            if (error != null || credit == null) {
                callback(false, error ?: "Credit not found")
                return@getCreditById
            }
            if (application.appliedAmount > credit.balanceAmount) {
                callback(false, "Applied amount exceeds available balance")
                return@getCreditById
            }
            val newAppliedAmount = credit.appliedAmount + application.appliedAmount
            val newBalanceAmount = credit.totalAmount - newAppliedAmount
            val newStatus = when {
                newBalanceAmount <= 0 -> CreditStatus.APPLIED
                newAppliedAmount > 0 -> CreditStatus.PARTIAL
                else -> credit.status
            }
            val updatedCredit = credit.copy(
                appliedAmount = newAppliedAmount,
                balanceAmount = newBalanceAmount,
                status = newStatus,
                applicationHistory = credit.applicationHistory + application,
                updatedAt = System.currentTimeMillis()
            )
            updateCredit(updatedCredit, callback)
        }
    }

    override fun voidCredit(creditId: String, callback: (Boolean, String?) -> Unit) {
        getCreditById(creditId) { credit, error ->
            if (error != null || credit == null) {
                callback(false, error ?: "Credit not found")
                return@getCreditById
            }
            if (credit.appliedAmount > 0) {
                callback(false, "Cannot void credit with applied amounts")
                return@getCreditById
            }
            val updatedCredit = credit.copy(
                status = CreditStatus.VOID,
                updatedAt = System.currentTimeMillis()
            )
            updateCredit(updatedCredit, callback)
        }
    }

    override fun getCreditSummary(callback: (CreditSummary?, String?) -> Unit) {
        getAllCredits { credits, error ->
            if (error != null) {
                callback(null, error)
                return@getAllCredits
            }
            val activeCredits = credits?.filter { it.status != CreditStatus.VOID } ?: emptyList()
            callback(CreditSummary(
                totalCredits = activeCredits.size,
                openCredits = activeCredits.count { it.status == CreditStatus.OPEN },
                partialCredits = activeCredits.count { it.status == CreditStatus.PARTIAL },
                appliedCredits = activeCredits.count { it.status == CreditStatus.APPLIED },
                totalCreditAmount = activeCredits.sumOf { it.totalAmount },
                availableBalance = activeCredits.filter { it.status in listOf(CreditStatus.OPEN, CreditStatus.PARTIAL) }.sumOf { it.balanceAmount }
            ), null)
        }
    }

    // Seed data function for development/testing
    fun seedCreditsData() {
        val now = System.currentTimeMillis()
        val seedData = listOf(
            VendorCreditModel(
                id = "credit_001", creditNumber = "CN-2026-001", vendorId = "ven1", vendorName = "PharmaCorp Nepal",
                creditDate = now, reason = CreditReason.DAMAGED,
                lineItems = listOf(CreditLineItem("item_001", "Damaged items", 10, "Strip", 15.0, 150.0)),
                totalAmount = 150.0, appliedAmount = 0.0, balanceAmount = 150.0, status = CreditStatus.OPEN,
                notes = "Items damaged during transit"
            )
        )
        seedData.forEach { credit ->
            creditsRef.child(credit.id).setValue(credit)
        }
    }
}

// ==================== PAYABLES DASHBOARD REPOSITORY IMPLEMENTATION ====================

class PayablesDashboardRepoImpl : PayablesDashboardRepo {
    private val billRepo = BillRepoImpl()
    private val paymentRepo = PaymentMadeRepoImpl()
    private val creditRepo = VendorCreditRepoImpl()

    override fun getDashboardData(callback: (PayablesDashboardData?, String?) -> Unit) {
        billRepo.getBillSummary { billSummary, _ ->
            paymentRepo.getPaymentSummary { paymentSummary, _ ->
                creditRepo.getCreditSummary { creditSummary, _ ->
                    billRepo.getAllBills { allBills, _ ->
                        billRepo.getOverdueBills { overdueBills, _ ->
                            billRepo.getUpcomingDueBills(7) { upcomingBills, _ ->
                                paymentRepo.getAllPayments { allPayments, _ ->
                                    callback(
                                        PayablesDashboardData(
                                            billSummary = billSummary ?: BillSummary(),
                                            paymentSummary = paymentSummary ?: PaymentSummary(),
                                            creditSummary = creditSummary ?: CreditSummary(),
                                            recentBills = (allBills ?: emptyList()).take(5),
                                            overdueBills = overdueBills ?: emptyList(),
                                            recentPayments = (allPayments ?: emptyList()).take(5),
                                            upcomingDueBills = upcomingBills ?: emptyList()
                                        ),
                                        null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun refreshDashboard(callback: (Boolean, String?) -> Unit) {
        callback(true, null)
    }
}
