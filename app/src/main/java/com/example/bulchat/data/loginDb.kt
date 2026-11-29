package com.example.bulchat.data

import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "User")
data class loginDb(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
)
