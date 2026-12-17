package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ExtensionLocalServer(
    private val extensionsDir: File,
    private val storageDir: File,
    private val polyfillProvider: () -> String,
) {
    private val running = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool()
    private val storageLock = Any()
    private var serverSocket: ServerSocket? = null

    @Volatile
    var port: Int = 0
        private set

    fun start(): Int {
        if (running.get() && port > 0) return port
        return runCatching {
            val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            port = socket.localPort
            running.set(true)
            executor.execute {
                while (running.get() && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    executor.execute {
                        runCatching { handleClient(client) }
                            .also { runCatching { client.close() } }
                    }
                }
            }
            port
        }.getOrDefault(0)
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        port = 0
    }

    private fun handleClient(socket: Socket) {
        socket.soTimeout = 3000
        val input = BufferedInputStream(socket.getInputStream())
        val output = socket.getOutputStream()

        val headBytes = readHttpHeader(input) ?: return
        val headerStr = String(headBytes, StandardCharsets.UTF_8)
        val lines = headerStr.split("\r\n")
        val requestLine = lines.firstOrNull() ?: return
        val parts = requestLine.split(" ")
        if (parts.size < 2) return
        val method = parts[0].uppercase(Locale.US)
        val fullTarget = parts[1]

        var contentLength = 0
        for (line in lines.drop(1)) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase(Locale.US)
                if (key == "content-length") {
                    contentLength = line.substring(idx + 1).trim().toIntOrNull() ?: 0
                }
            }
        }

        val bodyBytes = if (contentLength in 1..2_097_152) {
            readExactBytes(input, contentLength)
        } else {
            ByteArray(0)
        }
        val bodyStr = String(bodyBytes, StandardCharsets.UTF_8)

        val qIdx = fullTarget.indexOf('?')
        val rawPath = if (qIdx >= 0) fullTarget.substring(0, qIdx) else fullTarget
        val rawQuery = if (qIdx >= 0) fullTarget.substring(qIdx + 1) else ""
        val queryMap = parseQueryParams(rawQuery)

        val corsHeaders = buildString {
            append("Access-Control-Allow-Origin: http://127.0.0.1:$port\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
        }

        if (method == "OPTIONS") {
            writeResponse(output, "204 No Content", corsHeaders, "text/plain", ByteArray(0))
            return
        }

        if (rawPath.startsWith("/__archy_api/")) {
            handleStorageApi(rawPath, method, queryMap, bodyStr, corsHeaders, output)
            return
        }

        if (rawPath.startsWith("/ext/")) {
            handleExtensionFile(rawPath.removePrefix("/ext/"), corsHeaders, output)
            return
        }

        writeResponse(
            output,
            "404 Not Found",
            corsHeaders,
            "text/plain",
            "404 Not Found".toByteArray(StandardCharsets.UTF_8),
        )
    }

    private fun handleStorageApi(
        rawPath: String,
        method: String,
        queryMap: Map<String, String>,
        bodyStr: String,
        corsHeaders: String,
        output: OutputStream,
    ) {
        val extId = (queryMap["ext"] ?: "shared").map { c ->
            if (c.isLetterOrDigit() || c == '-' || c == '_') c else '_'
        }.joinToString("")
        val area = (queryMap["area"] ?: "local").filter { it.isLetterOrDigit() }
            .ifBlank { "local" }

        synchronized(storageLock) {
            storageDir.mkdirs()
            val storeFile = File(storageDir, "${extId}_$area.json")

            when {
                rawPath == "/__archy_api/storage" && method == "GET" -> {
                    val jsonOut = if (storeFile.isFile) storeFile.readText() else "{}"
                    writeResponse(
                        output,
                        "200 OK",
                        corsHeaders,
                        "application/json",
                        jsonOut.toByteArray(StandardCharsets.UTF_8),
                    )
                }
                rawPath == "/__archy_api/storage" && method == "POST" -> {
                    val existing = runCatching {
                        JSONObject(if (storeFile.isFile) storeFile.readText() else "{}")
                    }.getOrElse { JSONObject() }
                    val patch = runCatching { JSONObject(bodyStr) }.getOrNull()
                    if (patch != null) {
                        val keys = patch.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            existing.put(k, patch.get(k))
                        }
                        storeFile.writeText(existing.toString())
                    }
                    writeResponse(
                        output,
                        "200 OK",
                        corsHeaders,
                        "application/json",
                        "{}".toByteArray(StandardCharsets.UTF_8),
                    )
                }
                rawPath == "/__archy_api/storage_clear" && method == "POST" -> {
                    storeFile.writeText("{}")
                    writeResponse(
                        output,
                        "200 OK",
                        corsHeaders,
                        "application/json",
                        "{}".toByteArray(StandardCharsets.UTF_8),
                    )
                }
                rawPath == "/__archy_api/storage_remove" && method == "POST" -> {
                    val existing = runCatching {
                        JSONObject(if (storeFile.isFile) storeFile.readText() else "{}")
                    }.getOrElse { JSONObject() }
                    val removeArr = runCatching { JSONArray(bodyStr) }.getOrNull()
                    if (removeArr != null) {
                        for (i in 0 until removeArr.length()) {
                            val key = removeArr.optString(i, "")
                            if (key.isNotEmpty()) existing.remove(key)
                        }
                        storeFile.writeText(existing.toString())
                    }
                    writeResponse(
                        output,
                        "200 OK",
                        corsHeaders,
                        "application/json",
                        "{}".toByteArray(StandardCharsets.UTF_8),
                    )
                }
                else -> {
                    writeResponse(
                        output,
                        "404 Not Found",
                        corsHeaders,
                        "text/plain",
                        "Not Found".toByteArray(StandardCharsets.UTF_8),
                    )
                }
            }
        }
    }

    private fun handleExtensionFile(
        rest: String,
        corsHeaders: String,
        output: OutputStream,
    ) {
        val decoded = percentDecode(rest)
        val cleanParts = decoded.split('/')
            .filter { it.isNotEmpty() && it != "." && it != ".." }
        if (cleanParts.isEmpty()) {
            writeResponse(output, "404 Not Found", corsHeaders, "text/plain", ByteArray(0))
            return
        }
        val extId = cleanParts.first()
        val relPath = cleanParts.joinToString("/")
        val baseCanonical = runCatching { extensionsDir.canonicalPath }.getOrNull() ?: return
        val fullFile = File(extensionsDir, relPath)
        val fileCanonical = runCatching { fullFile.canonicalPath }.getOrNull() ?: return
        if (!fileCanonical.startsWith(baseCanonical + File.separator) || !fullFile.isFile) {
            writeResponse(
                output,
                "404 Not Found",
                corsHeaders,
                "text/plain",
                "404 Not Found".toByteArray(StandardCharsets.UTF_8),
            )
            return
        }

        val mime = guessMimeType(fullFile.name)
        if (mime.startsWith("text/html")) {
            var html = runCatching { fullFile.readText() }.getOrNull() ?: return
            val escapedExtId = extId.replace("\\", "\\\\").replace("\"", "\\\"")
            val injectHead = """
                <script>window.__archyExtServerPort=$port;window.__archyCurrentExtId="$escapedExtId";</script>
                <script>${polyfillProvider()}</script>
            """.trimIndent()
            val extPrefix = "/ext/$extId/"
            html = html
                .replace("href=\"/", "href=\"$extPrefix")
                .replace("src=\"/", "src=\"$extPrefix")
                .replace("href='/", "href='$extPrefix")
                .replace("src='/", "src='$extPrefix")

            val headPos = html.indexOf("<head>", ignoreCase = true)
            if (headPos >= 0) {
                html = html.substring(0, headPos + 6) + injectHead + html.substring(headPos + 6)
            } else {
                val htmlPos = html.indexOf("<html", ignoreCase = true)
                val gt = if (htmlPos >= 0) html.indexOf('>', htmlPos) else -1
                html = if (gt >= 0) {
                    html.substring(0, gt + 1) + "<head>$injectHead</head>" + html.substring(gt + 1)
                } else {
                    injectHead + html
                }
            }
            writeResponse(
                output,
                "200 OK",
                "${corsHeaders}Cache-Control: no-store\r\n",
                mime,
                html.toByteArray(StandardCharsets.UTF_8),
            )
        } else {
            val bytes = runCatching { fullFile.readBytes() }.getOrNull() ?: return
            writeResponse(
                output,
                "200 OK",
                "${corsHeaders}Cache-Control: no-store\r\n",
                mime,
                bytes,
            )
        }
    }

    private fun readHttpHeader(input: InputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var state = 0
        while (baos.size() < 32768) {
            val b = input.read()
            if (b == -1) break
            baos.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return baos.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return if (baos.size() > 0) baos.toByteArray() else null
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        val out = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = input.read(out, read, count - read)
            if (n <= 0) break
            read += n
        }
        return if (read == count) out else out.copyOf(read)
    }

    private fun writeResponse(
        output: OutputStream,
        status: String,
        extraHeaders: String,
        contentType: String,
        body: ByteArray,
    ) {
        val header = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append(extraHeaders)
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(StandardCharsets.US_ASCII))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                map[percentDecode(pair.substring(0, eq))] = percentDecode(pair.substring(eq + 1))
            }
        }
        return map
    }

    private fun percentDecode(value: String): String {
        return runCatching {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        }.getOrDefault(value)
    }

    private fun guessMimeType(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "wasm" -> "application/wasm"
            else -> "application/octet-stream"
        }
    }
}
