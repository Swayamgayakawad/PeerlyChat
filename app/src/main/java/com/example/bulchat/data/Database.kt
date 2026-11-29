
package com.example.bulchat.data

import androidx.room.Database
import androidx.room.RoomDatabase



@Database(
    entities = [loginDb::class],
    version = 1,
    exportSchema = false
)
abstract class UserDatabase : RoomDatabase() {

    abstract fun userDao(): UserDoa

}
