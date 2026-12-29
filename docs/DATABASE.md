# Database Design — Tasky (Room SQLite)

Dokumen ini menjadi sumber kebenaran skema database lokal Room (SQLite), relasi antar tabel, aturan penghapusan (*referential integrity*), serta strategi migrasi dari V1 ke V2.

---

## 1. Prinsip & Keputusan Terkunci

- **Offline-first**: Seluruh data disimpan lokal di `tasky.db` menggunakan Room (SQLite).
- **Timestamp**: Semua waktu (`dueDate`, `targetDate`, `triggerAtMillis`, `endDate`, `createdAt`, `updatedAt`, `completedAt`) disimpan sebagai **epoch millis UTC (`Long`)** dan dikonversi ke timezone perangkat saat ditampilkan.
- **Enum TypeConverters**: Semua enum (`TaskStatus`, `Priority`, `GoalStatus`, `ProjectStatus`, `RepeatType`, `RecurrenceFrequency`) disimpan sebagai `TEXT` (nama enum) agar penambahan nilai baru tidak memaksa migrasi.
- **Migrasi eksplisit**:
  - `exportSchema = true`, seluruh file JSON skema (`app/schemas/.../1.json`, `2.json`, dst.) wajib di-commit ke Git.
  - **Dilarang** memakai `fallbackToDestructiveMigration()`.
  - Setiap perubahan versi wajib memiliki `Migration` eksplisit dan diuji dengan `MigrationTestHelper`.
- **Preferensi aplikasi (`app_settings`)**: Diimplementasikan menggunakan Jetpack **Preferences DataStore** (`tasky_settings`) untuk menyimpan `theme_mode`, `onboarding_completed`, `last_used_category_id`, serta pengaturan global reminder di V2.

---

## 2. Diagram Relasi (Versi 2)

```
categories (1) ────< (N) tasks
goals      (1) ────< (N) projects   (nullable FK, ON DELETE SET NULL)
goals      (1) ────< (N) tasks      (nullable FK, ON DELETE SET NULL)
projects   (1) ────< (N) tasks      (nullable FK, ON DELETE SET NULL)
tasks      (1) ────< (N) reminders  (nullable FK, ON DELETE CASCADE)
tasks      (1) ────  (0..1) recurring_tasks (unique FK, ON DELETE CASCADE)
```

---

## 3. Daftar Tabel

### 3.1 `categories` (v1)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `name` | `TEXT` NOT NULL | Unique index; validasi unik case-insensitive di repository; maks 30 karakter |
| `icon` | `TEXT` NOT NULL | Emoji |
| `isSystem` | `INTEGER` (Boolean) NOT NULL | `1` untuk kategori sistem **Other** (tidak bisa dihapus/diubah) |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |

