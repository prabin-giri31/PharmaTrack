package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*

interface SalesOrderRepo {
    fun getOrders(callback: (List<SalesOrderModel>?, String?) -> Unit)
    fun getOrderById(orderId: String, callback: (SalesOrderModel?, String?) -> Unit)
    fun getOrdersByCustomer(customerId: String, callback: (List<SalesOrderModel>?, String?) -> Unit)
    fun getOrdersByStatus(status: OrderStatus, callback: (List<SalesOrderModel>?, String?) -> Unit)
    fun createOrder(order: SalesOrderModel, callback: (Boolean, String?) -> Unit)
    fun updateOrder(order: SalesOrderModel, callback: (Boolean, String?) -> Unit)
    fun updateOrderStatus(orderId: String, status: OrderStatus, callback: (Boolean, String?) -> Unit)
    fun shipOrder(orderId: String, callback: (Boolean, String?) -> Unit)
    fun cancelOrder(orderId: String, reason: String, callback: (Boolean, String?) -> Unit)
    fun getSalesSummary(callback: (SalesSummary?, String?) -> Unit)
}

interface CustomerRepo {
    fun getCustomers(callback: (List<CustomerModel>?, String?) -> Unit)
    fun getCustomerById(customerId: String, callback: (CustomerModel?, String?) -> Unit)
    fun getCustomersByType(type: CustomerType, callback: (List<CustomerModel>?, String?) -> Unit)
    fun searchCustomers(query: String, callback: (List<CustomerModel>?, String?) -> Unit)
    fun createCustomer(customer: CustomerModel, callback: (Boolean, String?) -> Unit)
    fun updateCustomer(customer: CustomerModel, callback: (Boolean, String?) -> Unit)
    fun deleteCustomer(customerId: String, callback: (Boolean, String?) -> Unit)
    fun getCustomerOrders(customerId: String, callback: (List<SalesOrderModel>?, String?) -> Unit)
    fun getCustomerSummary(callback: (CustomerSummary?, String?) -> Unit)
}

interface InvoiceRepo {
    fun getInvoices(callback: (List<InvoiceModel>?, String?) -> Unit)
    fun getInvoiceById(invoiceId: String, callback: (InvoiceModel?, String?) -> Unit)
    fun getInvoicesByCustomer(customerId: String, callback: (List<InvoiceModel>?, String?) -> Unit)
    fun getInvoicesByStatus(status: InvoiceStatus, callback: (List<InvoiceModel>?, String?) -> Unit)
    fun getOverdueInvoices(callback: (List<InvoiceModel>?, String?) -> Unit)
    fun createInvoice(invoice: InvoiceModel, callback: (Boolean, String?) -> Unit)
    fun updateInvoice(invoice: InvoiceModel, callback: (Boolean, String?) -> Unit)
    fun recordPayment(invoiceId: String, payment: PaymentRecord, callback: (Boolean, String?) -> Unit)
    fun voidInvoice(invoiceId: String, reason: String, callback: (Boolean, String?) -> Unit)
    fun getInvoiceSummary(callback: (InvoiceSummary?, String?) -> Unit)
}
