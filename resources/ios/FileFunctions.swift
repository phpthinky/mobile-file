import Foundation

// MARK: - File Function Namespace

/// Functions related to file operations
/// Namespace: "File.*"
enum FileFunctions {

    // MARK: - File.Move

    /// Move a file from one location to another
    class Move: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            guard let from = parameters["from"] as? String, !from.isEmpty else {
                return ["success": false, "error": "'from' parameter is required"]
            }

            guard let to = parameters["to"] as? String, !to.isEmpty else {
                return ["success": false, "error": "'to' parameter is required"]
            }

            print("Move requested - from: '\(from)', to: '\(to)'")

            let fileManager = FileManager.default
            let sourceURL = URL(fileURLWithPath: from)
            let destURL = URL(fileURLWithPath: to)

            do {
                guard fileManager.fileExists(atPath: sourceURL.path) else {
                    return ["success": false, "error": "Source file does not exist"]
                }

                var isDirectory: ObjCBool = false
                fileManager.fileExists(atPath: sourceURL.path, isDirectory: &isDirectory)
                if isDirectory.boolValue {
                    return ["success": false, "error": "Source is not a file"]
                }

                let destParent = destURL.deletingLastPathComponent()
                if !fileManager.fileExists(atPath: destParent.path) {
                    try fileManager.createDirectory(at: destParent, withIntermediateDirectories: true)
                }

                if fileManager.fileExists(atPath: destURL.path) {
                    try fileManager.removeItem(at: destURL)
                }

                try fileManager.moveItem(at: sourceURL, to: destURL)

                print("File moved successfully")
                return ["success": true]

            } catch {
                print("Error moving file: \(error.localizedDescription)")
                return ["success": false, "error": error.localizedDescription]
            }
        }
    }

    // MARK: - File.Copy

    /// Copy a file from one location to another
    class Copy: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            guard let from = parameters["from"] as? String, !from.isEmpty else {
                return ["success": false, "error": "'from' parameter is required"]
            }

            guard let to = parameters["to"] as? String, !to.isEmpty else {
                return ["success": false, "error": "'to' parameter is required"]
            }

            print("Copy requested - from: '\(from)', to: '\(to)'")

            let fileManager = FileManager.default
            let sourceURL = URL(fileURLWithPath: from)
            let destURL = URL(fileURLWithPath: to)

            do {
                guard fileManager.fileExists(atPath: sourceURL.path) else {
                    return ["success": false, "error": "Source file does not exist"]
                }

                var isDirectory: ObjCBool = false
                fileManager.fileExists(atPath: sourceURL.path, isDirectory: &isDirectory)
                if isDirectory.boolValue {
                    return ["success": false, "error": "Source is not a file"]
                }

                let destParent = destURL.deletingLastPathComponent()
                if !fileManager.fileExists(atPath: destParent.path) {
                    try fileManager.createDirectory(at: destParent, withIntermediateDirectories: true)
                }

                if fileManager.fileExists(atPath: destURL.path) {
                    try fileManager.removeItem(at: destURL)
                }

                try fileManager.copyItem(at: sourceURL, to: destURL)

                print("File copied successfully")
                return ["success": true]

            } catch {
                print("Error copying file: \(error.localizedDescription)")
                return ["success": false, "error": error.localizedDescription]
            }
        }
    }

    // MARK: - File.Save

    /// Save content to a file (text, JSON string, or base64-encoded binary)
    /// Parameters:
    ///   - path: string — Destination file path
    ///   - content: string — Content to write (plain text, JSON string, or base64 data)
    ///   - type: string (optional) — "text" | "json" | "base64" (default: "text")
    class Save: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            guard let path = parameters["path"] as? String, !path.isEmpty else {
                return ["success": false, "error": "'path' parameter is required"]
            }

            guard let content = parameters["content"] as? String else {
                return ["success": false, "error": "'content' parameter is required"]
            }

            let type = (parameters["type"] as? String ?? "text").lowercased()

            print("Save requested - path: '\(path)', type: '\(type)'")

            let fileURL = URL(fileURLWithPath: path)
            let fileManager = FileManager.default

            do {
                let parentDir = fileURL.deletingLastPathComponent()
                if !fileManager.fileExists(atPath: parentDir.path) {
                    try fileManager.createDirectory(at: parentDir, withIntermediateDirectories: true)
                }

                switch type {
                case "base64":
                    // Strip data URI prefix if present (e.g. "data:image/png;base64,...")
                    let base64String: String
                    if let commaRange = content.range(of: ",") {
                        base64String = String(content[commaRange.upperBound...])
                    } else {
                        base64String = content
                    }
                    guard let data = Data(base64Encoded: base64String, options: .ignoreUnknownCharacters) else {
                        return ["success": false, "error": "Invalid base64 content"]
                    }
                    try data.write(to: fileURL)

                case "json", "text":
                    guard let data = content.data(using: .utf8) else {
                        return ["success": false, "error": "Failed to encode content as UTF-8"]
                    }
                    try data.write(to: fileURL)

                default:
                    return ["success": false, "error": "Invalid type '\(type)'. Use 'text', 'json', or 'base64'"]
                }

                print("File saved successfully")
                return ["success": true]

            } catch {
                print("Error saving file: \(error.localizedDescription)")
                return ["success": false, "error": error.localizedDescription]
            }
        }
    }

    // MARK: - File.Read

    /// Read content from a file (as text, JSON string, or base64-encoded binary)
    /// Parameters:
    ///   - path: string — Source file path
    ///   - type: string (optional) — "text" | "json" | "base64" (default: "text")
    /// Returns:
    ///   - success: boolean
    ///   - content: string — File content (present on success)
    class Read: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            guard let path = parameters["path"] as? String, !path.isEmpty else {
                return ["success": false, "error": "'path' parameter is required"]
            }

            let type = (parameters["type"] as? String ?? "text").lowercased()

            print("Read requested - path: '\(path)', type: '\(type)'")

            let fileURL = URL(fileURLWithPath: path)
            let fileManager = FileManager.default

            guard fileManager.fileExists(atPath: fileURL.path) else {
                return ["success": false, "error": "File does not exist"]
            }

            var isDirectory: ObjCBool = false
            fileManager.fileExists(atPath: fileURL.path, isDirectory: &isDirectory)
            if isDirectory.boolValue {
                return ["success": false, "error": "Path is not a file"]
            }

            do {
                switch type {
                case "base64":
                    let data = try Data(contentsOf: fileURL)
                    let encoded = data.base64EncodedString()
                    print("File read as base64 successfully")
                    return ["success": true, "content": encoded]

                case "json", "text":
                    let content = try String(contentsOf: fileURL, encoding: .utf8)
                    print("File read as \(type) successfully")
                    return ["success": true, "content": content]

                default:
                    return ["success": false, "error": "Invalid type '\(type)'. Use 'text', 'json', or 'base64'"]
                }
            } catch {
                print("Error reading file: \(error.localizedDescription)")
                return ["success": false, "error": error.localizedDescription]
            }
        }
    }

    // MARK: - File.Backup

    /// Write a JSON backup file for later restore (e.g. database export)
    /// Parameters:
    ///   - path: string — Backup file path (e.g. ".../backup.json")
    ///   - data: string — JSON string to persist
    /// Returns:
    ///   - success: boolean
    ///   - path: string — Absolute path where backup was written (present on success)
    class Backup: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            guard let path = parameters["path"] as? String, !path.isEmpty else {
                return ["success": false, "error": "'path' parameter is required"]
            }

            guard let data = parameters["data"] as? String else {
                return ["success": false, "error": "'data' parameter is required"]
            }

            print("Backup requested - path: '\(path)'")

            let fileURL = URL(fileURLWithPath: path)
            let fileManager = FileManager.default

            do {
                let parentDir = fileURL.deletingLastPathComponent()
                if !fileManager.fileExists(atPath: parentDir.path) {
                    try fileManager.createDirectory(at: parentDir, withIntermediateDirectories: true)
                }

                guard let encodedData = data.data(using: .utf8) else {
                    return ["success": false, "error": "Failed to encode data as UTF-8"]
                }

                try encodedData.write(to: fileURL)

                print("Backup written successfully to \(path)")
                return ["success": true, "path": fileURL.path]

            } catch {
                print("Error writing backup: \(error.localizedDescription)")
                return ["success": false, "error": error.localizedDescription]
            }
        }
    }

    // MARK: - File.CheckPermission

    /// Check storage read/write permission status.
    /// On iOS, the app sandbox is always accessible — no explicit permission is needed
    /// for reading/writing within the app's own Documents or Application Support directories.
    /// Returns:
    ///   - success: boolean — Always true
    ///   - read: boolean — Whether read access is available
    ///   - write: boolean — Whether write access is available
    class CheckPermission: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            print("Checking storage permissions")
            // iOS apps have full access to their sandbox without runtime permissions.
            // Photo library or iCloud access would require separate entitlements.
            return ["success": true, "read": true, "write": true]
        }
    }
}
