# File Plugin for NativePHP Mobile

File operations (move, copy, save, read, backup/restore) for NativePHP Mobile applications.

## Overview

The File API provides cross-platform file manipulation operations including saving content,
reading files, and backing up/restoring JSON data (e.g. database exports).

## Installation

```bash
composer require nativephp/mobile-file
```

## Usage

### PHP (Livewire/Blade)

```php
use Native\Mobile\Facades\File;

// Move a file
$result = File::move('/path/to/source.txt', '/path/to/destination.txt');

// Copy a file
$result = File::copy('/path/to/source.txt', '/path/to/copy.txt');

// Save text content
$result = File::save(storage_path('notes.txt'), 'Hello world', 'text');

// Save JSON
$result = File::save(storage_path('data.json'), json_encode($data), 'json');

// Save a base64 image
$result = File::save(storage_path('photo.jpg'), $base64Image, 'base64');

// Read a file
$result = File::read(storage_path('data.json'), 'json');
if ($result['success']) {
    $data = json_decode($result['content'], true);
}

// Backup database to JSON
$result = File::backup(storage_path('backup.json'), json_encode($dbData));

// Restore from backup
$result = File::read(storage_path('backup.json'), 'json');
if ($result['success']) {
    $restored = json_decode($result['content'], true);
}

// Check storage permissions (Android)
$perms = File::checkPermission();
// ['success' => true, 'read' => true, 'write' => true]
```

### JavaScript (Vue/React/Inertia)

```js
import { File } from '#nativephp';

// Move / Copy
await File.move('/path/to/source.txt', '/path/to/destination.txt');
await File.copy('/path/to/source.txt', '/path/to/copy.txt');

// Save text or JSON
await File.save({ path: '/storage/notes.txt', content: 'Hello world', type: 'text' });
await File.save({ path: '/storage/data.json', content: JSON.stringify(data), type: 'json' });

// Save a base64 image (data URI or raw base64 both accepted)
await File.save({ path: '/storage/photo.jpg', content: base64String, type: 'base64' });

// Read a file
const result = await File.read({ path: '/storage/data.json', type: 'json' });
if (result.success) {
    const data = JSON.parse(result.content);
}

// Backup — write JSON for later restore
const backup = await File.backup({ path: '/storage/backup.json', data: JSON.stringify(dbRows) });
// backup.path contains the absolute path written

// Restore — read the backup back
const restore = await File.read({ path: '/storage/backup.json', type: 'json' });
if (restore.success) {
    const rows = JSON.parse(restore.content);
}

// Check storage permissions (important on Android)
const perms = await File.checkPermission();
if (!perms.read || !perms.write) {
    // Prompt user to grant storage permissions in device Settings
}
```

## Methods

### `move(string $from, string $to): array`

Moves a file from source to destination.

| Parameter | Type | Description |
|-----------|------|-------------|
| `from` | string | Source file path |
| `to` | string | Destination file path |

**Returns:** `success: bool`, `error?: string`

### `copy(string $from, string $to): array`

Copies a file from source to destination.

| Parameter | Type | Description |
|-----------|------|-------------|
| `from` | string | Source file path |
| `to` | string | Destination file path |

**Returns:** `success: bool`, `error?: string`

### `save(string $path, string $content, string $type = 'text'): array`

Writes content to a file. Creates parent directories automatically.

| Parameter | Type | Description |
|-----------|------|-------------|
| `path` | string | Destination file path |
| `content` | string | Content to write |
| `type` | string | `"text"` \| `"json"` \| `"base64"` (default: `"text"`) |

For `base64`: both raw base64 and data URIs (`data:image/png;base64,...`) are accepted.

**Returns:** `success: bool`, `error?: string`

### `read(string $path, string $type = 'text'): array`

Reads content from a file.

| Parameter | Type | Description |
|-----------|------|-------------|
| `path` | string | Source file path |
| `type` | string | `"text"` \| `"json"` \| `"base64"` (default: `"text"`) |

For `base64`: returns the file bytes as a base64-encoded string (no data URI prefix).

**Returns:** `success: bool`, `content?: string`, `error?: string`

### `backup(string $path, string $data): array`

Writes a JSON string to a file for later restore. Designed for database export/backup workflows.

| Parameter | Type | Description |
|-----------|------|-------------|
| `path` | string | Backup file path |
| `data` | string | JSON string to persist |

**Returns:** `success: bool`, `path?: string` (absolute path written), `error?: string`

### `checkPermission(): array`

Checks storage read/write permission status. Handles Android API differences:

- **API 26–28** — checks `READ_EXTERNAL_STORAGE` + `WRITE_EXTERNAL_STORAGE`
- **API 29–32** — checks `READ_EXTERNAL_STORAGE` (write not needed for app-specific dirs)
- **API 33+** — checks `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` / `READ_MEDIA_AUDIO`
- **iOS** — always returns `true` (sandbox access requires no explicit permission)

**Returns:** `success: bool`, `read: bool`, `write: bool`

> **Note:** This plugin declares `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` in the
> Android manifest. Internal app storage (`storage_path()`) does **not** require these
> permissions. They are only needed when accessing paths outside the app's private directory.

## Behavior

- Parent directories are created automatically if they don't exist
- Existing destination files are overwritten
- File integrity is verified after copy operations
- On Android, if rename fails (cross-filesystem), falls back to copy + delete
- `base64` save strips data URI prefixes automatically (`data:image/png;base64,...`)

## Database Backup & Restore Example

```php
use Native\Mobile\Facades\File;

// Export
$rows = DB::table('products')->get()->toArray();
File::backup(storage_path('db/products_backup.json'), json_encode($rows));

// Restore
$result = File::read(storage_path('db/products_backup.json'), 'json');
if ($result['success']) {
    $rows = json_decode($result['content'], true);
    DB::table('products')->truncate();
    DB::table('products')->insert($rows);
}
```

```js
// React / Vue — export and restore
import { File } from '#nativephp';

async function exportDB(rows) {
    const perms = await File.checkPermission();
    if (!perms.write) {
        alert('Storage permission required');
        return;
    }
    return File.backup({ path: '/storage/backup.json', data: JSON.stringify(rows) });
}

async function importDB() {
    const result = await File.read({ path: '/storage/backup.json', type: 'json' });
    if (result.success) {
        return JSON.parse(result.content);
    }
}
```
