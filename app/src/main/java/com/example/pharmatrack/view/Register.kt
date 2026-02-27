package com.example.pharmatrack.view

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.R
import com.example.pharmatrack.model.UserModel
import com.example.pharmatrack.repository.UserRepo
import com.example.pharmatrack.repository.UserRepoImpl
import com.example.pharmatrack.ui.theme.Black
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.viewModel.UserViewModel
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar
import java.util.Date


class Register : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RegisterBody()
        }
    }
}

@Composable
fun RegisterBody() {
    val isPreview = LocalInspectionMode.current
    val userViewModel = remember {
        val repo = if (isPreview) FakeUserRepo() else UserRepoImpl()
        UserViewModel(repo)
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    var visibility by remember { mutableStateOf(false) }
    var terms by remember { mutableStateOf(false) }

    var context = LocalContext.current

    val calendar = Calendar.getInstance()

    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)


    var selectedDate by remember { mutableStateOf("") }


    val datepicker = DatePickerDialog(
        context, { _, y, m, d ->
            selectedDate = "$y/${m + 1}/$d"

        },
        year, month, day
    )

    Scaffold(
        containerColor = Blue 
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Blue)
        ) {
            // Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Create Account",
                    style = TextStyle(
                        color = White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Join PharmaTrack to manage your inventory",
                    style = TextStyle(
                        color = White.copy(alpha = 0.8f),
                        fontSize = 16.sp
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Form Section (White Background)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = White,
                        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 30.dp)
            ) {
                item {
                    
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Blue,
                            unfocusedBorderColor = Color.LightGray,
                            focusedLabelColor = Blue
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = { visibility = !visibility }) {
                                Icon(
                                    painter = if (visibility) painterResource(R.drawable.baseline_visibility_24) 
                                              else painterResource(R.drawable.baseline_visibility_off_24),
                                    contentDescription = null,
                                    tint = Color.Gray
                                )
                            }
                        },
                        visualTransformation = if (visibility) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Blue,
                            unfocusedBorderColor = Color.LightGray,
                            focusedLabelColor = Blue
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = selectedDate,
                        onValueChange = { },
                        label = { Text("Date of Birth") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                             Icon(Icons.Default.DateRange, contentDescription = null, tint = Blue)
                        },
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!isPreview) datepicker.show()
                            },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledBorderColor = Color.LightGray,
                            disabledLabelColor = Color.Gray,
                            disabledTextColor = Black
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Pharmacy Name") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Blue,
                            unfocusedBorderColor = Color.LightGray,
                            focusedLabelColor = Blue
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = licenseNumber,
                        onValueChange = { licenseNumber = it },
                        label = { Text("License Number") },
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Blue,
                            unfocusedBorderColor = Color.LightGray,
                            focusedLabelColor = Blue
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Blue,
                            unfocusedBorderColor = Color.LightGray,
                            focusedLabelColor = Blue
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = terms,
                            onCheckedChange = { terms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Blue,
                                checkmarkColor = White
                            )
                        )
                        Text(
                            text = "I agree to Terms & Conditions",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                             if (email.isEmpty() || password.isEmpty() || selectedDate.isEmpty() || businessName.isEmpty() || licenseNumber.isEmpty() || location.isEmpty()) {
                            Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                        } else if (!terms) {
                            Toast.makeText(
                                context,
                                "Please agree to terms and conditions",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val licenseInt = licenseNumber.toIntOrNull()
                            if (licenseInt == null) {
                                Toast.makeText(context, "Invalid License Number", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            // Parse date
                            val dateParts = selectedDate.split("/")
                            val dobCalendar = Calendar.getInstance()
                            dobCalendar.set(dateParts[0].toInt(), dateParts[1].toInt() - 1, dateParts[2].toInt())
                            val dobDate = dobCalendar.time

                            userViewModel.register(
                                email = email,
                                password = password,
                                dob = dobDate,
                                businessName = businessName,
                                licenseNumber = licenseInt,
                                location = location
                            ) { success, msg, userId ->
                                if (success) {
                                    val model = UserModel(
                                        userId = userId,
                                        userEmail = email,
                                        role = "pharmacist", // Default role
                                        businessName = businessName,
                                        address = location,
                                        contactNumber = "",
                                        licenseNumber = licenseNumber
                                    )
                                    userViewModel.addUserToDatabase(userId, model) { dbSuccess, dbMsg ->
                                        if (dbSuccess) {
                                            Toast.makeText(
                                                context,
                                                "Registration successful! Please login.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            context.startActivity(Intent(context, Login::class.java))
                                            (context as? ComponentActivity)?.finish()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                dbMsg,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        msg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Blue
                        ),
                        elevation = ButtonDefaults.buttonElevation(8.dp)
                    ) {
                        Text(
                            text = "REGISTER",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        buildAnnotatedString {
                            append("Already have an account? ")
                            withStyle(SpanStyle(color = Blue, fontWeight = FontWeight.Bold)) {
                                append("Sign In")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                context.startActivity(Intent(context, Login::class.java))
                                (context as? ComponentActivity)?.finish()
                            }
                            .padding(vertical = 8.dp),
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

// Fake Repo for Preview
class FakeUserRepo : UserRepo {
    override fun login(email: String, password: String, callback: (Boolean, String?) -> Unit) {}
    override fun register(email: String, password: String, dob: Date, BusinessName: String, LisenceNumber: Int, Location: String, callback: (Boolean, String, String) -> Unit) {}
    override fun addUserToDatabase(userId: String, model: UserModel, callback: (Boolean, String) -> Unit) {}
    override fun updateProfile(userId: String, model: UserModel, callback: (Boolean, String) -> Unit) {}
    override fun deleteAccount(userId: String, callback: (Boolean, String) -> Unit) {}
    override fun getUserById(userId: String, callback: (Boolean, String, UserModel?) -> Unit) {}
    override fun getAllUser(callback: (Boolean, String, List<UserModel>) -> Unit) {}
    override fun resetPassword(newPassword: String, callback: (Boolean, String) -> Unit) {}
    override fun getCurrentUser(): FirebaseUser? { return null }
    override fun logout(callback: (Boolean, String) -> Unit) {}
    override fun forgetPassword(email: String, callback: (Boolean, String) -> Unit) {}
}

@Composable
@Preview
fun RegisterPreview() {
    RegisterBody()
}
