package com.example.bulchat.locConnection


import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket

class ChatManager {

    private val port = 8888

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null

    private var serverJob: Job? = null
    private var receiveJob: Job? = null

    private val scope = CoroutineScope(Dispatchers.IO)

    fun startServer() {
        serverJob = scope.launch {
            try {
                serverSocket = ServerSocket(port)

                println("BulChat server started on port $port")

                while (true) {
                    val socket = serverSocket?.accept()

                    if (socket != null) {
                        clientSocket = socket

                        println("Device connected: ${socket.inetAddress.hostAddress}")

                        receiveMessages(socket)
                    }
                }

            } catch (e: Exception) {
                println("Server error: ${e.message}")
            }
        }
    }
    private fun receiveMessages(socket: Socket) {
        val reader = BufferedReader(
            InputStreamReader(socket.getInputStream())
        )

        while (true) {
            val message = reader.readLine() ?: break

            println("Received message: $message")
        }
    }
    fun sendMessage(message: String) {
        scope.launch {
            try {
                val writer = PrintWriter(
                    clientSocket?.getOutputStream(),
                    true
                )

                writer.println(message)

            } catch (e: Exception) {
                println("Send error: ${e.message}")
            }
        }
    }

    fun connectToDevice(ipAddress: String, port: Int) {
        scope.launch {
            try {
                clientSocket = Socket(ipAddress, port)

                println("Connected to: $ipAddress")

                receiveMessages(clientSocket!!)

            } catch (e: Exception) {
                println("Connection error: ${e.message}")
            }
        }
    }
    fun stopServer() {
        try {
            serverSocket?.close()
            clientSocket?.close()

            serverSocket = null
            clientSocket = null

            println("BulChat server stopped")

        } catch (e: Exception) {
            println("Stop error: ${e.message}")
        }
    }

}