package com.nativephp.file

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.nativephp.mobile.bridge.BridgeFunction
import java.io.File

/**
 * Functions related to file operations
 * Namespace: "File.*"
 */
object FileFunctions {

    /**
     * Move a file from one location to another
     * Parameters:
     *   - from: string - Source file path
     *   - to: string - Destination file path
     * Returns:
     *   - success: boolean - Whether the operation succeeded
     *   - error: string (optional) - Error message if operation failed
     */
    class Move(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val from = parameters["from"] as? String
            val to = parameters["to"] as? String

            Log.d("FileFunctions.Move", "Move requested - from: $from, to: $to")

            if (from.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'from' parameter is required")
            }

            if (to.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'to' parameter is required")
            }

            try {
                val sourceFile = File(from)
                val destFile = File(to)

                if (!sourceFile.exists()) {
                    return mapOf("success" to false, "error" to "Source file does not exist")
                }

                if (!sourceFile.isFile) {
                    return mapOf("success" to false, "error" to "Source is not a file")
                }

                destFile.parentFile?.let { parent ->
                    if (!parent.exists()) {
                        parent.mkdirs()
                    }
                }

                if (destFile.exists()) {
                    destFile.delete()
                }

                val success = sourceFile.renameTo(destFile)

                if (success) {
                    Log.d("FileFunctions.Move", "File moved successfully")
                    return mapOf("success" to true)
                } else {
                    sourceFile.inputStream().use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }

                    if (destFile.exists() && destFile.length() == sourceFile.length()) {
                        sourceFile.delete()
                        Log.d("FileFunctions.Move", "File moved via copy + delete")
                        return mapOf("success" to true)
                    } else {
                        return mapOf("success" to false, "error" to "Failed to verify file copy")
                    }
                }
            } catch (e: Exception) {
                Log.e("FileFunctions.Move", "Error moving file: ${e.message}", e)
                return mapOf("success" to false, "error" to (e.message ?: "Unknown error"))
            }
        }
    }

    /**
     * Copy a file from one location to another
     * Parameters:
     *   - from: string - Source file path
     *   - to: string - Destination file path
     * Returns:
     *   - success: boolean - Whether the operation succeeded
     *   - error: string (optional) - Error message if operation failed
     */
    class Copy(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val from = parameters["from"] as? String
            val to = parameters["to"] as? String

            Log.d("FileFunctions.Copy", "Copy requested - from: $from, to: $to")

            if (from.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'from' parameter is required")
            }

            if (to.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'to' parameter is required")
            }

            try {
                val sourceFile = File(from)
                val destFile = File(to)

                if (!sourceFile.exists()) {
                    return mapOf("success" to false, "error" to "Source file does not exist")
                }

                if (!sourceFile.isFile) {
                    return mapOf("success" to false, "error" to "Source is not a file")
                }

                destFile.parentFile?.let { parent ->
                    if (!parent.exists()) {
                        parent.mkdirs()
                    }
                }

                if (destFile.exists()) {
                    destFile.delete()
                }

                sourceFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                if (destFile.exists() && destFile.length() == sourceFile.length()) {
                    Log.d("FileFunctions.Copy", "File copied successfully")
                    return mapOf("success" to true)
                } else {
                    return mapOf("success" to false, "error" to "Failed to verify file copy")
                }
            } catch (e: Exception) {
                Log.e("FileFunctions.Copy", "Error copying file: ${e.message}", e)
                return mapOf("success" to false, "error" to (e.message ?: "Unknown error"))
            }
        }
    }

    /**
     * Save content to a file (text, JSON string, or base64-encoded binary)
     * Parameters:
     *   - path: string - Destination file path
     *   - content: string - Content to write (text/JSON string or base64 data)
     *   - type: string (optional) - "text" | "json" | "base64" (default: "text")
     * Returns:
     *   - success: boolean - Whether the operation succeeded
     *   - error: string (optional) - Error message if operation failed
     */
    class Save(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val path = parameters["path"] as? String
            val content = parameters["content"] as? String
            val type = (parameters["type"] as? String)?.lowercase() ?: "text"

            Log.d("FileFunctions.Save", "Save requested - path: $path, type: $type")

            if (path.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'path' parameter is required")
            }

            if (content == null) {
                return mapOf("success" to false, "error" to "'content' parameter is required")
            }

            try {
                val file = File(path)

                file.parentFile?.let { parent ->
                    if (!parent.exists()) {
                        parent.mkdirs()
                    }
                }

                when (type) {
                    "base64" -> {
                        // Strip data URI prefix if present (e.g. "data:image/png;base64,...")
                        val base64Data = if (content.contains(",")) content.substringAfter(",") else content
                        val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                        file.writeBytes(bytes)
                    }
                    "json", "text" -> {
                        file.writeText(content, Charsets.UTF_8)
                    }
                    else -> {
                        return mapOf("success" to false, "error" to "Invalid type '$type'. Use 'text', 'json', or 'base64'")
                    }
                }

                Log.d("FileFunctions.Save", "File saved successfully")
                return mapOf("success" to true)
            } catch (e: Exception) {
                Log.e("FileFunctions.Save", "Error saving file: ${e.message}", e)
                return mapOf("success" to false, "error" to (e.message ?: "Unknown error"))
            }
        }
    }

    /**
     * Read content from a file (as text, JSON string, or base64-encoded binary)
     * Parameters:
     *   - path: string - Source file path
     *   - type: string (optional) - "text" | "json" | "base64" (default: "text")
     * Returns:
     *   - success: boolean - Whether the operation succeeded
     *   - content: string - File content (present on success)
     *   - error: string (optional) - Error message if operation failed
     */
    class Read(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val path = parameters["path"] as? String
            val type = (parameters["type"] as? String)?.lowercase() ?: "text"

            Log.d("FileFunctions.Read", "Read requested - path: $path, type: $type")

            if (path.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'path' parameter is required")
            }

            try {
                val file = File(path)

                if (!file.exists()) {
                    return mapOf("success" to false, "error" to "File does not exist")
                }

                if (!file.isFile) {
                    return mapOf("success" to false, "error" to "Path is not a file")
                }

                return when (type) {
                    "base64" -> {
                        val bytes = file.readBytes()
                        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        Log.d("FileFunctions.Read", "File read as base64 successfully")
                        mapOf("success" to true, "content" to encoded)
                    }
                    "json", "text" -> {
                        val content = file.readText(Charsets.UTF_8)
                        Log.d("FileFunctions.Read", "File read as $type successfully")
                        mapOf("success" to true, "content" to content)
                    }
                    else -> {
                        mapOf("success" to false, "error" to "Invalid type '$type'. Use 'text', 'json', or 'base64'")
                    }
                }
            } catch (e: Exception) {
                Log.e("FileFunctions.Read", "Error reading file: ${e.message}", e)
                return mapOf("success" to false, "error" to (e.message ?: "Unknown error"))
            }
        }
    }

    /**
     * Write a JSON backup file for later restore (e.g. database export)
     * Parameters:
     *   - path: string - Backup file path (e.g. "/storage/.../backup.json")
     *   - data: string - JSON string to write
     * Returns:
     *   - success: boolean - Whether the operation succeeded
     *   - path: string - Absolute path where backup was written (present on success)
     *   - error: string (optional) - Error message if operation failed
     */
    class Backup(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val path = parameters["path"] as? String
            val data = parameters["data"] as? String

            Log.d("FileFunctions.Backup", "Backup requested - path: $path")

            if (path.isNullOrEmpty()) {
                return mapOf("success" to false, "error" to "'path' parameter is required")
            }

            if (data == null) {
                return mapOf("success" to false, "error" to "'data' parameter is required")
            }

            try {
                val file = File(path)

                file.parentFile?.let { parent ->
                    if (!parent.exists()) {
                        parent.mkdirs()
                    }
                }

                file.writeText(data, Charsets.UTF_8)

                Log.d("FileFunctions.Backup", "Backup written successfully to $path")
                return mapOf("success" to true, "path" to file.absolutePath)
            } catch (e: Exception) {
                Log.e("FileFunctions.Backup", "Error writing backup: ${e.message}", e)
                return mapOf("success" to false, "error" to (e.message ?: "Unknown error"))
            }
        }
    }

    /**
     * Check storage read/write permission status
     * Handles API differences: API 26-28 (READ/WRITE_EXTERNAL_STORAGE),
     * API 29-32 (READ_EXTERNAL_STORAGE only), API 33+ (READ_MEDIA_*)
     * Returns:
     *   - success: boolean - Always true
     *   - read: boolean - Whether read permission is granted
     *   - write: boolean - Whether write permission is granted
     */
    class CheckPermission(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            Log.d("FileFunctions.CheckPermission", "Checking storage permissions (API ${Build.VERSION.SDK_INT})")

            val readGranted: Boolean
            val writeGranted: Boolean

            when {
                Build.VERSION.SDK_INT >= 33 -> {
                    // Android 13+ — granular media permissions replace READ_EXTERNAL_STORAGE
                    readGranted = ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.READ_MEDIA_IMAGES
                    ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.READ_MEDIA_VIDEO
                    ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.READ_MEDIA_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    writeGranted = true // WRITE_EXTERNAL_STORAGE has no effect on API 33+
                }
                Build.VERSION.SDK_INT >= 29 -> {
                    // Android 10-12 — scoped storage; WRITE not needed for app-specific dirs
                    readGranted = ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                    writeGranted = true
                }
                else -> {
                    // Android 8-9 — classic READ + WRITE permissions
                    readGranted = ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                    writeGranted = ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }

            Log.d("FileFunctions.CheckPermission", "read=$readGranted, write=$writeGranted")
            return mapOf("success" to true, "read" to readGranted, "write" to writeGranted)
        }
    }
}
