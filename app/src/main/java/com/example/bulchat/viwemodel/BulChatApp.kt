package com.example.bulchat.viwemodel

import android.app.Application

class BulChatApp : Application() {

    override fun onCreate() {
        super.onCreate()

        DatabaseInstance.initialize(this)
    }
}