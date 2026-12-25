package com.example.utils

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object WebCompanionGenerator {

    fun writeWebAppToUri(context: Context, uri: Uri, workspaceName: String, ownerName: String): Boolean {
        return try {
            val html = buildStandaloneWebAppHtml(workspaceName, ownerName)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(html.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun writeWebAppZipToUri(context: Context, uri: Uri, workspaceName: String, ownerName: String): Boolean {
        return try {
            val zipBytes = buildWebAppZipBytes(workspaceName, ownerName)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(zipBytes)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun buildWebAppZipBytes(workspaceName: String, ownerName: String): ByteArray {
        val baos = ByteArrayOutputStream()
        val css = buildWebStyles()
        val js = buildWebAppScript(workspaceName, ownerName)
        val standaloneHtml = buildStandaloneWebAppHtml(workspaceName, ownerName)
        val manifest = buildWebManifest(workspaceName)

        ZipOutputStream(baos).use { zos ->
            fun addTextEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            // index.html is 100% self-contained so opening it directly via file:// works immediately
            addTextEntry("index.html", standaloneHtml)
            // Also include clean separated web assets for static hosting / customization
            addTextEntry("styles.css", css)
            addTextEntry("app.js", js)
            addTextEntry("manifest.json", manifest)
        }
        return baos.toByteArray()
    }

    fun buildWebManifest(workspaceName: String): String {
        val cleanName = workspaceName.replace("\"", "'").ifBlank { "Sangam" }
        return """
            {
              "name": "Dharm — $cleanName",
              "short_name": "Dharm",
              "start_url": "./index.html",
              "display": "standalone",
              "background_color": "#05080E",
              "theme_color": "#00F5A0",
              "description": "Unlimited real-time messaging, AI photo/video studio, dev collaboration & business deals."
            }
        """.trimIndent()
    }

    fun buildStandaloneWebAppHtml(workspaceName: String, ownerName: String): String {
        val safeName = escapeHtml(workspaceName.ifBlank { "Sangam" })
        val safeOwner = escapeHtml(ownerName.ifBlank { "Friend" })
        val css = buildWebStyles()
        val body = buildWebBodyHtml(safeName, safeOwner)
        val js = buildWebAppScript(workspaceName, ownerName)
        return "<!DOCTYPE html>\n" +
            "<html lang=\"en\">\n" +
            "<head>\n" +
            "<meta charset=\"UTF-8\" />\n" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0\" />\n" +
            "<meta name=\"theme-color\" content=\"#05080E\" />\n" +
            "<title>Sangam Web — $safeName</title>\n" +
            "<style>\n$css\n</style>\n" +
            "</head>\n" +
            "<body>\n$body\n" +
            "<script>\n$js\n</script>\n" +
            "</body>\n" +
            "</html>\n"
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    fun buildWebStyles(): String = """
        :root {
          --bg: #05080E; --surface: #0B111C; --elevated: #131D2E; --highest: #1A2740;
          --border: #273752; --primary: #00F5A0; --on-primary: #022016;
          --secondary: #38BDF8; --tertiary: #C084FC; --warning: #FBBF24; --danger: #FB7185;
          --text: #F8FAFC; --text-sec: #CBD5E1; --muted: #889BB5;
          --outgoing: #0A362A; --incoming: #111A29; --glass: rgba(11,17,28,0.88);
          --pattern: radial-gradient(rgba(0,245,160,0.08) 1px, transparent 1px);
          --pattern-size: 22px 22px;
        }
        [data-theme="tokyo"] {
          --bg: #000000; --surface: #07090F; --elevated: #0F1422; --highest: #172036;
          --border: #253252; --primary: #00FFE0; --secondary: #FF2E93; --tertiary: #FFE600;
          --outgoing: #072B2D; --incoming: #0C101C; --glass: rgba(7,9,15,0.9);
        }
        [data-theme="velvet"] {
          --bg: #0A0612; --surface: #120B20; --elevated: #1C1232; --highest: #271A45;
          --border: #39285E; --primary: #F5B731; --on-primary: #1F1400;
          --secondary: #E879F9; --tertiary: #34D399;
          --outgoing: #2C1D0B; --incoming: #160E28; --glass: rgba(18,11,32,0.9);
        }
        [data-theme="solar"] {
          --bg: #0E0708; --surface: #180D10; --elevated: #241418; --highest: #331C22;
          --border: #472931; --primary: #FF6B4A; --on-primary: #260602;
          --secondary: #FFBE0B; --tertiary: #38BDF8;
          --outgoing: #361511; --incoming: #1C1013; --glass: rgba(24,13,16,0.9);
        }
        [data-theme="emerald"] {
          --bg: #030A07; --surface: #07140E; --elevated: #0E2218; --highest: #163225;
          --border: #214A36; --primary: #00FFA3; --on-primary: #022014;
          --secondary: #2DD4BF; --tertiary: #A3E635;
          --outgoing: #073222; --incoming: #0A1811; --glass: rgba(7,20,14,0.9);
        }
        [data-theme="cosmic"] {
          --bg: #090514; --surface: #110A24; --elevated: #1A1036; --highest: #26184D;
          --border: #3B286E; --primary: #FF3EC9; --on-primary: #24021C;
          --secondary: #38BDF8; --tertiary: #FDE047;
          --outgoing: #331130; --incoming: #130B29; --glass: rgba(17,10,36,0.9);
        }
        [data-theme="light"] {
          --bg: #F3F7FC; --surface: #FFFFFF; --elevated: #EAF0F8; --highest: #DCE5F2;
          --border: #CBD8EB; --primary: #059669; --on-primary: #FFFFFF;
          --secondary: #2563EB; --tertiary: #7C3AED;
          --text: #0F172A; --text-sec: #334155; --muted: #64748B;
          --outgoing: #D1FAE5; --incoming: #FFFFFF; --glass: rgba(255,255,255,0.92);
        }
        [data-tex="grid"] {
          --pattern: linear-gradient(to right, rgba(148,163,184,0.06) 1px, transparent 1px),
                     linear-gradient(to bottom, rgba(148,163,184,0.06) 1px, transparent 1px);
          --pattern-size: 26px 26px;
        }
        [data-tex="neural"] {
          --pattern: radial-gradient(circle at 20% 25%, rgba(0,245,160,0.09), transparent 45%),
                     radial-gradient(circle at 80% 75%, rgba(56,189,248,0.09), transparent 45%);
          --pattern-size: 100% 100%;
        }
        [data-tex="solid"] { --pattern: none; }

        * { box-sizing: border-box; }
        body {
          margin: 0; background: var(--bg); color: var(--text);
          font-family: Inter, system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
          height: 100vh; height: 100dvh; display: flex; flex-direction: column; overflow: hidden;
        }
        .topbar {
          background: var(--glass); backdrop-filter: blur(14px);
          border-bottom: 1px solid var(--border); padding: 8px 14px;
          display: flex; align-items: center; justify-content: space-between; gap: 8px; flex-wrap: wrap;
          z-index: 20;
        }
        .brand-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
        .logo-badge {
          width: 34px; height: 34px; border-radius: 11px;
          background: linear-gradient(135deg, var(--primary), var(--secondary));
          display: flex; align-items: center; justify-content: center;
          color: var(--on-primary); font-weight: 900; font-size: 18px;
          box-shadow: 0 4px 16px rgba(0,245,160,0.25);
        }
        .brand-title { font-weight: 800; font-size: 17px; letter-spacing: -0.02em; }
        .pill {
          font-size: 10px; padding: 3px 8px; border-radius: 99px; font-weight: 800;
          background: rgba(0,245,160,0.14); color: var(--primary); border: 1px solid rgba(0,245,160,0.3);
        }
        .btn {
          background: var(--elevated); color: var(--text); border: 1px solid var(--border);
          border-radius: 12px; padding: 7px 11px; cursor: pointer; font-size: 12px; font-weight: 650;
          display: inline-flex; align-items: center; gap: 5px;
          transition: transform .15s cubic-bezier(.34,1.56,.64,1), border-color .15s, background .15s;
        }
        .btn:hover { border-color: var(--primary); }
        .btn:active { transform: scale(0.92); }
        .btn-primary { background: var(--primary); color: var(--on-primary); border-color: transparent; }
        .btn-sec { background: var(--secondary); color: #031525; border-color: transparent; }
        .btn-warn { background: var(--warning); color: #241300; border-color: transparent; }
        .btn-danger { background: var(--danger); color: #2A030B; border-color: transparent; }
        .btn-sm { padding: 5px 9px; font-size: 11px; border-radius: 9px; }

        .app-shell {
          flex: 1; display: flex; min-height: 0; position: relative;
          background-image: var(--pattern); background-size: var(--pattern-size);
        }
        .sidebar {
          width: 340px; min-width: 280px; background: var(--surface);
          border-right: 1px solid var(--border); display: flex; flex-direction: column; min-height: 0;
        }
        .stories-bar {
          display: flex; gap: 10px; overflow-x: auto; padding: 10px 12px;
          border-bottom: 1px solid var(--border);
        }
        .story-ring {
          display: flex; flex-direction: column; align-items: center; gap: 4px; cursor: pointer; flex-shrink: 0;
        }
        .story-circle {
          width: 46px; height: 46px; border-radius: 50%; padding: 2px;
          background: linear-gradient(135deg, var(--primary), var(--secondary), var(--tertiary));
          display: flex; align-items: center; justify-content: center;
          transition: transform .2s;
        }
        .story-circle:hover { transform: scale(1.08); }
        .story-inner {
          width: 100%; height: 100%; border-radius: 50%; background: var(--surface);
          display: flex; align-items: center; justify-content: center; font-weight: 800; font-size: 12px;
        }
        .search-wrap { padding: 8px 12px; }
        .input {
          width: 100%; background: var(--elevated); color: var(--text);
          border: 1px solid var(--border); border-radius: 13px; padding: 9px 12px;
          outline: none; font-size: 13px;
        }
        .input:focus { border-color: var(--primary); }
        .filter-row {
          display: flex; gap: 6px; overflow-x: auto; padding: 2px 12px 8px;
          border-bottom: 1px solid var(--border);
        }
        .chip {
          padding: 5px 10px; border-radius: 99px; font-size: 11px; font-weight: 650; cursor: pointer;
          background: var(--elevated); border: 1px solid var(--border); color: var(--text-sec); white-space: nowrap;
        }
        .chip.active { background: var(--primary); color: var(--on-primary); border-color: transparent; }
        .chats { flex: 1; overflow-y: auto; padding: 8px; display: flex; flex-direction: column; gap: 4px; }
        .chat-item {
          padding: 10px 12px; border-radius: 14px; cursor: pointer;
          border: 1px solid transparent; display: flex; gap: 10px; align-items: center;
          transition: transform .15s, background .15s;
        }
        .chat-item:hover { background: var(--elevated); transform: translateX(2px); }
        .chat-item.active { background: var(--elevated); border-color: var(--primary); }
        .avatar {
          width: 40px; height: 40px; border-radius: 13px; flex-shrink: 0;
          background: var(--highest); border: 1px solid var(--border);
          display: flex; align-items: center; justify-content: center; font-weight: 800; font-size: 13px;
          position: relative;
        }
        .dot-online {
          width: 10px; height: 10px; border-radius: 50%; background: var(--primary);
          border: 2px solid var(--surface); position: absolute; right: -2px; bottom: -2px;
        }
        .chat-meta { flex: 1; min-width: 0; }
        .chat-title-row { display: flex; justify-content: space-between; align-items: center; gap: 6px; }
        .chat-title { font-weight: 700; font-size: 13.5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
        .chat-sub { font-size: 11.5px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 2px; }
        .unread-badge { background: var(--primary); color: var(--on-primary); font-size: 10px; font-weight: 800; border-radius: 99px; padding: 2px 6px; }

        .main { flex: 1; display: flex; flex-direction: column; min-width: 0; min-height: 0; position: relative; }
        .chat-header {
          padding: 10px 14px; background: var(--glass); backdrop-filter: blur(12px);
          border-bottom: 1px solid var(--border); display: flex; justify-content: space-between; align-items: center; gap: 8px;
        }
        .feed {
          flex: 1; overflow-y: auto; padding: 16px; display: flex; flex-direction: column; gap: 10px;
        }
        @keyframes popIn {
          0% { opacity: 0; transform: scale(0.86) translateY(10px); }
          70% { transform: scale(1.02); }
          100% { opacity: 1; transform: scale(1); }
        }
        .msg-wrap { display: flex; flex-direction: column; max-width: 78%; animation: popIn .26s cubic-bezier(.34,1.56,.64,1); }
        .msg-wrap.mine { align-self: flex-end; align-items: flex-end; }
        .msg-wrap.theirs { align-self: flex-start; align-items: flex-start; }
        .bubble {
          padding: 10px 14px; border-radius: 18px; border: 1px solid var(--border);
          background: var(--incoming); line-height: 1.48; font-size: 13.5px; word-break: break-word;
          box-shadow: 0 4px 14px rgba(0,0,0,0.18);
        }
        .msg-wrap.mine .bubble { background: var(--outgoing); border-color: rgba(0,245,160,0.28); }
        .msg-wrap.ai .bubble { border-color: var(--secondary); background: rgba(56,189,248,0.11); }
        .msg-sender { font-size: 11px; font-weight: 700; color: var(--secondary); margin-bottom: 4px; }
        .msg-reply {
          border-left: 3px solid var(--primary); padding: 4px 8px; margin-bottom: 6px;
          background: rgba(255,255,255,0.04); border-radius: 6px; font-size: 11.5px; color: var(--text-sec);
        }
        .msg-foot { display: flex; align-items: center; gap: 6px; margin-top: 5px; font-size: 10.5px; color: var(--muted); }
        .msg-actions { display: flex; gap: 4px; margin-top: 3px; opacity: 0.85; flex-wrap: wrap; }
        .act-pill {
          background: var(--elevated); border: 1px solid var(--border); border-radius: 99px;
          padding: 2px 7px; font-size: 10.5px; cursor: pointer; color: var(--text-sec);
        }
        .act-pill:hover { border-color: var(--primary); color: var(--text); }
        .code-card {
          background: #060911; border: 1px solid var(--border); border-radius: 12px;
          padding: 10px; margin-top: 6px; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px;
        }
        .code-card pre { margin: 8px 0 0; overflow-x: auto; color: #E2E8F0; white-space: pre-wrap; }
        .card-box {
          margin-top: 6px; padding: 10px 12px; border-radius: 13px;
          background: var(--surface); border: 1px solid var(--border); min-width: 240px;
        }
        .poll-opt {
          margin-top: 6px; padding: 7px 10px; border-radius: 10px; border: 1px solid var(--border);
          background: var(--elevated); cursor: pointer; position: relative; overflow: hidden;
        }
        .poll-fill { position: absolute; left: 0; top: 0; bottom: 0; background: rgba(0,245,160,0.2); pointer-events: none; transition: width .3s; }
        .img-preview { max-width: 100%; max-height: 280px; border-radius: 12px; display: block; margin-top: 6px; cursor: pointer; }
        .reel-canvas { width: 100%; max-width: 360px; border-radius: 12px; border: 1px solid var(--primary); margin-top: 6px; display: block; }

        .copilot-strip {
          display: flex; gap: 6px; overflow-x: auto; padding: 6px 12px;
          background: var(--surface); border-top: 1px solid var(--border);
        }
        .composer {
          padding: 10px 14px; background: var(--glass); border-top: 1px solid var(--border);
          display: flex; gap: 8px; align-items: center;
        }
        .drop-overlay {
          position: absolute; inset: 14px; border: 2.5px dashed var(--primary); border-radius: 20px;
          background: rgba(5,8,14,0.9); display: none; align-items: center; justify-content: center;
          flex-direction: column; gap: 8px; font-weight: 800; font-size: 18px; z-index: 50;
        }
        .modal-backdrop {
          position: fixed; inset: 0; background: rgba(2,6,14,0.78); backdrop-filter: blur(6px);
          display: none; align-items: center; justify-content: center; z-index: 80; padding: 16px;
        }
        .modal-backdrop.open { display: flex; }
        .modal-card {
          background: var(--surface); border: 1.5px solid var(--border); border-radius: 22px;
          width: 100%; max-width: 560px; max-height: 90vh; overflow-y: auto; padding: 18px;
          box-shadow: 0 20px 60px rgba(0,0,0,0.5); animation: popIn .22s ease-out;
        }
        .grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
        .field-label { font-size: 11.5px; font-weight: 700; color: var(--muted); margin: 8px 0 4px; display: block; }
        .confetti-canvas { position: fixed; inset: 0; pointer-events: none; z-index: 120; }
        .mobile-only { display: none; }
        @media (max-width: 820px) {
          .sidebar { width: 100%; }
          .main.mobile-hidden { display: none; }
          .sidebar.mobile-hidden { display: none; }
          .mobile-only { display: inline-flex; }
          .msg-wrap { max-width: 90%; }
          .grid-2 { grid-template-columns: 1fr; }
        }
    """.trimIndent()

    fun buildWebBodyHtml(safeName: String, safeOwner: String): String = """
        <canvas class="confetti-canvas" id="confetti"></canvas>
        <header class="topbar">
          <div class="brand-row">
            <div class="logo-badge">⚡</div>
            <div>
              <div class="brand-title">Sangam <span class="pill">UNLIMITED WEB</span></div>
              <div style="font-size:11px;color:var(--muted);">Signed in: <strong style="color:var(--text)" id="ownerBadge">$safeOwner</strong> • <span id="spaceBadge">$safeName</span></div>
            </div>
            <button class="btn btn-primary" id="downloadAppBtn" onclick="downloadApp()" title="Install Dharm App or download complete working index.html">⬇️ Download App</button>
            <button class="btn" onclick="exportBackupJson()" title="Download chats & files backup">💾 Backup</button>
          </div>
          <div class="brand-row">
            <button class="btn" onclick="launchParty(true)" title="60fps Confetti Cannon">🎉 Party</button>
            <button class="btn btn-sec" onclick="openAiStudio(0)">🎨 AI Photo / Remix</button>
            <button class="btn btn-warn" onclick="openAiStudio(2)">🎬 AI Video</button>
            <button class="btn" onclick="cycleTheme()" id="themeBtn">Theme</button>
            <button class="btn" onclick="cycleTexture()" id="texBtn">Texture</button>
            <button class="btn" onclick="openModal('sprintModal')">📋 Tasks</button>
            <button class="btn" onclick="openModal('vaultModal')">📁 Vault</button>
            <button class="btn" onclick="openModal('settingsModal')">⚙️</button>
          </div>
        </header>

        <div class="app-shell">
          <aside class="sidebar" id="sidebar">
            <div style="padding:10px 12px;display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid var(--border);">
              <strong style="font-size:13px;">Chats &amp; Channels</strong>
              <button class="btn btn-primary btn-sm" onclick="openNewRoomModal()">+ New Room</button>
            </div>
            <div class="stories-bar" id="storiesBar"></div>
            <div class="search-wrap">
              <input class="input" id="searchInput" placeholder="Search chats, code, deals, files… (Ctrl+K)" oninput="renderChatList()" />
            </div>
            <div class="filter-row" id="filterRow"></div>
            <div class="chats" id="chatList"></div>
          </aside>

          <main class="main" id="main">
            <div class="chat-header">
              <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                <button class="btn btn-sm mobile-only" onclick="showMobileChats()">←</button>
                <div class="avatar" id="headerAvatar">✨<span class="dot-online"></span></div>
                <div style="min-width:0;">
                  <div class="chat-title" id="activeTitle">Sangam AI ✨</div>
                  <div class="chat-sub" id="activeSub">Everyday • Dev • Business Workspace</div>
                </div>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button class="btn btn-sm" onclick="startCall(false)">📞</button>
                <button class="btn btn-sm btn-primary" onclick="startCall(true)">📹</button>
                <button class="btn btn-sm" onclick="toggleSearchInChat()">🔍</button>
              </div>
            </div>

            <div id="inChatSearchBar" style="display:none;padding:8px 14px;background:var(--surface);border-bottom:1px solid var(--border);">
              <input class="input" id="inChatSearchInput" placeholder="Filter messages in this room…" oninput="renderFeed()" />
            </div>

            <div class="feed" id="feed"></div>

            <div id="replyBanner" style="display:none;padding:6px 14px;background:var(--elevated);border-top:1px solid var(--border);justify-content:space-between;align-items:center;font-size:12px;">
              <span id="replyLabel"></span>
              <button class="btn btn-sm" onclick="clearComposerContext()">✕</button>
            </div>

            <div class="copilot-strip">
              <button class="chip" onclick="openAiStudio(0)">🎨 AI Photo</button>
              <button class="chip" onclick="openAiStudio(1)">🖌️ Remix Photo</button>
              <button class="chip" onclick="openAiStudio(2)">🎬 AI Video Reel</button>
              <button class="chip" onclick="openModal('snippetModal')">💻 Code Snippet</button>
              <button class="chip" onclick="openModal('taskModal')">🐞 Bug / Task</button>
              <button class="chip" onclick="openModal('pollModal')">📊 Poll</button>
              <button class="chip" onclick="openModal('dealModal')">🤝 Business Deal</button>
              <button class="chip" onclick="summarizeChatAi()">✨ Summarize</button>
              <button class="chip" onclick="aiJokePrompt()">☕ Funny Joke</button>
            </div>

            <div class="composer">
              <label class="btn" title="Attach Files">📎<input type="file" multiple hidden onchange="handleFileList(this.files)" /></label>
              <label class="btn" title="Upload Folder">📂<input type="file" webkitdirectory directory multiple hidden onchange="handleFileList(this.files)" /></label>
              <button class="btn" id="micBtn" onclick="toggleVoiceRecord()" title="Record Voice Note">🎙️</button>
              <input class="input" id="msgInput" placeholder="Message friends, devs, clients, or ask @dharm…" onkeydown="if(event.key==='Enter')sendMsg()" />
              <button class="btn btn-primary" onclick="sendMsg()">Send ➤</button>
            </div>

            <div class="drop-overlay" id="dropOverlay">
              <div>📦 Drop Unlimited Files, Code, Images, or Entire Folders</div>
              <div style="font-size:13px;color:var(--muted);">Folders keep full nested file structure automatically</div>
            </div>
          </main>
        </div>

        <!-- AI Photo / Remix / Video Reel Studio Modal -->
        <div class="modal-backdrop" id="aiStudioModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;">⚡ Sangam AI Photo &amp; Video Studio</h3>
              <button class="btn btn-sm" onclick="closeModal('aiStudioModal')">✕</button>
            </div>
            <div style="display:flex;gap:6px;margin:12px 0;">
              <button class="chip active" id="tabAi0" onclick="switchAiTab(0)">🎨 Generate Photo</button>
              <button class="chip" id="tabAi1" onclick="switchAiTab(1)">🖌️ Remix / Edit Photo</button>
              <button class="chip" id="tabAi2" onclick="switchAiTab(2)">🎬 Multi-Scene Video</button>
            </div>

            <div id="remixUploadBox" style="display:none;margin-bottom:10px;padding:10px;background:var(--elevated);border-radius:12px;border:1px solid var(--border);">
              <label class="field-label" style="margin-top:0;">Source Photo + Live Filters</label>
              <input type="file" accept="image/*" id="remixFileInput" onchange="loadRemixImage(this.files[0])" />
              <div class="grid-2" style="margin-top:8px;">
                <div>
                  <label class="field-label">Filter Preset</label>
                  <select class="input" id="remixFilter">
                    <option value="none">Original Crisp</option>
                    <option value="cyber">Cyber Neon</option>
                    <option value="vivid">Vivid Cartoon Pop</option>
                    <option value="noir">Cinema Noir</option>
                    <option value="golden">Golden Studio</option>
                  </select>
                </div>
                <div>
                  <label class="field-label">Sticker / Badge</label>
                  <select class="input" id="remixSticker">
                    <option value="">None</option>
                    <option value="🚀 SHIPPED!">🚀 SHIPPED!</option>
                    <option value="🔥 VIRAL HIT">🔥 VIRAL HIT</option>
                    <option value="😂 NO BUGS TODAY">😂 NO BUGS TODAY</option>
                    <option value="💎 VIP DEAL">💎 VIP DEAL</option>
                  </select>
                </div>
              </div>
              <label class="field-label">Brightness &amp; Contrast</label>
              <div style="display:flex;gap:10px;">
                <input type="range" id="remixBright" min="70" max="150" value="105" style="flex:1;" />
                <input type="range" id="remixContrast" min="80" max="160" value="112" style="flex:1;" />
              </div>
            </div>

            <label class="field-label">Prompt / Caption</label>
            <textarea class="input" id="aiMediaPrompt" rows="2" placeholder="Describe the photo, meme, or multi-scene video story…"></textarea>
            <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:6px;">
              <button class="chip" onclick="fillAiPrompt('A cat DJ dropping beats at a neon rooftop party')">Cat DJ</button>
              <button class="chip" onclick="fillAiPrompt('Sleepy coffee mug becoming CEO of a tech startup')">Coffee CEO</button>
              <button class="chip" onclick="fillAiPrompt('Developer shipping code at 2AM surrounded by flying pizza')">Ship At 2AM</button>
            </div>

            <div class="grid-2" style="margin-top:8px;">
              <div>
                <label class="field-label">Visual Style</label>
                <select class="input" id="aiStyleSelect">
                  <option value="neon">Cyber Neon</option>
                  <option value="toon">Funny 3D Toon</option>
                  <option value="cinema">Cinematic 4K</option>
                  <option value="emerald">Emerald Matrix</option>
                  <option value="comic">Comic Meme</option>
                </select>
              </div>
              <div>
                <label class="field-label">Aspect Ratio</label>
                <select class="input" id="aiAspectSelect">
                  <option value="1:1">1:1 Square</option>
                  <option value="16:9" selected>16:9 Cinema</option>
                  <option value="9:16">9:16 Vertical Reel</option>
                </select>
              </div>
            </div>

            <div id="videoOptionsBox" style="display:none;margin-top:8px;">
              <div class="grid-2">
                <div>
                  <label class="field-label">Scenes Count</label>
                  <select class="input" id="videoSceneCount">
                    <option value="3" selected>3 Scenes</option>
                    <option value="4">4 Scenes</option>
                    <option value="5">5 Scenes</option>
                    <option value="6">6 Scenes</option>
                  </select>
                </div>
                <div>
                  <label class="field-label">Seconds Per Scene</label>
                  <select class="input" id="videoSceneSpeed">
                    <option value="1.5">1.5s Snappy</option>
                    <option value="2.5" selected>2.5s Classic</option>
                    <option value="3.5">3.5s Cinema</option>
                  </select>
                </div>
              </div>
            </div>

            <canvas id="studioPreviewCanvas" width="640" height="360" style="width:100%;border-radius:14px;border:1px solid var(--border);margin-top:12px;display:none;"></canvas>
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:14px;flex-wrap:wrap;">
              <button class="btn" onclick="runAiStudio(false)">👁️ Preview</button>
              <button class="btn btn-primary" onclick="runAiStudio(true)">✨ Generate &amp; Send to Chat</button>
            </div>
          </div>
        </div>

        <!-- Code Snippet Modal -->
        <div class="modal-backdrop" id="snippetModal">
          <div class="modal-card">
            <h3 style="margin-top:0;">💻 Share Code Snippet</h3>
            <input class="input" id="snipTitle" placeholder="Filename (e.g. AuthSync.ts)" />
            <input class="input" id="snipLang" placeholder="Language (Kotlin, TypeScript, Python…)" style="margin-top:8px;" value="TypeScript" />
            <textarea class="input" id="snipCode" rows="6" placeholder="Paste code…" style="margin-top:8px;font-family:monospace;"></textarea>
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
              <button class="btn" onclick="closeModal('snippetModal')">Cancel</button>
              <button class="btn btn-primary" onclick="submitSnippet()">Post Code</button>
            </div>
          </div>
        </div>

        <!-- Task / Bug Modal -->
        <div class="modal-backdrop" id="taskModal">
          <div class="modal-card">
            <h3 style="margin-top:0;">🐞 Create Sprint Task or Bug</h3>
            <input class="input" id="taskTitle" placeholder="Task / Bug Title" />
            <select class="input" id="taskType" style="margin-top:8px;">
              <option value="TASK">TASK</option><option value="BUG">BUG</option><option value="FEATURE">FEATURE</option>
            </select>
            <textarea class="input" id="taskDesc" rows="3" placeholder="Acceptance notes…" style="margin-top:8px;"></textarea>
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
              <button class="btn" onclick="closeModal('taskModal')">Cancel</button>
              <button class="btn btn-primary" onclick="submitTask()">Create Card</button>
            </div>
          </div>
        </div>

        <!-- Poll Modal -->
        <div class="modal-backdrop" id="pollModal">
          <div class="modal-card">
            <h3 style="margin-top:0;">📊 Create Live Poll</h3>
            <input class="input" id="pollQ" placeholder="Ask a question…" />
            <input class="input" id="pollOpts" placeholder="Options separated by commas (e.g. Ship Today, Ship Friday, Pizza First)" style="margin-top:8px;" />
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
              <button class="btn" onclick="closeModal('pollModal')">Cancel</button>
              <button class="btn btn-primary" onclick="submitPoll()">Launch Poll</button>
            </div>
          </div>
        </div>

        <!-- Business Deal Modal -->
        <div class="modal-backdrop" id="dealModal">
          <div class="modal-card">
            <h3 style="margin-top:0;">🤝 Business Deal Proposal</h3>
            <input class="input" id="dealClient" placeholder="Client / Business Owner Name" />
            <input class="input" id="dealTitle" placeholder="Project / Deal Title" style="margin-top:8px;" />
            <div class="grid-2" style="margin-top:8px;">
              <input class="input" id="dealBudget" type="number" placeholder="Budget USD" value="8500" />
              <input class="input" id="dealWeeks" type="number" placeholder="Timeline Weeks" value="4" />
            </div>
            <textarea class="input" id="dealSummary" rows="3" placeholder="Scope & deliverables summary…" style="margin-top:8px;"></textarea>
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
              <button class="btn" onclick="closeModal('dealModal')">Cancel</button>
              <button class="btn btn-warn" onclick="submitDeal()">Post Deal Card</button>
            </div>
          </div>
        </div>

        <!-- New Room Modal -->
        <div class="modal-backdrop" id="newRoomModal">
          <div class="modal-card">
            <h3 style="margin-top:0;">➕ New Contact, Dev Channel or Deal Room</h3>
            <input class="input" id="roomName" placeholder="Name or #channel-name" />
            <select class="input" id="roomKind" style="margin-top:8px;">
              <option value="DIRECT">Friend / Contact DM</option>
              <option value="DEAL">Business Deal Room</option>
              <option value="DEV">Dev Engineering Channel</option>
              <option value="GROUP">Squad / Family Group</option>
            </select>
            <input class="input" id="roomTopic" placeholder="Topic / Role (optional)" style="margin-top:8px;" />
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
              <button class="btn" onclick="closeModal('newRoomModal')">Cancel</button>
              <button class="btn btn-primary" onclick="submitNewRoom()">Create</button>
            </div>
          </div>
        </div>

        <!-- Sprint Tasks Board Modal -->
        <div class="modal-backdrop" id="sprintModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;">📋 Workspace Tasks &amp; Bugs</h3>
              <button class="btn btn-sm" onclick="closeModal('sprintModal')">✕</button>
            </div>
            <div id="sprintBoardList" style="margin-top:12px;display:flex;flex-direction:column;gap:8px;"></div>
          </div>
        </div>

        <!-- Universal File Vault Modal -->
        <div class="modal-backdrop" id="vaultModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;">📁 Universal File &amp; Folder Vault</h3>
              <button class="btn btn-sm" onclick="closeModal('vaultModal')">✕</button>
            </div>
            <div id="vaultList" style="margin-top:12px;display:flex;flex-direction:column;gap:8px;"></div>
          </div>
        </div>

        <!-- File Preview Modal -->
        <div class="modal-backdrop" id="previewModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;" id="prevTitle">File Preview</h3>
              <button class="btn btn-sm" onclick="closeModal('previewModal')">✕</button>
            </div>
            <div id="prevBody" style="margin-top:12px;"></div>
            <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;" id="prevActions"></div>
          </div>
        </div>

        <!-- Story Viewer Modal -->
        <div class="modal-backdrop" id="storyModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <strong id="storyBadge" style="color:var(--primary);"></strong>
              <button class="btn btn-sm" onclick="closeModal('storyModal')">✕</button>
            </div>
            <h2 id="storyHeadline" style="margin:10px 0 6px;"></h2>
            <p id="storyBodyText" style="color:var(--text-sec);line-height:1.5;"></p>
          </div>
        </div>

        <!-- Web Call Overlay Modal -->
        <div class="modal-backdrop" id="callModal">
          <div class="modal-card" style="text-align:center;">
            <h2 id="callPeerName" style="margin:0;">Calling…</h2>
            <div id="callTimer" style="color:var(--primary);font-family:monospace;font-size:20px;margin:8px 0;">00:00</div>
            <video id="callVideoEl" autoplay muted playsinline style="width:100%;max-height:240px;border-radius:14px;background:#020408;display:none;margin:10px 0;"></video>
            <div style="display:flex;justify-content:center;gap:10px;margin-top:16px;">
              <button class="btn" id="callMuteBtn" onclick="toggleCallMute()">🎙️ Mute</button>
              <button class="btn" id="callCamBtn" onclick="toggleCallCam()">📹 Camera</button>
              <button class="btn btn-danger" onclick="endWebCall()">📞 End Call</button>
            </div>
          </div>
        </div>

        <!-- Settings & Optional Live Gemini Key Modal -->
        <div class="modal-backdrop" id="settingsModal">
          <div class="modal-card">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <h3 style="margin:0;">⚙️ Sangam Web Settings</h3>
              <button class="btn btn-sm" onclick="closeModal('settingsModal')">✕</button>
            </div>
            <label class="field-label">Theme Palette (7 Themes — Deep Dark Default)</label>
            <div id="themeSwatches" style="display:flex;gap:6px;flex-wrap:wrap;"></div>
            <label class="field-label">Sound Chimes</label>
            <button class="btn btn-sm" id="soundToggleBtn" onclick="toggleSound()">🔊 Sound Chimes: ON</button>
            <label class="field-label">Optional Live Gemini API Key (for live browser Cloud AI)</label>
            <input class="input" id="geminiKeyInput" type="password" placeholder="Paste Gemini API key (saved only in local browser)" />
            <div style="display:flex;justify-content:space-between;gap:8px;margin-top:14px;flex-wrap:wrap;">
              <button class="btn btn-danger" onclick="resetWebWorkspace()">Reset Local Data</button>
              <button class="btn btn-primary" onclick="saveSettings()">Save Settings</button>
            </div>
          </div>
        </div>
    """.trimIndent()

    fun buildWebAppScript(workspaceName: String, ownerName: String): String {
        val jsName = workspaceName.replace("\\", "\\\\").replace("'", "\\'").ifBlank { "Sangam" }
        val jsOwner = ownerName.replace("\\", "\\\\").replace("'", "\\'").ifBlank { "Friend" }
        return """
const STORAGE_KEY = 'dharm_web_full_v3';
const GEMINI_KEY_STORAGE = 'dharm_gemini_api_key';
const themes = [
  { id: 'dark', label: 'Midnight Aurora' },
  { id: 'tokyo', label: 'Tokyo OLED' },
  { id: 'velvet', label: 'Velvet Gold' },
  { id: 'solar', label: 'Solar Ember' },
  { id: 'emerald', label: 'Emerald Matrix' },
  { id: 'cosmic', label: 'Cosmic Neon' },
  { id: 'light', label: 'Frost White' }
];
const textures = [
  { id: 'dots', label: 'Dots' },
  { id: 'grid', label: 'Blueprint' },
  { id: 'neural', label: 'Aurora Mesh' },
  { id: 'solid', label: 'Minimal' }
];
const filters = ['All', 'Unread', 'AI', 'Dev', 'Deals', 'Groups', 'Starred'];

const defaultState = {
  theme: 'dark',
  texture: 'dots',
  soundOn: true,
  filter: 'All',
  activeId: 'ai',
  owner: '$jsOwner',
  workspace: '$jsName',
  stories: [
    { id: 's1', author: 'Dharm AI', initials: 'AI', tag: 'STUDIO', title: 'Unlimited AI Photos & Video Reels', body: 'Create memes, product concepts, or multi-scene .webm reels straight inside Dharm Web!' },
    { id: 's2', author: 'Engineering', initials: 'DEV', tag: 'RELEASE', title: 'Universal Folder Drag & Drop', body: 'Drop nested code folders, archives, PDFs, or audio/video directly into any room.' }
  ],
  threads: [
    { id: 'ai', title: 'Dharm AI ✨', sub: 'AI Companion, Photo Remix & Video Studio', kind: 'AI', unread: 0, pinned: true },
    { id: 'hangout', title: 'Friends & Hangout 🎉', sub: 'Everyday chat, memes, voice notes & reels', kind: 'GROUP', unread: 0, pinned: true },
    { id: 'deals', title: '#client-deals', sub: 'Business Owners & Developers Proposals', kind: 'DEAL', unread: 1, pinned: false },
    { id: 'dev', title: '#dev-engineering', sub: 'Code Snippets, Sprint Bugs & Releases', kind: 'DEV', unread: 0, pinned: false }
  ],
  messages: {
    ai: [
      { id: 'm1', mine: false, ai: true, sender: 'Dharm AI', time: '09:00', text: 'Namaste! Welcome to Dharm Web — 100% interactive with unlimited rooms, AI Canvas Photos, Photo Remix, Multi-Scene .webm Video Reels, Drag-and-Drop Folders & Deals. Hit Download index.html anytime!' }
    ],
    hangout: [
      { id: 'm2', mine: false, ai: false, sender: 'Aarav', time: '09:12', text: 'Tap 🎉 Party or drop photos/videos right into chat!', reactions: [{ e: '🔥', n: 2 }] }
    ],
    deals: [
      { id: 'm3', mine: false, ai: false, sender: 'Maya (Founder)', time: '09:30', text: 'Ready to review our Q3 mobile commerce proposal & milestones.', deal: { id: 'DEAL-101', title: 'Omnichannel Mobile + Web Suite', budget: 12000, weeks: 6, client: 'Maya Labs', status: 'PROPOSAL SENT' } }
    ],
    dev: [
      { id: 'm4', mine: false, ai: false, sender: 'Kiran (Lead Dev)', time: '09:40', text: 'Zero-bug deployment checklist locked:', snippet: { title: 'deploy.sh', lang: 'Bash', code: 'npm run build && echo "Shipped with 0 regrets"' }, task: { id: 'TASK-101', title: 'Verify 60fps mobile gesture scroll', type: 'TASK', status: 'IN PROGRESS' } }
    ]
  }
};

let state = loadState();
let replyTarget = null;
let loadedRemixImg = null;
let currentAiTab = 0;
let mediaRecorder = null;
let audioChunks = [];
let isRecording = false;
let activeCallInterval = null;
let activeCallStream = null;
let callMuted = false;
let callCamOn = true;
let inChatSearchOpen = false;
const reelBuffers = {};

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : JSON.parse(JSON.stringify(defaultState));
  } catch (e) {
    return JSON.parse(JSON.stringify(defaultState));
  }
}
function save() {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (e) {}
}

function playChime(freq) {
  if (!state.soundOn) return;
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'sine';
    osc.frequency.value = freq || 660;
    gain.gain.setValueAtTime(0.05, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.14);
    osc.connect(gain); gain.connect(ctx.destination);
    osc.start(); osc.stop(ctx.currentTime + 0.15);
  } catch (e) {}
}

function nowTime() {
  const d = new Date();
  return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
}

function esc(s) {
  return String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function formatRichText(raw) {
  let out = esc(raw);
  out = out.replace(/\*([^\*]+)\*/g, '<strong>$1</strong>');
  out = out.replace(/_([^_]+)_/g, '<em>$1</em>');
  out = out.replace(/~([^~]+)~/g, '<s>$1</s>');
  out = out.replace(/`([^`]+)`/g, '<code style="background:rgba(255,255,255,0.08);padding:1px 5px;border-radius:5px;">$1</code>');
  return out.replace(/\n/g, '<br/>');
}

function cycleTheme() {
  const idx = themes.findIndex(function(t){ return t.id === state.theme; });
  state.theme = themes[(idx + 1) % themes.length].id;
  save(); applyThemeAndTex(); renderSettingsSwatches();
}
function cycleTexture() {
  const idx = textures.findIndex(function(t){ return t.id === state.texture; });
  state.texture = textures[(idx + 1) % textures.length].id;
  save(); applyThemeAndTex();
}
function applyThemeAndTex() {
  document.documentElement.setAttribute('data-theme', state.theme === 'dark' ? '' : state.theme);
  document.documentElement.setAttribute('data-tex', state.texture === 'dots' ? '' : state.texture);
  const tMeta = themes.find(function(t){ return t.id === state.theme; }) || themes[0];
  const xMeta = textures.find(function(t){ return t.id === state.texture; }) || textures[0];
  document.getElementById('themeBtn').textContent = '🎨 ' + tMeta.label;
  document.getElementById('texBtn').textContent = xMeta.label;
}

function renderStories() {
  const bar = document.getElementById('storiesBar');
  bar.innerHTML = '';
  const addBtn = document.createElement('div');
  addBtn.className = 'story-ring';
  addBtn.innerHTML = '<div class="story-circle"><div class="story-inner">+</div></div><span style="font-size:10px;color:var(--muted);">Post</span>';
  addBtn.onclick = function() {
    const title = prompt('Story / Status Headline:');
    if (!title) return;
    const body = prompt('Update details:', 'Live on Sangam Web!') || '';
    state.stories.unshift({ id: 'st_' + Date.now(), author: state.owner, initials: state.owner.slice(0,2).toUpperCase(), tag: 'LIVE', title: title, body: body });
    save(); renderStories(); launchParty(false);
  };
  bar.appendChild(addBtn);
  state.stories.forEach(function(st) {
    const el = document.createElement('div');
    el.className = 'story-ring';
    el.innerHTML = '<div class="story-circle"><div class="story-inner">' + esc(st.initials) + '</div></div><span style="font-size:10px;max-width:54px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + esc(st.author) + '</span>';
    el.onclick = function() {
      document.getElementById('storyBadge').textContent = st.tag + ' • ' + st.author;
      document.getElementById('storyHeadline').textContent = st.title;
      document.getElementById('storyBodyText').textContent = st.body;
      openModal('storyModal');
    };
    bar.appendChild(el);
  });
}

function renderFilters() {
  const row = document.getElementById('filterRow');
  row.innerHTML = '';
  filters.forEach(function(f) {
    const c = document.createElement('button');
    c.className = 'chip' + (state.filter === f ? ' active' : '');
    c.textContent = f;
    c.onclick = function() { state.filter = f; save(); renderFilters(); renderChatList(); };
    row.appendChild(c);
  });
}

function renderChatList() {
  const q = (document.getElementById('searchInput').value || '').toLowerCase();
  const list = document.getElementById('chatList');
  list.innerHTML = '';
  const visible = state.threads.filter(function(t) {
    const msgs = state.messages[t.id] || [];
    const filterOk = state.filter === 'All' ||
      (state.filter === 'Unread' && t.unread > 0) ||
      (state.filter === 'AI' && t.kind === 'AI') ||
      (state.filter === 'Dev' && t.kind === 'DEV') ||
      (state.filter === 'Deals' && t.kind === 'DEAL') ||
      (state.filter === 'Groups' && t.kind === 'GROUP') ||
      (state.filter === 'Starred' && msgs.some(function(m){ return m.starred; }));
    const queryOk = !q || t.title.toLowerCase().indexOf(q) >= 0 || t.sub.toLowerCase().indexOf(q) >= 0 ||
      msgs.some(function(m){ return (m.text || '').toLowerCase().indexOf(q) >= 0; });
    return filterOk && queryOk;
  });
  visible.forEach(function(t) {
    const msgs = state.messages[t.id] || [];
    const last = msgs.length ? msgs[msgs.length - 1] : null;
    const item = document.createElement('div');
    item.className = 'chat-item' + (t.id === state.activeId ? ' active' : '');
    const initials = t.kind === 'AI' ? '✨' : (t.kind === 'DEAL' ? '🤝' : (t.kind === 'DEV' ? '#' : t.title.slice(0,2).toUpperCase()));
    const preview = last ? (last.text || (last.imageDataUrl ? '🎨 AI Photo' : (last.reel ? '🎬 AI Video Reel' : '📎 Attachment'))) : t.sub;
    item.innerHTML = '<div class="avatar">' + esc(initials) + '<span class="dot-online"></span></div>' +
      '<div class="chat-meta"><div class="chat-title-row"><span class="chat-title">' + esc(t.title) + '</span>' +
      (t.unread ? '<span class="unread-badge">' + t.unread + '</span>' : '') +
      '</div><div class="chat-sub">' + esc(preview) + '</div></div>';
    item.onclick = function() {
      state.activeId = t.id;
      t.unread = 0;
      save();
      document.getElementById('sidebar').classList.add('mobile-hidden');
      document.getElementById('main').classList.remove('mobile-hidden');
      renderAll();
    };
    list.appendChild(item);
  });
}

function showMobileChats() {
  document.getElementById('sidebar').classList.remove('mobile-hidden');
  document.getElementById('main').classList.add('mobile-hidden');
}

function renderFeed() {
  const active = state.threads.find(function(t){ return t.id === state.activeId; }) || state.threads[0];
  document.getElementById('activeTitle').textContent = active.title;
  document.getElementById('activeSub').textContent = active.sub;
  document.getElementById('headerAvatar').innerHTML = (active.kind === 'AI' ? '✨' : esc(active.title.slice(0,2).toUpperCase())) + '<span class="dot-online"></span>';

  const q = inChatSearchOpen ? (document.getElementById('inChatSearchInput').value || '').toLowerCase() : '';
  const feed = document.getElementById('feed');
  feed.innerHTML = '';
  const list = (state.messages[active.id] || []).filter(function(m) {
    return !q || (m.text || '').toLowerCase().indexOf(q) >= 0;
  });

  list.forEach(function(m) {
    const wrap = document.createElement('div');
    wrap.className = 'msg-wrap ' + (m.mine ? 'mine' : 'theirs') + (m.ai ? ' ai' : '');
    const bubble = document.createElement('div');
    bubble.className = 'bubble';

    let html = '';
    if (!m.mine && m.sender) html += '<div class="msg-sender">' + esc(m.sender) + '</div>';
    if (m.replyTo) html += '<div class="msg-reply">↩ ' + esc(m.replyTo.sender || 'Message') + ': ' + esc((m.replyTo.text || 'Media').slice(0, 55)) + '</div>';
    if (m.text) html += '<div>' + formatRichText(m.text) + '</div>';

    if (m.imageDataUrl) {
      html += '<img class="img-preview" src="' + m.imageDataUrl + '" onclick="previewMedia(\'' + m.id + '\')" />';
      html += '<div style="display:flex;gap:6px;margin-top:6px;">' +
        '<button class="btn btn-sm" onclick="remixMessageImage(\'' + m.id + '\')">🖌️ Remix AI</button>' +
        '<a class="btn btn-sm btn-primary" download="dharm_photo.png" href="' + m.imageDataUrl + '">⬇️ Save PNG</a></div>';
    }

    if (m.reel) {
      const cid = 'reel_' + m.id;
      html += '<div class="card-box">' +
        '<div style="display:flex;justify-content:space-between;align-items:center;"><strong>🎬 ' + esc(m.reel.title) + '</strong><span class="pill">' + m.reel.scenes.length + ' Scenes</span></div>' +
        '<canvas id="' + cid + '" class="reel-canvas" width="480" height="270"></canvas>' +
        '<div style="display:flex;gap:6px;margin-top:8px;flex-wrap:wrap;" id="btns_' + m.id + '"></div>' +
        '</div>';
    }

    if (m.audioUrl) {
      html += '<div style="margin-top:6px;"><audio controls src="' + m.audioUrl + '" style="max-width:240px;height:36px;"></audio></div>';
    }

    if (m.snippet) {
      html += '<div class="code-card"><div style="display:flex;justify-content:space-between;align-items:center;">' +
        '<span>' + esc(m.snippet.title) + ' (' + esc(m.snippet.lang) + ')</span>' +
        '<button class="btn btn-sm" onclick="copySnippet(\'' + m.id + '\')">Copy</button></div>' +
        '<pre>' + esc(m.snippet.code) + '</pre></div>';
    }

    if (m.task) {
      html += '<div class="card-box" onclick="cycleTask(\'' + m.id + '\')" style="cursor:pointer;">' +
        '<div style="display:flex;justify-content:space-between;"><strong>' + esc(m.task.id) + ' • ' + esc(m.task.type) + '</strong>' +
        '<span class="pill">' + esc(m.task.status) + '</span></div>' +
        '<div style="margin-top:4px;font-weight:600;">' + esc(m.task.title) + '</div>' +
        '<div style="font-size:11px;color:var(--muted);margin-top:2px;">Tap card to advance status</div></div>';
    }

    if (m.deal) {
      html += '<div class="card-box" onclick="cycleDeal(\'' + m.id + '\')" style="cursor:pointer;border-color:var(--warning);">' +
        '<div style="display:flex;justify-content:space-between;"><strong>🤝 ' + esc(m.deal.title) + '</strong>' +
        '<span class="pill">' + esc(m.deal.status) + '</span></div>' +
        '<div style="margin-top:4px;color:var(--warning);font-weight:700;">$' + Number(m.deal.budget).toLocaleString() + ' • ' + m.deal.weeks + ' weeks</div>' +
        '<div style="font-size:11.5px;color:var(--text-sec);">Client: ' + esc(m.deal.client) + ' (tap to advance)</div></div>';
    }

    if (m.poll) {
      const total = m.poll.opts.reduce(function(a, o){ return a + o.votes; }, 0);
      html += '<div class="card-box"><strong>📊 ' + esc(m.poll.q) + '</strong>';
      m.poll.opts.forEach(function(o, idx) {
        const pct = total ? Math.round((o.votes / total) * 100) : 0;
        html += '<div class="poll-opt" onclick="votePoll(\'' + m.id + '\',' + idx + ')">' +
          '<div class="poll-fill" style="width:' + pct + '%;"></div>' +
          '<div style="position:relative;display:flex;justify-content:space-between;font-size:12px;"><span>' + esc(o.label) + '</span><span>' + pct + '% (' + o.votes + ')</span></div></div>';
      });
      html += '</div>';
    }

    if (m.file) {
      html += '<div class="card-box" style="display:flex;justify-content:space-between;align-items:center;gap:8px;">' +
        '<div><strong>📎 ' + esc(m.file.name) + '</strong><div style="font-size:11px;color:var(--muted);">' + esc(m.file.sizeLabel) + (m.file.folder ? ' • Folder Tree' : '') + '</div></div>' +
        '<button class="btn btn-sm btn-primary" onclick="inspectMessageFile(\'' + m.id + '\')">Open</button></div>';
    }

    const rxHtml = (m.reactions || []).map(function(r){ return '<span class="act-pill">' + r.e + ' ' + r.n + '</span>'; }).join('');
    html += '<div class="msg-foot"><span>' + esc(m.time || 'Now') + '</span>' +
      (m.starred ? '<span>⭐</span>' : '') +
      (m.mine ? '<span style="color:var(--secondary);">✓✓</span>' : '') +
      rxHtml + '</div>';

    bubble.innerHTML = html;
    wrap.appendChild(bubble);

    const acts = document.createElement('div');
    acts.className = 'msg-actions';
    acts.innerHTML =
      '<button class="act-pill" onclick="reactMsg(\'' + m.id + '\',\'🔥\')">🔥</button>' +
      '<button class="act-pill" onclick="reactMsg(\'' + m.id + '\',\'😂\')">😂</button>' +
      '<button class="act-pill" onclick="replyToMsg(\'' + m.id + '\')">Reply</button>' +
      '<button class="act-pill" onclick="starMsg(\'' + m.id + '\')">' + (m.starred ? 'Unstar' : 'Star') + '</button>' +
      '<button class="act-pill" onclick="delMsg(\'' + m.id + '\')">Delete</button>';
    wrap.appendChild(acts);
    feed.appendChild(wrap);

    if (m.reel) {
      setTimeout(function() { startInlineReelPlayer(m); }, 30);
    }
  });
  feed.scrollTop = feed.scrollHeight;
}

function renderAll() {
  applyThemeAndTex();
  renderStories();
  renderFilters();
  renderChatList();
  renderFeed();
}

function findMsg(id) {
  const arr = state.messages[state.activeId] || [];
  return arr.find(function(m){ return m.id === id; });
}

function reactMsg(id, emoji) {
  const m = findMsg(id); if (!m) return;
  m.reactions = m.reactions || [];
  const ex = m.reactions.find(function(r){ return r.e === emoji; });
  if (ex) ex.n += 1; else m.reactions.push({ e: emoji, n: 1 });
  save(); renderFeed(); playChime(780);
}
function starMsg(id) { const m = findMsg(id); if (!m) return; m.starred = !m.starred; save(); renderFeed(); }
function delMsg(id) {
  state.messages[state.activeId] = (state.messages[state.activeId] || []).filter(function(m){ return m.id !== id; });
  save(); renderFeed(); renderChatList();
}
function replyToMsg(id) {
  const m = findMsg(id); if (!m) return;
  replyTarget = { id: m.id, sender: m.sender || state.owner, text: m.text || 'Attachment' };
  document.getElementById('replyLabel').textContent = 'Replying to ' + replyTarget.sender + ': ' + replyTarget.text.slice(0, 48);
  document.getElementById('replyBanner').style.display = 'flex';
  document.getElementById('msgInput').focus();
}
function clearComposerContext() {
  replyTarget = null;
  document.getElementById('replyBanner').style.display = 'none';
}
function copySnippet(id) {
  const m = findMsg(id);
  if (m && m.snippet) navigator.clipboard && navigator.clipboard.writeText(m.snippet.code);
  playChime(880);
}
function cycleTask(id) {
  const m = findMsg(id); if (!m || !m.task) return;
  const order = ['TODO', 'IN PROGRESS', 'DONE'];
  m.task.status = order[(order.indexOf(m.task.status) + 1) % order.length];
  if (m.task.status === 'DONE') launchParty(false);
  save(); renderFeed();
}
function cycleDeal(id) {
  const m = findMsg(id); if (!m || !m.deal) return;
  const order = ['PROPOSAL SENT', 'NEGOTIATION', 'APPROVED', 'LIVE'];
  m.deal.status = order[(order.indexOf(m.deal.status) + 1) % order.length];
  if (m.deal.status === 'APPROVED') launchParty(true);
  save(); renderFeed();
}
function votePoll(id, idx) {
  const m = findMsg(id); if (!m || !m.poll) return;
  m.poll.opts[idx].votes += 1;
  save(); renderFeed(); playChime(700);
}

async function sendMsg() {
  const inp = document.getElementById('msgInput');
  const txt = inp.value.trim();
  if (!txt) return;
  inp.value = '';
  const chatId = state.activeId;
  pushMessage(chatId, { mine: true, sender: state.owner, text: txt, replyTo: replyTarget });
  clearComposerContext();
  playChime(620);

  if (txt.indexOf('🎉') >= 0 || txt.indexOf('/party') >= 0) launchParty(true);
  if (txt.indexOf('/photo') === 0) { openAiStudio(0); return; }
  if (txt.indexOf('/video') === 0) { openAiStudio(2); return; }

  const active = state.threads.find(function(t){ return t.id === chatId; });
  if ((active && active.kind === 'AI') || txt.toLowerCase().indexOf('@dharm') >= 0) {
    await respondWithDharmAi(chatId, txt.replace(/@dharm/ig, '').trim() || txt);
  }
}

function pushMessage(chatId, obj) {
  state.messages[chatId] = state.messages[chatId] || [];
  const full = Object.assign({ id: 'msg_' + Date.now() + '_' + Math.floor(Math.random()*999), time: nowTime() }, obj);
  state.messages[chatId].push(full);
  save(); renderChatList();
  if (chatId === state.activeId) renderFeed();
  return full;
}

async function respondWithDharmAi(chatId, prompt) {
  const apiKey = localStorage.getItem(GEMINI_KEY_STORAGE) || '';
  if (apiKey) {
    try {
      const pending = pushMessage(chatId, { mine: false, ai: true, sender: 'Dharm AI (Live Gemini)', text: 'Thinking… ✨' });
      const res = await fetch('https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=' + encodeURIComponent(apiKey), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ contents: [{ parts: [{ text: 'You are Sangam AI: witty, funny, practical for friends, devs & business owners. Prompt: ' + prompt }] }] })
      });
      const data = await res.json();
      const reply = data && data.candidates && data.candidates[0] && data.candidates[0].content && data.candidates[0].content.parts
        ? data.candidates[0].content.parts.map(function(p){ return p.text || ''; }).join('\n')
        : null;
      if (reply) {
        pending.text = reply;
        save(); renderFeed(); playChime(840);
        return;
      }
    } catch (e) {}
  }
  const jokes = [
    'On it! Here is a clean, bug-resistant game plan for "' + prompt.slice(0, 60) + '": 1) Keep scope razor sharp, 2) Test early, 3) Never push right before dinner. Want an AI Photo or Video Reel of it? Hit 🎨 AI Photo or 🎬 AI Video above!',
    'Sangam AI unlocked: "' + prompt.slice(0, 60) + '" sounds legendary. Pro tip: paste your Gemini API key in ⚙️ Settings anytime for live cloud streaming, or launch the Canvas AI Photo/Video Studio right now with zero limits!'
  ];
  pushMessage(chatId, { mine: false, ai: true, sender: 'Sangam AI', text: jokes[Math.floor(Math.random() * jokes.length)] });
  playChime(820);
}

function summarizeChatAi() {
  const msgs = (state.messages[state.activeId] || []).slice(-12);
  const count = msgs.length;
  const deals = msgs.filter(function(m){ return m.deal; }).length;
  const tasks = msgs.filter(function(m){ return m.task; }).length;
  pushMessage(state.activeId, {
    mine: false, ai: true, sender: 'Sangam AI Summary',
    text: '✨ *Quick Room Summary:* ' + count + ' recent messages, ' + deals + ' deal card(s), ' + tasks + ' sprint ticket(s). Vibe check: shipping fast without breaking coffee machines.'
  });
}

function aiJokePrompt() {
  const quips = [
    'Why do developers and business owners actually get along? Both stare at dashboards at 2 AM hoping red numbers turn green. ☕😂',
    'AI Photo tip: tell Sangam AI "cat CEO rejecting scope creep" and generate a 16:9 cinema poster in 1 click!',
    'Rule #1 of Friday deployments: if it compiles and tests pass, grab snacks and declare victory. 🚀'
  ];
  pushMessage(state.activeId, { mine: false, ai: true, sender: 'Dharm AI', text: quips[Math.floor(Math.random() * quips.length)] });
  launchParty(false);
}

// --- Canvas AI Photo, Remix & Multi-Scene Video Reel Engine ---
function openAiStudio(tab) {
  openModal('aiStudioModal');
  switchAiTab(tab || 0);
}
function switchAiTab(tab) {
  currentAiTab = tab;
  document.getElementById('tabAi0').classList.toggle('active', tab === 0);
  document.getElementById('tabAi1').classList.toggle('active', tab === 1);
  document.getElementById('tabAi2').classList.toggle('active', tab === 2);
  document.getElementById('remixUploadBox').style.display = tab === 1 ? 'block' : 'none';
  document.getElementById('videoOptionsBox').style.display = tab === 2 ? 'block' : 'none';
}
function fillAiPrompt(txt) { document.getElementById('aiMediaPrompt').value = txt; }

function loadRemixImage(file) {
  if (!file) return;
  const reader = new FileReader();
  reader.onload = function(ev) {
    const img = new Image();
    img.onload = function() { loadedRemixImg = img; runAiStudio(false); };
    img.src = ev.target.result;
  };
  reader.readAsDataURL(file);
}
function remixMessageImage(msgId) {
  const m = findMsg(msgId);
  if (!m || !m.imageDataUrl) return;
  const img = new Image();
  img.onload = function() {
    loadedRemixImg = img;
    openAiStudio(1);
    runAiStudio(false);
  };
  img.src = m.imageDataUrl;
}

function getDims(aspect) {
  if (aspect === '1:1') return { w: 512, h: 512 };
  if (aspect === '9:16') return { w: 360, h: 640 };
  return { w: 640, h: 360 };
}

function renderArtFrame(ctx, w, h, prompt, style, sceneIdx, totalScenes, remixImg) {
  const palettes = {
    neon: ['#050814', '#00FFE0', '#FF2E93', '#38BDF8'],
    toon: ['#130B2E', '#00F5A0', '#FBBF24', '#F472B6'],
    cinema: ['#0A0D14', '#F59E0B', '#38BDF8', '#E2E8F0'],
    emerald: ['#030D08', '#00FFA3', '#2DD4BF', '#A3E635'],
    comic: ['#1A0B12', '#FFBE0B', '#FB5607', '#00F5D4']
  };
  const pal = palettes[style] || palettes.neon;
  ctx.save();
  ctx.clearRect(0, 0, w, h);

  const grad = ctx.createLinearGradient(0, 0, w, h);
  grad.addColorStop(0, pal[0]);
  grad.addColorStop(0.55, '#0F1A2E');
  grad.addColorStop(1, pal[0]);
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, w, h);

  if (remixImg) {
    const fPreset = document.getElementById('remixFilter').value;
    const br = document.getElementById('remixBright').value;
    const ct = document.getElementById('remixContrast').value;
    let fStr = 'brightness(' + br + '%) contrast(' + ct + '%)';
    if (fPreset === 'noir') fStr += ' grayscale(100%)';
    if (fPreset === 'cyber') fStr += ' saturate(185%) hue-rotate(15deg)';
    if (fPreset === 'vivid') fStr += ' saturate(210%)';
    if (fPreset === 'golden') fStr += ' sepia(45%) saturate(160%)';
    ctx.filter = fStr;
    const scale = Math.max(w / remixImg.width, h / remixImg.height);
    const dw = remixImg.width * scale, dh = remixImg.height * scale;
    ctx.drawImage(remixImg, (w - dw) / 2, (h - dh) / 2, dw, dh);
    ctx.filter = 'none';
  } else {
    for (let i = 0; i < 6; i++) {
      ctx.beginPath();
      const cx = ((i * 137 + sceneIdx * 97) % w);
      const cy = ((i * 89 + sceneIdx * 61) % h);
      const r = 40 + ((i + sceneIdx) % 4) * 38;
      const g2 = ctx.createRadialGradient(cx, cy, 4, cx, cy, r);
      g2.addColorStop(0, pal[(i % 3) + 1]);
      g2.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.globalAlpha = 0.35;
      ctx.fillStyle = g2;
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.globalAlpha = 0.16;
    ctx.strokeStyle = pal[1];
    ctx.lineWidth = 1;
    for (let gx = 0; gx < w; gx += 32) { ctx.beginPath(); ctx.moveTo(gx, 0); ctx.lineTo(gx, h); ctx.stroke(); }
    for (let gy = 0; gy < h; gy += 32) { ctx.beginPath(); ctx.moveTo(0, gy); ctx.lineTo(w, gy); ctx.stroke(); }
    ctx.globalAlpha = 1;

    // Stylized centerpiece emblem
    const icons = ['🚀', '🎨', '⚡', '😎', '🎬', '🔥'];
    ctx.font = Math.round(h * 0.28) + 'px sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(icons[(sceneIdx + prompt.length) % icons.length], w / 2, h * 0.42);
  }

  // Bottom caption banner
  ctx.fillStyle = 'rgba(5, 8, 16, 0.72)';
  ctx.fillRect(14, h - 76, w - 28, 62);
  ctx.strokeStyle = pal[1];
  ctx.lineWidth = 1.5;
  ctx.strokeRect(14, h - 76, w - 28, 62);
  ctx.fillStyle = '#F8FAFC';
  ctx.font = 'bold 16px system-ui, sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  const sceneTag = totalScenes > 1 ? ('[Scene ' + (sceneIdx + 1) + '/' + totalScenes + '] ') : '';
  ctx.fillText((sceneTag + (prompt || 'Dharm Studio Creation')).slice(0, 48), w / 2, h - 45);

  const sticker = document.getElementById('remixSticker') ? document.getElementById('remixSticker').value : '';
  if (remixImg && sticker) {
    ctx.fillStyle = pal[2];
    ctx.font = '900 18px system-ui, sans-serif';
    ctx.fillText(sticker, w / 2, 34);
  }
  ctx.restore();
}

function runAiStudio(sendToChat) {
  const prompt = (document.getElementById('aiMediaPrompt').value || '').trim() || 'Dharm Cyber Creator Art';
  const style = document.getElementById('aiStyleSelect').value;
  const aspect = document.getElementById('aiAspectSelect').value;
  const dims = getDims(aspect);
  const canvas = document.getElementById('studioPreviewCanvas');
  canvas.width = dims.w; canvas.height = dims.h;
  canvas.style.display = 'block';
  const ctx = canvas.getContext('2d');

  if (currentAiTab === 2) {
    const count = parseInt(document.getElementById('videoSceneCount').value || '3', 10);
    const speed = parseFloat(document.getElementById('videoSceneSpeed').value || '2.5');
    const scenes = [];
    for (let i = 0; i < count; i++) {
      const c = document.createElement('canvas');
      c.width = 480; c.height = 270;
      const scPrompt = i === 0 ? prompt : (i === count - 1 ? 'Finale: ' + prompt + '!' : 'Twist #' + i + ': ' + prompt);
      renderArtFrame(c.getContext('2d'), 480, 270, scPrompt, style, i, count, null);
      scenes.push({ caption: scPrompt, dataUrl: c.toDataURL('image/png') });
    }
    renderArtFrame(ctx, dims.w, dims.h, scenes[0].caption, style, 0, count, null);
    if (sendToChat) {
      pushMessage(state.activeId, {
        mine: false, ai: true, sender: 'Dharm AI Director',
        text: '🎬 *' + count + '-Scene Video Reel:* ' + prompt,
        reel: { title: prompt.slice(0, 36), speed: speed, scenes: scenes }
      });
      closeModal('aiStudioModal');
      launchParty(true);
    }
  } else {
    const refImg = currentAiTab === 1 ? loadedRemixImg : null;
    renderArtFrame(ctx, dims.w, dims.h, prompt, style, 0, 1, refImg);
    if (sendToChat) {
      const dataUrl = canvas.toDataURL('image/png');
      pushMessage(state.activeId, {
        mine: false, ai: true, sender: 'Dharm AI Studio',
        text: (refImg ? '🖌️ *AI Photo Remix:* ' : '🎨 *AI Photo:* ') + prompt,
        imageDataUrl: dataUrl
      });
      closeModal('aiStudioModal');
      launchParty(true);
    }
  }
}

function startInlineReelPlayer(m) {
  const canvas = document.getElementById('reel_' + m.id);
  const btnWrap = document.getElementById('btns_' + m.id);
  if (!canvas || !m.reel || !m.reel.scenes.length) return;
  const imgs = m.reel.scenes.map(function(s) {
    const im = new Image(); im.src = s.dataUrl; return im;
  });
  let idx = 0;
  function drawScene(i) {
    idx = i % imgs.length;
    const ctx = canvas.getContext('2d');
    const im = imgs[idx];
    if (im.complete) ctx.drawImage(im, 0, 0, canvas.width, canvas.height);
    else im.onload = function(){ ctx.drawImage(im, 0, 0, canvas.width, canvas.height); };
  }
  drawScene(0);
  if (reelBuffers[m.id]) clearInterval(reelBuffers[m.id]);
  reelBuffers[m.id] = setInterval(function() {
    if (!document.getElementById('reel_' + m.id)) { clearInterval(reelBuffers[m.id]); return; }
    drawScene(idx + 1);
  }, (m.reel.speed || 2.5) * 1000);

  if (btnWrap) {
    btnWrap.innerHTML = '';
    m.reel.scenes.forEach(function(_, i) {
      const b = document.createElement('button');
      b.className = 'btn btn-sm';
      b.textContent = 'Scene ' + (i + 1);
      b.onclick = function() { drawScene(i); };
      btnWrap.appendChild(b);
    });
    const recBtn = document.createElement('button');
    recBtn.className = 'btn btn-sm btn-primary';
    recBtn.textContent = '⬇️ Record .webm Video';
    recBtn.onclick = function() { exportReelWebm(canvas, imgs, m.reel.title || 'dharm_reel', recBtn); };
    btnWrap.appendChild(recBtn);
  }
}

function exportReelWebm(canvas, imgs, title, btnEl) {
  if (!canvas.captureStream || typeof MediaRecorder === 'undefined') {
    alert('Your browser does not support Canvas MediaRecorder video export.');
    return;
  }
  btnEl.textContent = '⏳ Rendering…';
  const stream = canvas.captureStream(24);
  const recorder = new MediaRecorder(stream, { mimeType: MediaRecorder.isTypeSupported('video/webm;codecs=vp9') ? 'video/webm;codecs=vp9' : 'video/webm' });
  const chunks = [];
  recorder.ondataavailable = function(e) { if (e.data && e.data.size > 0) chunks.push(e.data); };
  recorder.onstop = function() {
    const blob = new Blob(chunks, { type: 'video/webm' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = (title.replace(/[^a-z0-9]/ig, '_') || 'dharm_reel') + '.webm';
    a.click();
    btnEl.textContent = '⬇️ Record .webm Video';
    launchParty(true);
  };
  recorder.start();
  let frame = 0;
  const ctx = canvas.getContext('2d');
  const totalFrames = imgs.length * 36;
  const timer = setInterval(function() {
    const scIdx = Math.min(imgs.length - 1, Math.floor(frame / 36));
    const prog = (frame % 36) / 36;
    const im = imgs[scIdx];
    ctx.save();
    const zoom = 1 + prog * 0.08;
    const zw = canvas.width * zoom, zh = canvas.height * zoom;
    ctx.drawImage(im, (canvas.width - zw) / 2, (canvas.height - zh) / 2, zw, zh);
    ctx.restore();
    frame++;
    if (frame >= totalFrames) {
      clearInterval(timer);
      recorder.stop();
    }
  }, 42);
}

// --- Voice Note Recording ---
async function toggleVoiceRecord() {
  const btn = document.getElementById('micBtn');
  if (!isRecording) {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      audioChunks = [];
      mediaRecorder = new MediaRecorder(stream);
      mediaRecorder.ondataavailable = function(e){ if (e.data.size > 0) audioChunks.push(e.data); };
      mediaRecorder.onstop = function() {
        stream.getTracks().forEach(function(t){ t.stop(); });
        const blob = new Blob(audioChunks, { type: 'audio/webm' });
        const reader = new FileReader();
        reader.onload = function(ev) {
          pushMessage(state.activeId, { mine: true, sender: state.owner, text: '🎙️ Voice Note', audioUrl: ev.target.result });
        };
        reader.readAsDataURL(blob);
      };
      mediaRecorder.start();
      isRecording = true;
      btn.classList.add('btn-danger');
      btn.textContent = '⏹️ Stop';
    } catch (e) {
      alert('Microphone permission unavailable in this browser context.');
    }
  } else {
    isRecording = false;
    btn.classList.remove('btn-danger');
    btn.textContent = '🎙️';
    if (mediaRecorder) mediaRecorder.stop();
  }
}

// --- Audio & Video Calling ---
async function startCall(isVideo) {
  const active = state.threads.find(function(t){ return t.id === state.activeId; });
  document.getElementById('callPeerName').textContent = (isVideo ? '📹 Video Call: ' : '📞 Voice Call: ') + (active ? active.title : 'Peer');
  document.getElementById('callTimer').textContent = '00:00';
  callMuted = false; callCamOn = isVideo;
  const videoEl = document.getElementById('callVideoEl');
  videoEl.style.display = isVideo ? 'block' : 'none';
  openModal('callModal');
  if (isVideo && navigator.mediaDevices && navigator.mediaDevices.getUserMedia) {
    try {
      activeCallStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
      videoEl.srcObject = activeCallStream;
    } catch (e) {}
  }
  let sec = 0;
  clearInterval(activeCallInterval);
  activeCallInterval = setInterval(function() {
    sec++;
    document.getElementById('callTimer').textContent = String(Math.floor(sec/60)).padStart(2,'0') + ':' + String(sec%60).padStart(2,'0');
  }, 1000);
}
function toggleCallMute() {
  callMuted = !callMuted;
  document.getElementById('callMuteBtn').textContent = callMuted ? '🔇 Unmute' : '🎙️ Mute';
}
function toggleCallCam() {
  callCamOn = !callCamOn;
  document.getElementById('callVideoEl').style.display = callCamOn ? 'block' : 'none';
}
function endWebCall() {
  clearInterval(activeCallInterval);
  const dur = document.getElementById('callTimer').textContent;
  if (activeCallStream) { activeCallStream.getTracks().forEach(function(t){ t.stop(); }); activeCallStream = null; }
  closeModal('callModal');
  pushMessage(state.activeId, { mine: true, sender: state.owner, text: '📞 Call ended • Duration ' + dur });
}

// --- Universal Drag & Drop + Folder Traversal (webkitGetAsEntry) ---
const mainEl = document.getElementById('main');
const dropEl = document.getElementById('dropOverlay');
mainEl.addEventListener('dragover', function(e){ e.preventDefault(); dropEl.style.display = 'flex'; });
mainEl.addEventListener('dragleave', function(){ dropEl.style.display = 'none'; });
mainEl.addEventListener('drop', function(e) {
  e.preventDefault(); dropEl.style.display = 'none';
  const dt = e.dataTransfer;
  if (dt && dt.items && dt.items.length && dt.items[0].webkitGetAsEntry) {
    for (let i = 0; i < dt.items.length; i++) {
      const entry = dt.items[i].webkitGetAsEntry();
      if (entry) ingestEntry(entry);
    }
  } else if (dt && dt.files) {
    handleFileList(dt.files);
  }
});

function ingestEntry(entry) {
  if (entry.isFile) {
    entry.file(function(f){ readAndAttachFile(f, entry.fullPath || f.name); });
  } else if (entry.isDirectory) {
    const reader = entry.createReader();
    const collected = [];
    reader.readEntries(function(entries) {
      entries.forEach(function(sub){ collected.push(sub.name + (sub.isDirectory ? '/' : '')); });
      pushMessage(state.activeId, {
        mine: true, sender: state.owner, text: '📂 Shared Folder: ' + entry.name,
        file: { name: entry.name, sizeLabel: entries.length + ' items', folder: true, textContent: 'Folder Tree (' + entry.name + '):\n' + collected.join('\n') }
      });
    });
  }
}

function handleFileList(files) {
  Array.from(files).forEach(function(f){ readAndAttachFile(f, f.webkitRelativePath || f.name); });
}

function readAndAttachFile(file, displayName) {
  const sizeLabel = file.size < 1024 ? (file.size + ' B') : (Math.max(1, Math.round(file.size / 1024)) + ' KB');
  const reader = new FileReader();
  const isImage = (file.type || '').indexOf('image/') === 0;
  const isText = (file.type || '').indexOf('text/') === 0 || /\.(js|ts|tsx|kt|java|py|json|md|csv|html|css|xml|yaml|yml|sql|sh|log|txt)$/i.test(file.name);
  if (isImage) {
    reader.onload = function(ev) {
      pushMessage(state.activeId, { mine: true, sender: state.owner, text: '🖼️ ' + displayName, imageDataUrl: ev.target.result });
    };
    reader.readAsDataURL(file);
  } else if (isText && file.size < 250000) {
    reader.onload = function(ev) {
      pushMessage(state.activeId, {
        mine: true, sender: state.owner, text: '📎 ' + displayName,
        file: { name: displayName, sizeLabel: sizeLabel, textContent: ev.target.result }
      });
    };
    reader.readAsText(file);
  } else {
    reader.onload = function(ev) {
      pushMessage(state.activeId, {
        mine: true, sender: state.owner, text: '📎 ' + displayName,
        file: { name: displayName, sizeLabel: sizeLabel, dataUrl: ev.target.result, mime: file.type || 'application/octet-stream' }
      });
    };
    reader.readAsDataURL(file);
  }
}

function previewMedia(id) {
  const m = findMsg(id); if (!m) return;
  document.getElementById('prevTitle').textContent = 'Image Preview';
  document.getElementById('prevBody').innerHTML = '<img src="' + m.imageDataUrl + '" style="max-width:100%;border-radius:12px;" />';
  document.getElementById('prevActions').innerHTML = '<a class="btn btn-primary" download="dharm_image.png" href="' + m.imageDataUrl + '">⬇️ Download</a>';
  openModal('previewModal');
}

function inspectMessageFile(id) {
  const m = findMsg(id); if (!m || !m.file) return;
  document.getElementById('prevTitle').textContent = m.file.name;
  const body = document.getElementById('prevBody');
  const acts = document.getElementById('prevActions');
  if (m.file.textContent != null) {
    body.innerHTML = '<pre class="code-card" style="max-height:360px;overflow:auto;">' + esc(m.file.textContent) + '</pre>';
    const blobUrl = URL.createObjectURL(new Blob([m.file.textContent], { type: 'text/plain' }));
    acts.innerHTML = '<a class="btn btn-primary" download="' + esc(m.file.name) + '" href="' + blobUrl + '">⬇️ Download</a>';
  } else if (m.file.dataUrl) {
    body.innerHTML = '<p style="color:var(--text-sec);">File Size: ' + esc(m.file.sizeLabel) + '</p>';
    acts.innerHTML = '<a class="btn btn-primary" download="' + esc(m.file.name) + '" href="' + m.file.dataUrl + '">⬇️ Download</a>';
  }
  openModal('previewModal');
}

// --- Modal Submissions ---
function openModal(id) {
  if (id === 'sprintModal') renderSprintBoard();
  if (id === 'vaultModal') renderVaultList();
  if (id === 'settingsModal') renderSettingsSwatches();
  document.getElementById(id).classList.add('open');
}
function closeModal(id) { document.getElementById(id).classList.remove('open'); }
function openNewRoomModal() { openModal('newRoomModal'); }

function submitSnippet() {
  const code = document.getElementById('snipCode').value.trim(); if (!code) return;
  pushMessage(state.activeId, { mine: true, sender: state.owner, snippet: { title: document.getElementById('snipTitle').value || 'snippet.ts', lang: document.getElementById('snipLang').value || 'Code', code: code } });
  document.getElementById('snipCode').value = ''; closeModal('snippetModal');
}
function submitTask() {
  const title = document.getElementById('taskTitle').value.trim(); if (!title) return;
  pushMessage(state.activeId, { mine: true, sender: state.owner, task: { id: 'T-' + Math.floor(100 + Math.random()*900), title: title, type: document.getElementById('taskType').value, status: 'TODO' } });
  document.getElementById('taskTitle').value = ''; closeModal('taskModal');
}
function submitPoll() {
  const q = document.getElementById('pollQ').value.trim();
  const opts = document.getElementById('pollOpts').value.split(',').map(function(s){ return s.trim(); }).filter(Boolean);
  if (!q || opts.length < 2) return;
  pushMessage(state.activeId, { mine: true, sender: state.owner, poll: { q: q, opts: opts.map(function(l){ return { label: l, votes: 0 }; }) } });
  document.getElementById('pollQ').value = ''; document.getElementById('pollOpts').value = ''; closeModal('pollModal');
}
function submitDeal() {
  const title = document.getElementById('dealTitle').value.trim(); if (!title) return;
  pushMessage(state.activeId, {
    mine: true, sender: state.owner,
    deal: {
      id: 'DEAL-' + Math.floor(100 + Math.random()*899),
      title: title, client: document.getElementById('dealClient').value || 'Client',
      budget: document.getElementById('dealBudget').value || 5000,
      weeks: document.getElementById('dealWeeks').value || 4,
      status: 'PROPOSAL SENT'
    }
  });
  launchParty(true); closeModal('dealModal');
}
function submitNewRoom() {
  const name = document.getElementById('roomName').value.trim(); if (!name) return;
  const kind = document.getElementById('roomKind').value;
  const topic = document.getElementById('roomTopic').value.trim() || 'Unlimited Sangam Room';
  const id = 'ch_' + Date.now();
  state.threads.unshift({ id: id, title: name, sub: topic, kind: kind, unread: 0 });
  state.messages[id] = [{ id: 'm_' + Date.now(), mine: false, sender: 'Sangam', time: nowTime(), text: 'Welcome to ' + name + '!' }];
  state.activeId = id; save(); closeModal('newRoomModal'); renderAll();
}

function renderSprintBoard() {
  const box = document.getElementById('sprintBoardList');
  box.innerHTML = '';
  const all = [];
  Object.keys(state.messages).forEach(function(cid) {
    (state.messages[cid] || []).forEach(function(m){ if (m.task) all.push(m.task); });
  });
  if (!all.length) { box.innerHTML = '<div style="color:var(--muted);">No tasks yet — create one from any chat!</div>'; return; }
  all.forEach(function(t) {
    box.innerHTML += '<div class="card-box"><strong>' + esc(t.id) + ' • ' + esc(t.type) + '</strong> <span class="pill">' + esc(t.status) + '</span><div style="margin-top:4px;">' + esc(t.title) + '</div></div>';
  });
}

function renderVaultList() {
  const box = document.getElementById('vaultList');
  box.innerHTML = '';
  let count = 0;
  Object.keys(state.messages).forEach(function(cid) {
    (state.messages[cid] || []).forEach(function(m) {
      if (m.file || m.imageDataUrl) {
        count++;
        const label = m.file ? m.file.name : 'AI Studio Photo';
        box.innerHTML += '<div class="card-box"><strong>' + esc(label) + '</strong> <span style="color:var(--muted);font-size:11px;">' + esc(m.time || '') + '</span></div>';
      }
    });
  });
  if (!count) box.innerHTML = '<div style="color:var(--muted);">Drop files or generate AI media to populate the Vault.</div>';
}

function renderSettingsSwatches() {
  const wrap = document.getElementById('themeSwatches');
  wrap.innerHTML = '';
  themes.forEach(function(t) {
    const b = document.createElement('button');
    b.className = 'chip' + (state.theme === t.id ? ' active' : '');
    b.textContent = t.label;
    b.onclick = function(){ state.theme = t.id; save(); applyThemeAndTex(); renderSettingsSwatches(); };
    wrap.appendChild(b);
  });
  document.getElementById('geminiKeyInput').value = localStorage.getItem(GEMINI_KEY_STORAGE) || '';
  document.getElementById('soundToggleBtn').textContent = state.soundOn ? '🔊 Sound Chimes: ON' : '🔇 Sound Chimes: OFF';
}
function toggleSound() { state.soundOn = !state.soundOn; save(); renderSettingsSwatches(); }
function saveSettings() {
  const key = document.getElementById('geminiKeyInput').value.trim();
  if (key) localStorage.setItem(GEMINI_KEY_STORAGE, key); else localStorage.removeItem(GEMINI_KEY_STORAGE);
  save(); closeModal('settingsModal'); launchParty(false);
}
function resetWebWorkspace() {
  localStorage.removeItem(STORAGE_KEY);
  state = JSON.parse(JSON.stringify(defaultState));
  save(); closeModal('settingsModal'); renderAll();
}
function toggleSearchInChat() {
  inChatSearchOpen = !inChatSearchOpen;
  document.getElementById('inChatSearchBar').style.display = inChatSearchOpen ? 'block' : 'none';
  if (inChatSearchOpen) document.getElementById('inChatSearchInput').focus();
  renderFeed();
}

// --- Installable PWA / Direct Download of Self-Contained index.html App ---
let deferredInstallPrompt = null;
window.addEventListener('beforeinstallprompt', function(e) {
  e.preventDefault();
  deferredInstallPrompt = e;
});
async function downloadApp() {
  if (deferredInstallPrompt) {
    try {
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      launchParty(true);
      return;
    } catch (err) {}
  }
  downloadWebAppHtml();
}
function downloadWebAppHtml() {
  const html = '<!DOCTYPE html>\n' + document.documentElement.outerHTML;
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'index.html';
  a.click();
  setTimeout(function(){ URL.revokeObjectURL(url); }, 2000);
  launchParty(false);
}
function exportBackupJson() {
  const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'dharm-workspace-backup.json';
  a.click();
  setTimeout(function(){ URL.revokeObjectURL(url); }, 2000);
}

// --- 60fps Confetti & Emoji Burst Cannon ---
let particles = [];
function launchParty(intense) {
  const c = document.getElementById('confetti');
  c.width = window.innerWidth; c.height = window.innerHeight;
  const emojis = ['🎉', '⚡', '✨', '😂', '🚀', '🔥', '💎'];
  const count = intense ? 42 : 20;
  for (let i = 0; i < count; i++) {
    particles.push({
      x: c.width * (0.15 + Math.random() * 0.7),
      y: c.height * 0.85,
      vx: (Math.random() - 0.5) * 12,
      vy: -(Math.random() * 12 + 6),
      e: emojis[i % emojis.length],
      life: 1
    });
  }
  playChime(intense ? 920 : 720);
  requestAnimationFrame(stepConfetti);
}
function stepConfetti() {
  const c = document.getElementById('confetti');
  const ctx = c.getContext('2d');
  ctx.clearRect(0, 0, c.width, c.height);
  particles = particles.filter(function(p){ return p.life > 0; });
  particles.forEach(function(p) {
    p.x += p.vx; p.y += p.vy; p.vy += 0.34; p.life -= 0.015;
    ctx.globalAlpha = Math.max(0, p.life);
    ctx.font = '22px sans-serif';
    ctx.fillText(p.e, p.x, p.y);
  });
  if (particles.length) requestAnimationFrame(stepConfetti);
}

document.addEventListener('keydown', function(e) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault();
    document.getElementById('searchInput').focus();
  }
});

renderAll();
        """.trimIndent()
    }
}
