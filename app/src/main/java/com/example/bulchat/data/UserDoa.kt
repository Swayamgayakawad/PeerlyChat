package com.example.bulchat.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface UserDoa {

    @Insert
    suspend fun insertUserLogin(user: loginDb)

    @Query("SELECT * FROM User LIMIT 1")
    suspend fun getUser(): loginDb?
}