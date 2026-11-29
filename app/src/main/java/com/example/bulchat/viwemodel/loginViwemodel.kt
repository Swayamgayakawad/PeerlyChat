package com.example.bulchat.viwemodel


import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.bulchat.data.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch


class LoginViewModel : ViewModel() {
    var userName by mutableStateOf("")
        private set
    private val userDao = DatabaseInstance.database.userDao()
    val database = DatabaseInstance.database
    fun saveName(name: String) {
        viewModelScope.launch {
            val user = loginDb(name = name)
            userDao.insertUserLogin(user)
        }
    }
    suspend fun getUser(): loginDb? {
        return userDao.getUser()
    }



    fun loadUserName() {
        viewModelScope.launch {
            userName = getUser()?.name ?: ""
        }
    }

    fun chakLoginStatus() {
        viewModelScope.launch {
            val user = getUser()
            if (user != null) {
                loginStatus.isLoggedIn = true
            } else {
                loginStatus.isLoggedIn = false
            }
        }
    }

}