### 3.2 `tasks` (v1 → diperluas di v2)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `title` | `TEXT` NOT NULL | 1–100 karakter |
| `description` | `TEXT` NULL | Maks 1000 karakter |
| `categoryId` | `INTEGER` NOT NULL | FK → `categories.id` (`ON DELETE RESTRICT`), Index |
| `projectId` *(v2)* | `INTEGER` NULL | FK → `projects.id` (`ON DELETE SET NULL`), Index |
| `goalId` *(v2)* | `INTEGER` NULL | FK → `goals.id` (`ON DELETE SET NULL`), Index |
| `status` | `TEXT` NOT NULL | `TODO` / `COMPLETED` |
| `priority` | `TEXT` NOT NULL | `LOW` / `MEDIUM` / `HIGH` (default `MEDIUM`) |
| `dueDate` | `INTEGER` NULL | Epoch millis UTC, Index |
| `hasDueTime` | `INTEGER` (Boolean) NOT NULL | Default `0` (`false` → deadline 23:59:59 lokal) |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `updatedAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `completedAt` | `INTEGER` NULL | Epoch millis UTC |

### 3.3 `goals` (v2)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `title` | `TEXT` NOT NULL | 1–100 karakter |
| `description` | `TEXT` NULL | Maks 1000 karakter |
| `targetDate` | `INTEGER` NULL | Epoch millis UTC, Index |
| `status` | `TEXT` NOT NULL | `ACTIVE` / `COMPLETED` / `ARCHIVED`, Index |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `updatedAt` | `INTEGER` NOT NULL | Epoch millis UTC |

### 3.4 `projects` (v2)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `name` | `TEXT` NOT NULL | 1–100 karakter |
| `description` | `TEXT` NULL | Maks 1000 karakter |
| `goalId` | `INTEGER` NULL | FK → `goals.id` (`ON DELETE SET NULL`), Index |
| `status` | `TEXT` NOT NULL | `ACTIVE` / `COMPLETED` / `ARCHIVED`, Index |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `updatedAt` | `INTEGER` NOT NULL | Epoch millis UTC |

### 3.5 `reminders` (v2)
Mendukung pengingat yang terikat ke task tertentu **maupun** pengingat mandiri (dari layar Reminder).

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `taskId` | `INTEGER` NULL | FK → `tasks.id` (`ON DELETE CASCADE`), Index |
| `title` | `TEXT` NOT NULL | 1–100 karakter |
| `hour` | `INTEGER` NOT NULL | Jam lokal (0–23) |
| `minute` | `INTEGER` NOT NULL | Menit lokal (0–59) |
| `triggerAtMillis` | `INTEGER` NULL | Epoch millis UTC untuk jadwal berikutnya / one-time |
| `repeatType` | `TEXT` NOT NULL | `ONCE` / `DAILY` / `WEEKLY` / `CUSTOM_DAYS` |
| `repeatDays` | `TEXT` NOT NULL | Hari aktif ISO `1..7` dipisah koma (mis. `"1,3,5"` untuk Sen, Rab, Jum), default `""` |
| `isEnabled` | `INTEGER` (Boolean) NOT NULL | Index |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `updatedAt` | `INTEGER` NOT NULL | Epoch millis UTC |

### 3.6 `recurring_tasks` (v2)
Aturan pengulangan untuk sebuah task; saat task selesai, sistem menjadwalkan occurrence berikutnya.

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | `INTEGER` PK auto | |
| `taskId` | `INTEGER` NOT NULL | FK → `tasks.id` (`ON DELETE CASCADE`), Unique Index |
| `frequency` | `TEXT` NOT NULL | `DAILY` / `WEEKLY` / `MONTHLY` |
| `interval` | `INTEGER` NOT NULL | Default `1` (mis. tiap 1 hari / tiap 2 minggu) |
| `daysOfWeek` | `TEXT` NOT NULL | Opsional untuk `WEEKLY`, ISO `1..7` dipisah koma |
| `endDate` | `INTEGER` NULL | Batas akhir pengulangan (epoch millis UTC) |
| `isActive` | `INTEGER` (Boolean) NOT NULL | Index |
| `createdAt` | `INTEGER` NOT NULL | Epoch millis UTC |
| `updatedAt` | `INTEGER` NOT NULL | Epoch millis UTC |

---

## 4. Aturan Referential Integrity

- **Hapus Category (non-system)**: Diproses dalam transaksi (`db.withTransaction`) — seluruh task dipindahkan ke kategori sistem **Other**, lalu kategori dihapus (`FK RESTRICT` mencegah penghapusan paksa).
- **Hapus Project atau Goal**: Task di dalamnya **tidak hilang** (`ON DELETE SET NULL`), hanya dilepas relasinya (`projectId = NULL` / `goalId = NULL`). Project yang terhubung ke Goal juga tetap ada dengan `goalId = NULL`.
- **Hapus Task**: Reminder dan aturan recurring milik task tersebut otomatis ikut terhapus (`ON DELETE CASCADE`).

---

## 5. Riwayat Migrasi

| Versi | Migrasi | Perubahan |
|---|---|---|
| `1` | Initial V1 | Tabel `categories` dan `tasks` (`app/schemas/.../1.json`) |
| `1 → 2` | `MIGRATION_1_2` | Tambah tabel `goals`, `projects`, `reminders`, `recurring_tasks`; tambah kolom nullable `projectId` & `goalId` + FK `SET NULL` + index pada `tasks` (`app/schemas/.../2.json`) |

