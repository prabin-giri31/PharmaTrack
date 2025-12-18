package com.example.pharmatrack.viewModel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.UserModel
import com.example.pharmatrack.repository.UserRepo
import com.google.firebase.auth.FirebaseUser
import java.util.Date

class UserViewModel(val  repo: UserRepo): ViewModel() {
    fun login(email:String , password: String, callback:(Boolean, String?)-> Unit)
    {
        repo.login(email,password,callback)
    }

    fun register(
        email: String,
        password: String,
        dob: Date,
        businessName: String,
        licenseNumber: Int,
        location: String,
        callback: (Boolean, String, String) -> Unit
    ) {
        _loading.postValue(true)
        repo.register(email, password, dob, businessName, licenseNumber, location) { success, message, userId ->
            _loading.postValue(false)
            callback(success, message, userId)
        }
    }

    fun addUserToDatabase(
        userId: String,
        model: UserModel,
        callback: (Boolean, String) -> Unit
    ) {
        repo.addUserToDatabase(userId, model, callback)
    }

    fun updateProfile(
        userId: String,
        model: UserModel,
        callback: (Boolean, String) -> Unit
    ) {
        repo.updateProfile(userId, model, callback)
    }

    fun deleteAccount(
        userId: String,
        callback: (Boolean, String) -> Unit
    ) {
        repo.deleteAccount(userId, callback)
    }

    private val _user = MutableLiveData<UserModel?>()
    val user: MutableLiveData<UserModel?>get()=_user

    private val _allUsers = MutableLiveData<List<UserModel>?>()
    val allUsers: MutableLiveData<List<UserModel>?>get()=_allUsers

    private val _loading = MutableLiveData<Boolean>()
    val loading: MutableLiveData<Boolean>get()=_loading

    fun getUserById(
        userId: String) {
        _loading.postValue(true)
        repo.getUserById(userId) { success, message, user ->
            if (success) {
                _loading.postValue(false)
                _user.postValue(user)
            } else {
                _loading.postValue(false)
                _user.postValue(null)
            }
        }

    }

    fun getAllUser() {
        _loading.postValue(true)
        repo.getAllUser { success, message, userList ->
            if (success) {
                _loading.postValue(false)
                _allUsers.postValue(userList)
            } else {
                _loading.postValue(false)
                _allUsers.postValue(null)
            }
        }
    }

    fun resetPassword(
        newPassword: String,
        callback: (Boolean, String) -> Unit
    ) {
        repo.resetPassword(newPassword, callback)
    }

    fun getCurrentUser(): FirebaseUser? {
        return repo.getCurrentUser()
    }

    fun logout(
        callback: (Boolean, String) -> Unit
    ) {
        repo.logout(callback)
    }

    fun forgetPassword(
        email: String,
        callback: (Boolean, String) -> Unit
    ) {
        repo.forgetPassword(email, callback)

    }
}
