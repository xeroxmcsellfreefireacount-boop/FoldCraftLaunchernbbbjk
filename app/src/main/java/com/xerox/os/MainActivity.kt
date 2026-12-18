package com.xerox.os

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private lateinit var library: GameLibrary
    private lateinit var list: LinearLayout
    private val red = Color.rgb(238, 48, 58)
    private val bg = Color.rgb(13, 15, 21)
    private val panel = Color.rgb(29, 32, 41)
    private val muted = Color.rgb(166, 172, 185)
    private var pendingCloud: CloudRequest? = null
    private data class CloudRequest(val operation: String, val endpoint: String, val username: String, val password: String, val passphrase: CharArray)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg; window.navigationBarColor = bg
        library = GameLibrary(this); renderHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setTextColor(Color.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(red); setOnClickListener { onClick() }
    }

    private fun renderHome() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(18), dp(18), dp(18), dp(12)) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("XEROX", 30f, red, true))
        brand.addView(text("GAMING HUB  /  PC GAMES", 10f, muted, true))
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(button("DEVICE • GPU", ::showSystemInfo), LinearLayout.LayoutParams(dp(104), dp(42)))
        root.addView(top)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(18))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(75, 18, 27), Color.rgb(34, 24, 34), Color.rgb(24, 29, 40))
            ).apply { cornerRadius = dp(18).toFloat(); setStroke(dp(1), Color.rgb(105, 42, 52)) }
        }
        hero.addView(text("YOUR PC GAMES.\nYOUR ANDROID.", 23f, Color.WHITE, true))
        hero.addView(text("A console-inspired library, made for touch and controller play.", 12f, muted), LinearLayout.LayoutParams(-1, dp(42)))
        hero.addView(button("＋  IMPORT GAME FOLDER", ::pickGameFolder), LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18); bottomMargin = dp(12) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        actions.addView(button("ENGINE BUNDLE", ::pickEngineBundle), LinearLayout.LayoutParams(0, dp(46), 1f))
        actions.addView(button("TOUCH SETUP", ::showTouchControls), LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(8) })
        root.addView(button("GAME STORES  •  STEAM / EPIC / GOG / MORE", ::showGameStores), LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(6) })
        root.addView(button("IMPORT / BROWSE GAME FILES", ::pickGameFolder), LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(6) })
        root.addView(button("AUTO SCAN • FIND GAME EXE FILES", ::pickScanFolder), LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(6) })
        val toolsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        toolsRow.addView(button("COMPATIBILITY DB", ::showCompatibilityDatabase), LinearLayout.LayoutParams(0, dp(46), 1f))
        toolsRow.addView(button("CLOUD SAVES", ::showCloudSaves), LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(8) })
        root.addView(toolsRow, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(6) })
        root.addView(actions, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(text("YOUR LIBRARY", 14f, Color.WHITE, true), LinearLayout.LayoutParams(-1, dp(42)))
        val scroll = ScrollView(this); list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val engineState = XeroxRuntime.status(this)
        root.addView(text("XEROX Runtime • ${if (engineState.ready) "Engine verified" else "Engine not installed"} • Touch mapper preview; Wine input backend unavailable", 10f, if (engineState.ready) Color.GREEN else Color.GRAY))
        setContentView(root); refreshGames()
    }

    private fun pickEngineBundle() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, 412)
    }

    private fun pickScanFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 414)
    }

    private fun pickGameFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 411)
    }

    @Deprecated("SAF callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) { pendingCloud?.passphrase?.fill('\u0000'); pendingCloud = null; return }
        val uri = data?.data ?: run { pendingCloud?.passphrase?.fill('\u0000'); pendingCloud = null; return }
        if (requestCode == 412) {
            AlertDialog.Builder(this).setTitle("Install XEROX engine bundle?")
                .setMessage("The ZIP must contain a complete ARM64 Box64 + x86_64 Wine runtime. Component-only archives are not sufficient.")
                .setNegativeButton("Cancel", null).setPositiveButton("Install") { _, _ ->
                    val progress = AlertDialog.Builder(this).setTitle("Installing engine")
                        .setMessage("Checking and extracting the runtime bundle…")
                        .setCancelable(false).create()
                    progress.show()
                    Thread {
                        val result = EngineBundleInstaller.install(this, uri)
                        runOnUiThread {
                            progress.dismiss()
                            AlertDialog.Builder(this).setTitle(if (result.success) "Engine bundle installed" else "Engine bundle rejected")
                                .setMessage(result.message).setPositiveButton("OK", null).show()
                            renderHome()
                        }
                    }.start()
                }.show()
            return
        }
        if (requestCode == 413) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) { }
            val request = pendingCloud ?: return
            pendingCloud = null
            runCloudOperation(request, uri)
            return
        }
        if (requestCode != 411 && requestCode != 414) return
        try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) { }
        val folder = DocumentFile.fromTreeUri(this, uri) ?: run { toast("Cannot read this folder"); return }
        if (requestCode == 414) scanAndImport(folder, uri) else browseGameFiles(folder, uri, "")
    }

    /** Internal XEROX browser. Android's system picker is used only once to grant folder access. */
    private fun browseGameFiles(dir: DocumentFile, grantedRoot: Uri, relative: String) {
        val children = runCatching { dir.listFiles().sortedWith(compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name?.lowercase() ?: "" }) }.getOrElse {
            toast("This folder cannot be read"); return
        }
        val dirs = children.filter { it.isDirectory }
        val exes = children.filter { it.isFile && (it.name?.endsWith(".exe", true) == true) }
        val entries = dirs.map { "📁  ${it.name ?: "Folder"}" } + exes.map { "▶  ${it.name ?: "Game.exe"}" }
        if (entries.isEmpty()) {
            AlertDialog.Builder(this).setTitle("${dir.name ?: "Game folder"}")
                .setMessage("No subfolders or EXE files here. Browse to the folder containing the game's main executable.")
                .setPositiveButton("Back", null).show(); return
        }
        AlertDialog.Builder(this).setTitle("XEROX FILE BROWSER  /  ${relative.ifBlank { "ROOT" }}")
            .setItems(entries.toTypedArray()) { _, which ->
                if (which < dirs.size) {
                    val child = dirs[which]
                    browseGameFiles(child, grantedRoot, if (relative.isBlank()) child.name ?: "" else "$relative/${child.name}")
                } else {
                    val exe = exes[which - dirs.size]
                    val relExe = if (relative.isBlank()) exe.name ?: "" else "$relative/${exe.name}"
                    AlertDialog.Builder(this).setTitle("Add this PC game?")
                        .setMessage("Executable: $relExe\nThe entire selected game folder remains the source; DLLs and data files are not discarded.")
                        .setNegativeButton("Cancel", null).setPositiveButton("Add to library") { _, _ ->
                            val title = dir.name?.takeIf { it.isNotBlank() } ?: "Windows Game"
                            library.addFolder(title, grantedRoot, relExe); refreshGames()
                            toast("Added to XEROX library. Runtime compatibility is not yet guaranteed.")
                        }.show()
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun scanAndImport(folder: DocumentFile, rootUri: Uri) {
        val found = mutableListOf<String>()
        scanExecutables(folder, "", found, 0)
        if (found.isEmpty()) { toast("No EXE files found in the selected folder"); return }
        val labels = found.map { path ->
            val file = path.substringAfterLast('/')
            val size = runCatching {
                var node = folder
                path.split('/').forEachIndexed { i, part -> node = node.findFile(part) ?: node }
                node.length()
            }.getOrDefault(0L)
            "$file  •  $path  •  ${if (size > 0) "${size / (1024 * 1024)} MB" else "size unknown"}"
        }
        AlertDialog.Builder(this).setTitle("XEROX AUTO SCAN • ${found.size} EXE files")
            .setMultiChoiceItems(labels.toTypedArray(), BooleanArray(found.size)) { _, _, _ -> }
            .setPositiveButton("Import selected") { dialog, _ ->
                val selected = (dialog as AlertDialog).listView
                val count = found.indices.count { selected.isItemChecked(it) }
                if (count == 0) { toast("Select at least one executable"); return@setPositiveButton }
                found.indices.filter { selected.isItemChecked(it) }.forEach { index ->
                    val rel = found[index]
                    val title = rel.substringAfterLast('/').removeSuffix(".exe").ifBlank { "Windows Game" }
                    library.addFolder(title, rootUri, rel)
                }
                refreshGames(); toast("Imported $count game entries. Files remain in their original folders.")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showCompatibilityDatabase() {
        val records = CompatibilityDatabase(this).all()
        val body = if (records.isEmpty()) "No compatibility results yet. XEROX will record launch failures and process starts separately. You can mark a game playable only after testing it." else
            records.take(40).joinToString("\n\n") { r ->
                "${r.gameTitle} • ${r.status}\n${r.device}\n${r.gpu} • ${r.android}\n${r.details}"
            }
        AlertDialog.Builder(this).setTitle("XEROX Compatibility Database (${records.size})")
            .setMessage(body).setPositiveButton("OK", null).show()
    }

    private fun showGameCompatibility(game: GameEntry) {
        val records = CompatibilityDatabase(this).all().filter { it.gameId == game.id }
        val body = if (records.isEmpty()) "No result recorded for this game on this device." else records.take(10).joinToString("\n\n") { "${it.status} • ${it.device}\n${it.details}" }
        AlertDialog.Builder(this).setTitle("${game.title} • Compatibility")
            .setMessage("$body\n\nOnly mark as playable after the game reaches gameplay and is tested. A process starting is not a compatibility pass.")
            .setPositiveButton("I tested it • Mark playable") { _, _ ->
                val gpu = GraphicsCompatibility.assess(XeroxRuntime.deviceInfo())
                CompatibilityDatabase(this).record(game, "USER_CONFIRMED_PLAYABLE", gpu.detectedGpu,
                    "User marked playable after manual gameplay test. Settings: ${game.resolution}, ${game.graphicsDriver}, ${game.box64Preset}.")
                toast("Saved as user-confirmed for this device")
            }.setNegativeButton("Close", null).show()
    }

    private fun showCloudSaves() {
        val endpoint = EditText(this).apply { hint = "HTTPS WebDAV file URL (e.g. https://server/remote.php/dav/files/user/game.xsc)"; setTextColor(Color.WHITE); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI }
        val username = EditText(this).apply { hint = "WebDAV username (optional)"; setTextColor(Color.WHITE) }
        val password = EditText(this).apply { hint = "WebDAV password / app password"; setTextColor(Color.WHITE); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val phrase = EditText(this).apply { hint = "Backup encryption passphrase (10+ characters)"; setTextColor(Color.WHITE); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)); addView(endpoint); addView(username); addView(password); addView(phrase); addView(text("Backups are encrypted locally with AES-256-GCM before upload. XEROX does not store your cloud password or encryption passphrase. Requires a WebDAV endpoint that accepts PUT and GET over HTTPS.", 11f, muted)) }
        AlertDialog.Builder(this).setTitle("XEROX • Encrypted Cloud Saves").setView(content)
            .setPositiveButton("Backup save folder") { _, _ -> requestCloudFolder("BACKUP", endpoint, username, password, phrase) }
            .setNeutralButton("Restore save folder") { _, _ -> requestCloudFolder("RESTORE", endpoint, username, password, phrase) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun requestCloudFolder(operation: String, endpoint: EditText, username: EditText, password: EditText, phrase: EditText) {
        val url = endpoint.text.toString().trim(); val secret = phrase.text.toString().toCharArray()
        if (!url.startsWith("https://", true) || secret.size < 10) { toast("Enter an HTTPS WebDAV URL and a passphrase of at least 10 characters"); secret.fill('\u0000'); return }
        pendingCloud = CloudRequest(operation, url, username.text.toString(), password.text.toString(), secret)
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }
        startActivityForResult(intent, 413)
    }

    private fun runCloudOperation(request: CloudRequest, folderUri: Uri) {
        val progress = AlertDialog.Builder(this).setTitle("XEROX Cloud Saves")
            .setMessage(if (request.operation == "BACKUP") "Encrypting and uploading save folder…" else "Downloading, decrypting and restoring save folder…")
            .setCancelable(false).create(); progress.show()
        Thread {
            val result = runCatching {
                if (request.operation == "BACKUP") CloudSaveManager.backup(this, folderUri, request.endpoint, request.username, request.password, request.passphrase)
                else CloudSaveManager.restore(this, folderUri, request.endpoint, request.username, request.password, request.passphrase)
            }.getOrElse { "Cloud save operation failed: ${it.message ?: it.javaClass.simpleName}" }
            runOnUiThread { progress.dismiss(); AlertDialog.Builder(this).setTitle("XEROX Cloud Saves").setMessage(result).setPositiveButton("OK", null).show() }
        }.start()
    }

    private fun openOfficialStore(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { toast("Could not open the official store page") }
    }

    private fun showGameStores() {
        val stores = arrayOf(
            "Steam  •  Store and account portal", "Epic Games Store  •  Store and account portal",
            "GOG  •  DRM-free catalog and account portal", "itch.io  •  Indie games and account portal",
            "Humble Store  •  Purchases and downloads", "Ubisoft Connect  •  Official portal",
            "EA app  •  Official portal", "Battle.net  •  Official portal", "Amazon Games  •  Official portal"
        )
        val urls = arrayOf("https://store.steampowered.com/", "https://store.epicgames.com/", "https://www.gog.com/",
            "https://itch.io/", "https://www.humblebundle.com/home", "https://connect.ubisoft.com/",
            "https://www.ea.com/ea-app", "https://www.battle.net/", "https://gaming.amazon.com/")
        AlertDialog.Builder(this).setTitle("XEROX • Game Stores")
            .setItems(stores) { _, which ->
                AlertDialog.Builder(this).setTitle(stores[which])
                    .setMessage("This opens the platform's official sign-in/store page. XEROX does not collect your password. Account-library synchronization and direct downloads require each platform's supported APIs and permissions; this build does not claim those integrations are active yet.")
                    .setPositiveButton("Open official page") { _, _ -> openOfficialStore(urls[which]) }
                    .setNegativeButton("Cancel", null).show()
            }
            .setPositiveButton("About store support") { _, _ ->
                AlertDialog.Builder(this).setTitle("Store integration status")
                    .setMessage("Phase 7 adds the store directory and safe official sign-in entry points. It does not yet import owned libraries or download protected games automatically. GOG/itch.io downloads and Steam/Epic account APIs need separate authenticated implementations.")
                    .setPositiveButton("OK", null).show()
            }.show()
    }

    private fun scanExecutables(dir: DocumentFile, prefix: String, output: MutableList<String>, depth: Int) {
        if (depth > 12 || output.size >= 100) return
        dir.listFiles().forEach { child ->
            val name = child.name ?: return@forEach
            val relative = if (prefix.isEmpty()) name else "$prefix/$name"
            if (child.isDirectory) scanExecutables(child, relative, output, depth + 1)
            else if (child.isFile && name.endsWith(".exe", ignoreCase = true)) output.add(relative)
        }
    }

    private fun refreshGames() {
        if (!::list.isInitialized) return
        list.removeAllViews(); val games = library.all()
        if (games.isEmpty()) list.addView(text("Your library is empty.\nImport a complete Windows game folder to include its EXE, DLLs and data files.", 15f, muted).apply { gravity = Gravity.CENTER; setPadding(dp(18), dp(44), dp(18), dp(44)) })
        games.forEach { game ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(14))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(panel); cornerRadius = dp(16).toFloat(); setStroke(dp(1), Color.rgb(52, 57, 70))
                }
            }
            val cover = FrameLayout(this).apply {
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.rgb(103, 24, 37), Color.rgb(37, 42, 58))
                ).apply { cornerRadius = dp(12).toFloat() }
                addView(text(game.title.take(1).uppercase(), 38f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
                addView(text("PC GAME", 9f, Color.LTGRAY, true).apply { gravity = Gravity.BOTTOM or Gravity.START; setPadding(dp(12), 0, 0, dp(10)) })
            }
            card.addView(cover, LinearLayout.LayoutParams(-1, dp(112)))
            card.addView(text(game.title, 18f, Color.WHITE, true), LinearLayout.LayoutParams(-1, dp(34)).apply { topMargin = dp(8) })
            card.addView(text(if (game.executableRelativePath.isNotBlank()) game.executableRelativePath else "Needs folder re-import", 11f, muted))
            card.addView(text("${game.profileName}  •  ${game.resolution}  •  ${game.memoryProfile}  •  ${game.fpsLimit} FPS", 10f, muted))
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(button("PLAY") { launchGame(game) }, LinearLayout.LayoutParams(0, dp(48), 1f))
            row.addView(button("Settings") { configureGame(game) }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(6) })
            row.addView(button("Compat") { showGameCompatibility(game) }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(6) })
            row.addView(button("Remove") { library.remove(game.id); refreshGames() }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(6) })
            card.addView(row, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(8) })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
    }

    private fun launchGame(game: GameEntry) {
        val status = XeroxRuntime.status(this)
        if (!status.ready) {
            val device = XeroxRuntime.deviceInfo()
            AlertDialog.Builder(this).setTitle("XEROX engine is not ready")
                .setMessage("${status.message}\n\nGPU: ${device.optString("glRenderer", "unknown")}\nABI: ${device.optString("abi", "unknown")}\n\nThis build does not contain the complete Wine + Box64 runtime. The game will not be reported as running.")
                .setPositiveButton("OK", null).show(); return
        }
        val staged = RuntimeManager(this).stageExecutable(game)
        val exe = staged.file
        if (exe == null) { toast(staged.error ?: "Could not prepare game"); return }
        val result = runCatching { XeroxRuntime.launch(this, game, exe) }.getOrElse { -99 }
        val gpu = GraphicsCompatibility.assess(XeroxRuntime.deviceInfo())
        if (result > 0) {
            CompatibilityDatabase(this).record(game, "PROCESS_STARTED_UNVERIFIED", gpu.detectedGpu,
                "Compatibility process PID $result started. This is not proof that the game reached gameplay.")
            toast("Runtime process started (PID $result). Not yet verified as playable.")
        } else {
            CompatibilityDatabase(this).record(game, "LAUNCH_FAILED", gpu.detectedGpu, "Runtime launch failed with code $result")
            toast("Runtime launch failed (code $result)")
        }
    }

    private fun configureGame(game: GameEntry) {
        val presets = arrayOf("COMPATIBILITY", "STABILITY", "PERFORMANCE")
        val gpu = GraphicsCompatibility.assess(XeroxRuntime.deviceInfo())
        val deviceProfile = DeviceCompatibility.detect(gpu)
        // Only expose paths actually present in this build/device probe. No placeholder Zink/VirGL/Turnip entries.
        val drivers = if (gpu.availablePaths.contains("Native Vulkan (system driver)"))
            arrayOf("AUTO", "OPENGL ES (system)", "NATIVE VULKAN (system driver)")
        else arrayOf("AUTO", "OPENGL ES (system)")
        val preset = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, presets); setSelection(presets.indexOf(game.box64Preset).coerceAtLeast(0)) }
        val driver = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, drivers); setSelection(drivers.indexOf(game.graphicsDriver).coerceAtLeast(0)) }
        val resolutionOptions = arrayOf("960x540", "1280x720", "1600x900", "1920x1080", "2560x1440", "Native / Auto")
        val resolution = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, resolutionOptions); setSelection(resolutionOptions.indexOf(game.resolution).takeIf { it >= 0 } ?: 1) }
        val profileNames = arrayOf("COMPATIBILITY", "LOW_RAM_4GB", "BALANCED", "VISUAL")
        val memoryOptions = arrayOf("AUTO", "LOW (4 GB devices)", "BALANCED", "HIGH (6 GB+ recommended)")
        val fpsOptions = arrayOf(30, 45, 60, 90, 120, 144, 0)
        val inputOptions = arrayOf("TOUCH_DEFAULT", "TOUCH_COMPACT", "GAMEPAD", "KEYBOARD_MOUSE")
        val profileChoice = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, profileNames); setSelection(profileNames.indexOf(game.profileName).coerceAtLeast(0)) }
        val memoryChoice = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, memoryOptions); setSelection(memoryOptions.indexOf(game.memoryProfile).coerceAtLeast(0)) }
        val fpsChoice = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, fpsOptions.map { if (it == 0) "Unlimited / driver default" else "$it FPS" }); setSelection(fpsOptions.indexOf(game.fpsLimit).coerceAtLeast(2)) }
        val inputChoice = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, inputOptions); setSelection(inputOptions.indexOf(game.inputProfile).coerceAtLeast(0)) }
        val full = CheckBox(this).apply { text = "Force fullscreen"; setTextColor(Color.WHITE); isChecked = game.forceFullscreen }
        val chip = "${android.os.Build.MANUFACTURER} ${android.os.Build.HARDWARE} ${android.os.Build.MODEL}"
        val profile = DeviceCompatibility.detect(gpu)
        val note = text("Device: $chip\nSoC family: ${profile.socFamily}\nABI: ${profile.abiStatus}\nGPU: ${gpu.family} (${gpu.detectedGpu})\nRecommended: ${gpu.recommendedPath}\n${profile.gpuPath}\n${profile.note}\nRenderer choices are limited to paths detected on this device. A detected Vulkan driver does not prove DXVK/game compatibility.", 12f, red)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4)); addView(text("Game profile", 13f)); addView(profileChoice); addView(text("Box64 CPU preset", 13f)); addView(preset); addView(text("Memory profile", 13f)); addView(memoryChoice); addView(text("Graphics renderer", 13f)); addView(driver); addView(text("Resolution preset", 13f)); addView(resolution); addView(text("FPS preference", 13f)); addView(fpsChoice); addView(text("Input layout", 13f)); addView(inputChoice); addView(full); addView(note); addView(text("Profile values are saved per game. FPS/memory/renderer preferences only take effect when the corresponding runtime and display backend implement them.", 11f, muted)) }
        AlertDialog.Builder(this).setTitle(game.title).setView(content).setPositiveButton("Save") { _, _ ->
            library.update(game.copy(box64Preset = presets[preset.selectedItemPosition], graphicsDriver = drivers[driver.selectedItemPosition], resolution = resolutionOptions[resolution.selectedItemPosition], forceFullscreen = full.isChecked, profileName = profileNames[profileChoice.selectedItemPosition], memoryProfile = memoryOptions[memoryChoice.selectedItemPosition], fpsLimit = fpsOptions[fpsChoice.selectedItemPosition], inputProfile = inputOptions[inputChoice.selectedItemPosition])); refreshGames()
        }.setNegativeButton("Cancel", null).show()
    }


    private fun loadTouchProfile(): TouchControlProfile = TouchControlProfile.fromJson(
        getSharedPreferences("xerox_touch_controls", MODE_PRIVATE).getString("profile", null))

    private fun saveTouchProfile(profile: TouchControlProfile) {
        getSharedPreferences("xerox_touch_controls", MODE_PRIVATE).edit().putString("profile", profile.toJson()).apply()
    }

    private fun showTouchControls() {
        val profile = loadTouchProfile()
        AlertDialog.Builder(this).setTitle("XEROX • Touch controls")
            .setMessage("Configure the default touch layout or run a multi-touch input test.\n\nImportant: the current runtime does not yet expose a Wine/XServer input endpoint, so these events are verified in the mapper only and are not sent to a running PC game.")
            .setPositiveButton("Test layout") { _, _ -> showTouchTest(profile) }
            .setNeutralButton("Edit mappings") { _, _ -> editTouchMappings(profile) }
            .setNegativeButton("Close", null).show()
    }

    private fun editTouchMappings(p: TouchControlProfile) {
        val fields = listOf(
            "Move up" to p.moveUp, "Move down" to p.moveDown, "Move left" to p.moveLeft, "Move right" to p.moveRight,
            "Button A" to p.actionA, "Button B" to p.actionB, "Button X" to p.actionX, "Button Y" to p.actionY
        )
        val edits = fields.map { (label, value) ->
            val e = EditText(this).apply { setSingleLine(true); setText(value); setTextColor(Color.WHITE); hint = label }
            e.tag = label
            e
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8))
            fields.indices.forEach { i -> addView(text(fields[i].first, 11f, muted)); addView(edits[i]) }
        }
        AlertDialog.Builder(this).setTitle("Edit key mapping").setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton("Save") { _, _ ->
                val keys = edits.map { it.text.toString().trim().uppercase().ifBlank { "UNBOUND" }.take(12) }
                saveTouchProfile(TouchControlProfile(keys[0], keys[1], keys[2], keys[3], keys[4], keys[5], keys[6], keys[7], p.lookSensitivity))
                toast("Touch mapping saved")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showTouchTest(profile: TouchControlProfile) {
        val sink = DiagnosticInputSink()
        val status = text("Touch and hold the joystick/buttons; use another finger for look movement.", 12f, muted)
        val overlay = TouchControlOverlay(this, profile, sink).apply {
            setBackgroundColor(Color.rgb(15, 18, 25))
            onEvent = { event -> runOnUiThread { status.text = "Events: $event • total ${eventCount}" } }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8))
            addView(overlay, LinearLayout.LayoutParams(-1, dp(340)))
            addView(status, LinearLayout.LayoutParams(-1, dp(44)))
        }
        AlertDialog.Builder(this).setTitle("Touch input diagnostic")
            .setView(layout).setPositiveButton("Done", null).show()
    }

    private fun showSystemInfo() {
        val status = XeroxRuntime.status(this)
        val device = XeroxRuntime.deviceInfo()
        val gpu = GraphicsCompatibility.assess(device)
        val message = listOf(
            "Android: ${android.os.Build.VERSION.RELEASE}",
            "Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
            "Hardware: ${android.os.Build.HARDWARE}",
            "SoC hint: ${android.os.Build.BOARD} / ${android.os.Build.PRODUCT}",
            "ABI: ${android.os.Build.SUPPORTED_ABIS.joinToString()}",
            "GPU family: ${gpu.family}",
            "OpenGL GPU: ${device.optString("glRenderer", "unknown")}",
            "Vulkan device: ${device.optString("vulkanDeviceName", "unavailable")}",
            "Vulkan available: ${device.optBoolean("vulkanAvailable", false)}",
            "Vulkan API (raw): ${device.optInt("vulkanApiVersion", 0)}",
            "Recommended path: ${gpu.recommendedPath}", gpu.note,
            "Engine: ${status.message}",
            "This is a capability probe, not a successful game-render test."
        ).joinToString("\n")
        AlertDialog.Builder(this).setTitle("XEROX • Device diagnostics")
            .setMessage(message).setPositiveButton("OK", null).show()
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
