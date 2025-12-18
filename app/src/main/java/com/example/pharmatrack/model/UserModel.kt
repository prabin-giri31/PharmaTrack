package com.example.pharmatrack.model

data class UserModel(
    val userId: String,
    val userName: String? = null,
    val userEmail: String? = null,
    val role: String, // e.g., "admin", "pharmacist", "staff"
    val businessName: String? = null,
    val address: String? = null,
    val contactNumber: String? = null,
    val licenseNumber: String? = null
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "userId" to userId,
            "userName" to userName,
            "userEmail" to userEmail,
            "role" to role,
            "businessName" to businessName,
            "address" to address,
            "contactNumber" to contactNumber,
            "licenseNumber" to licenseNumber
        )
    }
}
