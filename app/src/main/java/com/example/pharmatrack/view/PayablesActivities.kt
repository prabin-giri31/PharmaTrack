package com.example.pharmatrack.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.screens.payables.*
import com.example.pharmatrack.ui.theme.PharmaTrackTheme
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.PayablesViewModel
import com.example.pharmatrack.viewModel.PurchaseViewModel

/**
 * Bills Dashboard Activity - Main entry point for Payables module
 */
class BillsDashboardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Payables"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    BillsDashboardScreen(
                        viewModel = payablesViewModel,
                        onNavigateToBillsList = {
                            startActivity(android.content.Intent(this@BillsDashboardActivity, BillsListActivity::class.java))
                        },
                        onNavigateToPayments = {
                            startActivity(android.content.Intent(this@BillsDashboardActivity, PaymentListActivity::class.java))
                        },
                        onNavigateToCredits = {
                            startActivity(android.content.Intent(this@BillsDashboardActivity, CreditListActivity::class.java))
                        },
                        onNavigateToBillDetail = { billId ->
                            startActivity(android.content.Intent(this@BillsDashboardActivity, BillDetailActivity::class.java).apply {
                                putExtra("billId", billId)
                            })
                        },
                        onNavigateToCreateBill = {
                            startActivity(android.content.Intent(this@BillsDashboardActivity, CreateBillActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * Bills List Activity
 */
class BillsListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Bills"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    BillsListScreen(
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToBillDetail = { billId ->
                            startActivity(android.content.Intent(this@BillsListActivity, BillDetailActivity::class.java).apply {
                                putExtra("billId", billId)
                            })
                        },
                        onNavigateToCreateBill = {
                            startActivity(android.content.Intent(this@BillsListActivity, CreateBillActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * Bill Detail Activity
 */
class BillDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val billId = intent.getStringExtra("billId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Bill Details"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    BillDetailScreen(
                        billId = billId,
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToEdit = { id ->
                            startActivity(android.content.Intent(this@BillDetailActivity, CreateBillActivity::class.java).apply {
                                putExtra("billId", id)
                            })
                        },
                        onNavigateToRecordPayment = { id ->
                            startActivity(android.content.Intent(this@BillDetailActivity, RecordPaymentActivity::class.java).apply {
                                putExtra("billId", id)
                            })
                        }
                    )
                }
            }
        }
    }
}

/**
 * Create Bill Activity
 */
class CreateBillActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val billId = intent.getStringExtra("billId")
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = if (billId != null) "Edit Bill" else "Create Bill"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    val purchaseViewModel: PurchaseViewModel = viewModel()
                    CreateBillScreen(
                        viewModel = payablesViewModel,
                        purchaseViewModel = purchaseViewModel,
                        onNavigateBack = { finish() },
                        existingBillId = billId
                    )
                }
            }
        }
    }
}

/**
 * Payment List Activity
 */
class PaymentListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Payments"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    PaymentListScreen(
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToPaymentDetail = { paymentId ->
                            startActivity(android.content.Intent(this@PaymentListActivity, PaymentDetailActivity::class.java).apply {
                                putExtra("paymentId", paymentId)
                            })
                        },
                        onNavigateToRecordPayment = {
                            startActivity(android.content.Intent(this@PaymentListActivity, RecordPaymentActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * Payment Detail Activity
 */
class PaymentDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val paymentId = intent.getStringExtra("paymentId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Payment Details"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    PaymentDetailScreen(
                        paymentId = paymentId,
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToBill = { billId ->
                            startActivity(android.content.Intent(this@PaymentDetailActivity, BillDetailActivity::class.java).apply {
                                putExtra("billId", billId)
                            })
                        }
                    )
                }
            }
        }
    }
}

/**
 * Record Payment Activity
 */
class RecordPaymentActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Record Payment"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    val purchaseViewModel: PurchaseViewModel = viewModel()
                    RecordPaymentScreen(
                        viewModel = payablesViewModel,
                        purchaseViewModel = purchaseViewModel,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}

/**
 * Credit List Activity
 */
class CreditListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Vendor Credits"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    CreditListScreen(
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToCreditDetail = { creditId ->
                            startActivity(android.content.Intent(this@CreditListActivity, CreditDetailActivity::class.java).apply {
                                putExtra("creditId", creditId)
                            })
                        },
                        onNavigateToCreateCredit = {
                            startActivity(android.content.Intent(this@CreditListActivity, CreateCreditActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * Credit Detail Activity
 */
class CreditDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val creditId = intent.getStringExtra("creditId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Credit Details"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    CreditDetailScreen(
                        creditId = creditId,
                        viewModel = payablesViewModel,
                        onNavigateBack = { finish() },
                        onNavigateToBill = { billId ->
                            startActivity(android.content.Intent(this@CreditDetailActivity, BillDetailActivity::class.java).apply {
                                putExtra("billId", billId)
                            })
                        },
                        onApplyToBill = { billId ->
                            // Apply credit to bill is handled within the screen
                        }
                    )
                }
            }
        }
    }
}

/**
 * Create Credit Activity
 */
class CreateCreditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Payables",
                    title = "Create Credit Note"
                ) {
                    val payablesViewModel: PayablesViewModel = viewModel()
                    val purchaseViewModel: PurchaseViewModel = viewModel()
                    CreateCreditScreen(
                        viewModel = payablesViewModel,
                        purchaseViewModel = purchaseViewModel,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}
