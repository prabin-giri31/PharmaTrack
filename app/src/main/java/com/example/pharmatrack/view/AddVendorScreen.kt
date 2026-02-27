package com.example.pharmatrack.view

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.*
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.PurchaseViewModel
import java.util.UUID

class AddVendorScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Add Vendor"
                ) {
                    AddVendorContent(onVendorAdded = { finish() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVendorContent(
    viewModel: PurchaseViewModel = viewModel(),
    onVendorAdded: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Form state
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<VendorCategory?>(null) }
    var contactPerson by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var panNumber by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var paymentTerms by remember { mutableStateOf(PaymentTerms.NET_30) }
    var notes by remember { mutableStateOf("") }

    // Dropdown states
    var categoryExpanded by remember { mutableStateOf(false) }
    var paymentTermsExpanded by remember { mutableStateOf(false) }

    // Validation state
    var showErrors by remember { mutableStateOf(false) }

    val isNameValid = name.isNotBlank()
    val isCategoryValid = category != null
    val isContactValid = contactPerson.isNotBlank()
    val isPhoneValid = phone.isNotBlank() && phone.length >= 10
    val isEmailValid = email.isNotBlank() && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    val isFormValid = isNameValid && isCategoryValid && isContactValid && isPhoneValid && isEmailValid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Basic Information Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Basic Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vendor Name *") },
                    placeholder = { Text("Enter vendor name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = showErrors && !isNameValid,
                    supportingText = if (showErrors && !isNameValid) {{ Text("Name is required") }} else null
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category?.name?.replace("_", " ") ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category *") },
                        placeholder = { Text("Select category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        isError = showErrors && !isCategoryValid,
                        supportingText = if (showErrors && !isCategoryValid) {{ Text("Category is required") }} else null
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        VendorCategory.values().forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name.replace("_", " ")) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Contact Information Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Contact Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                OutlinedTextField(
                    value = contactPerson,
                    onValueChange = { contactPerson = it },
                    label = { Text("Contact Person *") },
                    placeholder = { Text("Enter contact person name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = showErrors && !isContactValid,
                    supportingText = if (showErrors && !isContactValid) {{ Text("Contact person is required") }} else null
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("+977 98XXXXXXXX") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = showErrors && !isPhoneValid,
                    supportingText = if (showErrors && !isPhoneValid) {{ Text("Valid phone number is required") }} else null
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email *") },
                    placeholder = { Text("vendor@example.com") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = showErrors && !isEmailValid,
                    supportingText = if (showErrors && !isEmailValid) {{ Text("Valid email is required") }} else null
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    placeholder = { Text("Street, City, Nepal") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        }

        // Business Information Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Business Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                OutlinedTextField(
                    value = panNumber,
                    onValueChange = { panNumber = it },
                    label = { Text("PAN/VAT Number") },
                    placeholder = { Text("Enter PAN or VAT number") },
                    leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = bankAccount,
                    onValueChange = { bankAccount = it },
                    label = { Text("Bank Account") },
                    placeholder = { Text("Bank name - Account number") },
                    leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                ExposedDropdownMenuBox(
                    expanded = paymentTermsExpanded,
                    onExpandedChange = { paymentTermsExpanded = it }
                ) {
                    OutlinedTextField(
                        value = paymentTerms.name.replace("_", " "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Terms") },
                        leadingIcon = { Icon(Icons.Default.Payment, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentTermsExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = paymentTermsExpanded,
                        onDismissRequest = { paymentTermsExpanded = false }
                    ) {
                        PaymentTerms.values().forEach { term ->
                            DropdownMenuItem(
                                text = { Text(term.name.replace("_", " ")) },
                                onClick = {
                                    paymentTerms = term
                                    paymentTermsExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Notes Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Additional Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    placeholder = { Text("Any additional information about the vendor...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            }
        }

        // Submit Button
        Button(
            onClick = {
                if (isFormValid) {
                    val newVendor = VendorModel(
                        vendorId = UUID.randomUUID().toString(),
                        name = name.trim(),
                        category = category!!,
                        contactPerson = contactPerson.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        paymentTerms = paymentTerms,
                        rating = 0.0,
                        activeStatus = true,
                        totalOrders = 0,
                        notes = notes.trim(),
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    viewModel.createVendor(newVendor)
                    Toast.makeText(context, "Vendor added successfully!", Toast.LENGTH_SHORT).show()
                    onVendorAdded()
                } else {
                    showErrors = true
                    Toast.makeText(context, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Vendor", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
