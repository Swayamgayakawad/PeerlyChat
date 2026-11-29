package com.example.bulchat.locConnection

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.*
import java.net.ServerSocket
import java.net.Socket

class ChatManager {

    private val port = 8888
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    @Volatile private var writer: PrintWriter? = null

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 50)
    val messages = _messages.asSharedFlow()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun startServer() {
        if (serverSocket != null) return          // already running
        scope.launch {
            try {
                val server = ServerSocket(port)
                serverSocket = server
                println("Server started on port $port")

                while (!server.isClosed) {
                    val socket = server.accept()  // NO new ServerSocket here
                    println("Device connected: ${socket.inetAddress.hostAddress}")
                    setConnection(socket)
                }
            } catch (e: Exception) {
                println("Server error: ${e.message}")
            }
        }
    }

    private fun setConnection(socket: Socket) {
        try { clientSocket?.close() } catch (_: Exception) {}
        clientSocket = socket
        writer = PrintWriter(
            OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true
        )
        scope.launch { receiveMessages(socket) }
    }

    private suspend fun receiveMessages(socket: Socket) {
        try {
            val reader = BufferedReader(
                InputStreamReader(socket.getInputStream(), Charsets.UTF_8)
            )
            while (true) {
                val line = reader.readLine() ?: break
                println("Incoming: $line")
                _messages.emit(line)
            }
        } catch (e: Exception) {
            println("Receive error: ${e.message}")
        }
        println("Receive loop ended")
    }

    fun connectToDevice(ipAddress: String, port: Int = this.port) {
        scope.launch {
            try {
                println("Connecting to $ipAddress:$port")
                val socket = Socket(ipAddress, port)
                setConnection(socket)
                println("Connected")
            } catch (e: Exception) {
                println("Connection error: ${e.message}")
            }
        }
    }

    fun sendMessage(message: String) {
        scope.launch {
            val w = writer
            if (w == null) { println("No device connected"); return@launch }
            w.println(message)
            if (w.checkError()) println("Send failed") else println("Sent: $message")
        }
    }

    fun disconnectClient() {
        try { clientSocket?.close() } catch (_: Exception) {}
        clientSocket = null
        writer = null
    }

    fun stopServer() {
        disconnectClient()
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
    }
}