package com.udyne.browser.dns

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.util.concurrent.Executors
import kotlin.concurrent.thread

private const val MAX_HEADER = 32 * 1024
private const val CONNECT_TIMEOUT_MS = 10_000

/**
 * Proxy HTTP di loopback. WebView tidak punya API DNS, jadi lalu lintasnya diarahkan
 * ke sini agar nama host diterjemahkan oleh [resolve].
 */
class LocalDnsProxy(private val resolve: (String) -> List<InetAddress>) : Closeable {
    private val server = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
    private val workers = Executors.newCachedThreadPool { Thread(it).apply { isDaemon = true } }

    val port: Int get() = server.localPort

    fun start() {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: continue
                workers.execute { serve(client) }
            }
        }
    }

    override fun close() {
        server.close()
        workers.shutdown()
    }

    private fun serve(client: Socket) {
        client.use {
            val input = BufferedInputStream(client.getInputStream())
            try {
                val head = readHead(input) ?: return
                val (method, target, version) = head.first().split(' ', limit = 3)
                if (method == "CONNECT") tunnel(client, input, target)
                else forward(client, input, method, target, version, head.drop(1))
            } catch (_: IOException) {
                reject(client)
            } catch (_: RuntimeException) {
                reject(client)
            }
        }
    }

    private fun tunnel(client: Socket, input: InputStream, target: String) {
        val uri = URI("https://$target")
        connect(uri.host, if (uri.port == -1) 443 else uri.port).use { upstream ->
            client.getOutputStream().write("HTTP/1.1 200 Connection established\r\n\r\n".toByteArray())
            pipe(client, input, upstream)
        }
    }

    private fun forward(
        client: Socket,
        input: InputStream,
        method: String,
        target: String,
        version: String,
        headers: List<String>,
    ) {
        val uri = URI(target)
        connect(uri.host, if (uri.port == -1) 80 else uri.port).use { upstream ->
            val path = uri.rawPath.ifEmpty { "/" } + (uri.rawQuery?.let { "?$it" } ?: "")
            val kept = headers.filterNot {
                it.startsWith("Proxy-", true) || it.startsWith("Connection:", true)
            }
            val request = (listOf("$method $path $version") + kept + "Connection: close")
                .joinToString("\r\n", postfix = "\r\n\r\n")
            upstream.getOutputStream().write(request.toByteArray(Charsets.ISO_8859_1))
            pipe(client, input, upstream)
        }
    }

    private fun connect(host: String, port: Int): Socket {
        var failure = IOException("tidak ada alamat untuk $host")
        for (address in resolve(host.removeSurrounding("[", "]"))) {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(address, port), CONNECT_TIMEOUT_MS)
                return socket
            } catch (error: IOException) {
                socket.close()
                failure = error
            }
        }
        throw failure
    }

    private fun pipe(client: Socket, fromClient: InputStream, upstream: Socket) {
        val up = thread(isDaemon = true) { copy(fromClient, upstream) }
        copy(upstream.getInputStream(), client)
        up.join()
    }

    private fun copy(from: InputStream, to: Socket) {
        try {
            val out = to.getOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = from.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                out.flush()
            }
            to.shutdownOutput()
        } catch (_: IOException) {
            runCatching { to.close() }
        }
    }

    private fun readHead(input: InputStream): List<String>? {
        val head = StringBuilder()
        while (!head.endsWith("\r\n\r\n")) {
            val byte = input.read()
            if (byte < 0 || head.length >= MAX_HEADER) return null
            head.append(byte.toChar())
        }
        return head.toString().trimEnd().split("\r\n")
    }

    private fun reject(client: Socket) {
        runCatching {
            client.getOutputStream()
                .write("HTTP/1.1 502 Bad Gateway\r\nConnection: close\r\n\r\n".toByteArray())
        }
    }
}
