package com.example.bulchat.viwemodel

import android.content.Context
import androidx.room.Room
import com.example.bulchat.data.UserDatabase

object DatabaseInstance {
    lateinit var database: UserDatabase

    fun initialize(context: Context) {
        database = Room.databaseBuilder(
            context.applicationContext,
            UserDatabase::class.java,
            "bulchat_database"
        ).build()
    }
}