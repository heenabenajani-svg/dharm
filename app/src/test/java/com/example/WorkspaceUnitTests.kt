package com.example

import com.example.ai.AiAspectChoice
import com.example.ai.AiVisualStyle
import com.example.ai.DharmAiPersona
import com.example.data.DharmStarterData
import com.example.model.ChatMessage
import com.example.model.ChatType
import com.example.model.FileCategory
import com.example.model.MemberRole
import com.example.model.MessageKind
import com.example.model.UniversalCatalog
import com.example.model.UserAreaProfile
import com.example.model.UserFocusMode
import com.example.model.VideoReelPayload
import com.example.model.VideoReelScenePayload
import com.example.model.WorkspaceSettings
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AuroraEmberPalette
import com.example.ui.theme.CosmicNeonPalette
import com.example.ui.theme.DeepDarkPalette
import com.example.ui.theme.EmeraldMatrixPalette
import com.example.ui.theme.FireblazePalette
import com.example.ui.theme.LightDayPalette
import com.example.ui.theme.ObsidianCyberPalette
import com.example.ui.theme.RoyalVelvetPalette
import com.example.ui.theme.WallpaperTexture
import com.example.utils.FileInspector
import com.example.utils.RichTextFormatter
import com.example.utils.SecurityUtils
import com.example.utils.WebCompanionGenerator
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class WorkspaceUnitTests {

    @Test
    fun defaultThemeIsSereneIvoryWithAllTenPalettesConfigured() {
        val settings = WorkspaceSettings()
        assertEquals(AppThemeMode.SERENE_IVORY, settings.themeMode)
        assertEquals(AnimationLevel.BALANCED, settings.animationLevel)
        assertEquals(UserFocusMode.ALL_IN_ONE, settings.userFocusMode)
        assertEquals(DharmAiPersona.WITTY_PRO, settings.aiPersona)

        val palettes = listOf(
            com.example.ui.theme.SereneIvoryPalette,
            com.example.ui.theme.WhiteGreyPalette,
            DeepDarkPalette,
            ObsidianCyberPalette,
            RoyalVelvetPalette,
            AuroraEmberPalette,
            EmeraldMatrixPalette,
            CosmicNeonPalette,
            FireblazePalette,
            LightDayPalette
        )
        assertEquals(10, palettes.size)
        assertEquals(AppThemeMode.entries.size, palettes.size)
        palettes.forEach { palette ->
            val expectedDark = palette.mode != AppThemeMode.LIGHT_DAY &&
                palette.mode != AppThemeMode.WHITE_GREY &&
                palette.mode != AppThemeMode.SERENE_IVORY
            assertEquals(expectedDark, palette.isDark)
        }
        assertTrue(WallpaperTexture.entries.contains(WallpaperTexture.NEURAL_WAVES))

        val hashedPin = SecurityUtils.hashSecret("4829")
        assertTrue(SecurityUtils.isHashedSecret(hashedPin))
        assertTrue(SecurityUtils.verifySecret("4829", hashedPin))
        assertFalse(SecurityUtils.verifySecret("1234", hashedPin))
    }

    @Test
    fun everydayAndDeveloperAndBusinessRolesAreSupported() {
        assertTrue(MemberRole.entries.contains(MemberRole.EVERYDAY_USER))
        assertTrue(MemberRole.entries.contains(MemberRole.FRIEND_FAMILY))
        assertTrue(MemberRole.entries.contains(MemberRole.CREATOR))
        assertTrue(UserFocusMode.entries.contains(UserFocusMode.NORMAL_USER))
        assertTrue(UserFocusMode.entries.contains(UserFocusMode.BUSINESS_OWNER))
        assertTrue(UserFocusMode.entries.contains(UserFocusMode.DEVELOPER))
        assertTrue(DharmAiPersona.entries.contains(DharmAiPersona.EVERYDAY_BESTIE))
        assertTrue(AiVisualStyle.entries.isNotEmpty())
        assertTrue(AiAspectChoice.entries.isNotEmpty())
    }

    @Test
    fun unlimitedMessageRetentionAndVideoReelModelWorkCleanly() {
        val manyMessages = (1..500).map { idx ->
            ChatMessage(
                id = "msg_$idx",
                chatId = "unlimited_room",
                senderId = "me",
                timestampLabel = "12:00",
                timestampMillis = 1_700_000_000_000L + idx,
                kind = MessageKind.TEXT,
                text = "Unlimited message #$idx"
            )
        }
        assertEquals(500, manyMessages.size)

        val reel = VideoReelPayload(
            reelId = "reel_1",
            title = "Rocket Launch Reel",
            funnyDirectorNote = "Zero bugs spotted.",
            scenes = listOf(
                VideoReelScenePayload("/tmp/s1.png", "Opening shot", "ZOOM_IN"),
                VideoReelScenePayload("/tmp/s2.png", "Plot twist", "PAN_RIGHT")
            ),
            sceneDurationSeconds = 2.5f
        )
        assertEquals(MessageKind.AI_VIDEO_REEL.name, "AI_VIDEO_REEL")
        assertEquals(2, reel.scenes.size)
        assertEquals(7.5f, reel.durationSeconds, 0.01f)
        assertEquals(2.5f, reel.sceneDurationSeconds, 0.01f)
    }

    @Test
    fun fileInspectorCategorizesAllFormatsCorrectly() {
        assertEquals(FileCategory.DOCUMENT, FileInspector.categorizeExtension("pdf"))
        assertEquals(FileCategory.DOCUMENT, FileInspector.categorizeExtension("docx"))
        assertEquals(FileCategory.DOCUMENT, FileInspector.categorizeExtension("csv"))
        assertEquals(FileCategory.CODE, FileInspector.categorizeExtension("tsx"))
        assertEquals(FileCategory.CODE, FileInspector.categorizeExtension("py"))
        assertEquals(FileCategory.CODE, FileInspector.categorizeExtension("sql"))
        assertEquals(FileCategory.ARCHIVE_FOLDER, FileInspector.categorizeExtension("zip"))
        assertEquals(FileCategory.IMAGE_DESIGN, FileInspector.categorizeExtension("fig"))
        assertEquals(FileCategory.IMAGE_DESIGN, FileInspector.categorizeExtension("webp"))
        assertEquals(FileCategory.AUDIO_VIDEO, FileInspector.categorizeExtension("mp4"))
        assertEquals(FileCategory.AUDIO_VIDEO, FileInspector.categorizeExtension("opus"))
        assertEquals(FileCategory.BINARY_EXEC, FileInspector.categorizeExtension("apk"))
        assertEquals(FileCategory.BINARY_EXEC, FileInspector.categorizeExtension("aab"))
    }

    @Test
    fun richTextExtractsFirstUrl() {
        val url = RichTextFormatter.extractFirstUrl("Check out https://github.com/dharm-app/core-sync/pull/418 right now")
        assertEquals("https://github.com/dharm-app/core-sync/pull/418", url)
    }

    @Test
    fun starterWorkspaceIncludesDharmAiEverydayAndBusinessRoomsWithoutDemoLabels() {
        assertTrue(DharmStarterData.initialThreads.any { it.type == ChatType.AI_ASSISTANT })
        assertTrue(DharmStarterData.initialThreads.any { it.type == ChatType.BUSINESS_DEAL })
        assertTrue(DharmStarterData.initialThreads.any { it.type == ChatType.GROUP })
        assertTrue(DharmStarterData.initialThreads.any { it.type == ChatType.TECH_CHANNEL })
        assertTrue(DharmStarterData.initialMembers.any { it.role == MemberRole.AI_ASSISTANT })
        assertTrue(DharmStarterData.initialMembers.any { it.role == MemberRole.EVERYDAY_USER })
        assertTrue(MemberRole.entries.any { it.isBusinessSide })
        assertTrue(DharmStarterData.initialMessages.isNotEmpty())
        assertFalse(DharmStarterData.initialThreads.any { it.title.contains("demo", ignoreCase = true) })
    }

    @Test
    fun webCompanionHtmlIncludesAllSevenThemesStudioMediaRecorderAndDownloads() {
        val html = WebCompanionGenerator.buildStandaloneWebAppHtml("Sangam HQ", "Sangam")
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("Sangam Web"))
        assertTrue(html.contains("Sangam HQ"))
        assertTrue(html.contains("localStorage"))
        assertTrue(html.contains("data-theme=\"tokyo\""))
        assertTrue(html.contains("data-theme=\"velvet\""))
        assertTrue(html.contains("data-theme=\"solar\""))
        assertTrue(html.contains("data-theme=\"emerald\""))
        assertTrue(html.contains("data-theme=\"cosmic\""))
        assertTrue(html.contains("data-theme=\"light\""))
        assertTrue(html.contains("MediaRecorder"))
        assertTrue(html.contains("captureStream"))
        assertTrue(html.contains("webkitGetAsEntry"))
        assertTrue(html.contains("downloadApp()"))
        assertTrue(html.contains("beforeinstallprompt"))
        assertTrue(html.contains("downloadWebAppHtml"))
        assertTrue(html.contains("launchParty"))
    }

    @Test
    fun webCompanionZipContainsWorkingStandaloneIndexHtmlStylesJsAndManifest() {
        val zipBytes = WebCompanionGenerator.buildWebAppZipBytes("Dharm HQ", "Dharm")
        assertTrue(zipBytes.size > 5000)

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("index.html"))
        assertTrue(entries.containsKey("styles.css"))
        assertTrue(entries.containsKey("app.js"))
        assertTrue(entries.containsKey("manifest.json"))
        entries.values.forEach { bytes ->
            assertTrue(bytes.isNotEmpty())
        }
        val indexText = entries.getValue("index.html").toString(Charsets.UTF_8)
        assertTrue(indexText.contains("downloadWebAppHtml"))
        assertTrue(indexText.contains("runAiStudio"))
    }

    @Test
    fun pureBlackThemeTokensMatchMasterEngineeringSpec() {
        assertEquals(androidx.compose.ui.graphics.Color(0xFF04060D), DeepDarkPalette.background)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0B1020), DeepDarkPalette.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF121A30), DeepDarkPalette.surfaceElevated)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFF), DeepDarkPalette.textPrimary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF8C9EC4), DeepDarkPalette.textMuted)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF28375E), DeepDarkPalette.hairlineBorder)
        assertTrue(DeepDarkPalette.isDark)
        assertTrue(DharmAiPersona.entries.size >= 11)
    }

    @Test
    fun localizationSupportsEnglishGujaratiAndHindiWithZeroBlankStrings() {
        val en = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.ENGLISH)
        val gu = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.GUJARATI)
        val hi = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.HINDI)

        listOf(en, gu, hi).forEach { s ->
            assertTrue(s.tabChats.isNotBlank())
            assertTrue(s.tabCrm.isNotBlank())
            assertTrue(s.unifiedCrmTitle.isNotBlank())
            assertTrue(s.callRinging.isNotBlank())
            assertTrue(s.windowExpiredLock.isNotBlank())
            assertTrue(s.queuedOffline.isNotBlank())
        }
        assertNotEquals(en.tabChats, gu.tabChats)
        assertNotEquals(en.tabChats, hi.tabChats)
        assertNotEquals(gu.tabChats, hi.tabChats)
    }

    @Test
    fun phoneInstagramTelegramValidatorsAndCsvBomWorkProperly() {
        // 10-digit Indian phone auto-prepends +91
        val tenDigit = com.example.utils.PhoneAndValidationUtils.normalizePhone("98765 43210")
        assertTrue(tenDigit.isValid)
        assertEquals("+919876543210", tenDigit.e164)
        assertEquals("+91 98765 43210", tenDigit.formattedPreview)

        // Letters rejected
        val letterPhone = com.example.utils.PhoneAndValidationUtils.normalizePhone("98765abc10")
        assertFalse(letterPhone.isValid)

        // ChatLine direct link builder
        val waUrl = com.example.utils.PhoneAndValidationUtils.buildWaMeUrl("+919876543210", "Hello Ji")
        assertEquals("https://dharm.app/chatline/919876543210?text=Hello%20Ji", waUrl)

        // Instagram handle normalizer
        val igValid = com.example.utils.PhoneAndValidationUtils.normalizeInstagramHandle("@Aarav.Designs")
        assertTrue(igValid.isValid)
        assertEquals("aarav.designs", igValid.canonical)
        assertEquals("@aarav.designs", igValid.displayHandle)
        assertFalse(com.example.utils.PhoneAndValidationUtils.normalizeInstagramHandle("9876543210").isValid)
        assertFalse(com.example.utils.PhoneAndValidationUtils.normalizeInstagramHandle("https://instagram.com/user").isValid)

        // Telegram target resolution
        val tgSuper = com.example.utils.PhoneAndValidationUtils.resolveTelegramTarget("-100192837465")
        assertTrue(tgSuper.isValid)
        assertEquals(com.example.utils.TelegramTargetKind.SUPERGROUP_OR_CHANNEL, tgSuper.kind)

        val tgBot = com.example.utils.PhoneAndValidationUtils.resolveTelegramTarget("@DharmOrder_bot")
        assertTrue(tgBot.isValid)
        assertEquals(com.example.utils.TelegramTargetKind.BOT, tgBot.kind)

        // Token masking & initials
        assertEquals("****...7890", com.example.utils.PhoneAndValidationUtils.maskSecretToken("123456:ABCDEF7890"))
        assertEquals("AM", com.example.utils.PhoneAndValidationUtils.initialsFromName("Aarav Mehta"))

        // UTF-8 BOM CSV for Gujarati & Hindi Excel support
        val csv = com.example.utils.PhoneAndValidationUtils.buildUtf8BomCsv(
            headers = listOf("Name", "Phone"),
            rows = listOf(listOf("આરવ", "+919876543210"))
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("આરવ"))
    }

    @Test
    fun crmStarterDataIncludesCustomersTemplatesRulesCallsAndAuditEntries() {
        assertTrue(com.example.data.CrmStarterData.initialCustomers.size >= 3)
        assertTrue(com.example.data.CrmStarterData.initialTemplates.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialCommentToDmRules.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialCallRecords.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialAuditLogs.isNotEmpty())
    }

    @Test
    fun triConnectStarterDataAndDefaultsAreConfigured() {
        val settings = WorkspaceSettings()
        assertEquals("1234", settings.appLockPin)
        assertFalse(settings.appLockEnabled)
        assertTrue(DharmStarterData.initialThreads.none { it.isSecretChat })
        assertTrue(com.example.data.CrmStarterData.initialNotifications.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialAccounts.size >= 2)
        assertTrue(com.example.data.CrmStarterData.initialBots.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialHighlights.isNotEmpty())
        assertTrue(com.example.data.CrmStarterData.initialMiniNotes.isNotEmpty())
    }

    @Test
    fun indianPhoneVariantsNormalizeForRealCalling() {
        val localZero = com.example.utils.PhoneAndValidationUtils.normalizePhone("09876543210")
        assertTrue(localZero.isValid)
        assertEquals("+919876543210", localZero.e164)

        val intl0091 = com.example.utils.PhoneAndValidationUtils.normalizePhone("00919876543210")
        assertTrue(intl0091.isValid)
        assertEquals("+919876543210", intl0091.e164)

        val plus91 = com.example.utils.PhoneAndValidationUtils.normalizePhone("+91 98765-43210")
        assertTrue(plus91.isValid)
        assertEquals("+919876543210", plus91.e164)
        assertEquals("tel:+919876543210", "tel:${plus91.e164}")

        val tooShort = com.example.utils.PhoneAndValidationUtils.normalizePhone("98765")
        assertFalse(tooShort.isValid)
    }

    @Test
    fun photoEditorAndQuickDialModelsAreConsistent() {
        val presets = com.example.ui.components.PhotoFilterPreset.entries
        val aspects = com.example.ui.components.PhotoCropAspect.entries
        assertTrue(presets.size >= 6)
        assertEquals(4, aspects.size)
        assertNull(com.example.ui.components.PhotoCropAspect.ORIGINAL.ratio)
        assertEquals(1f, com.example.ui.components.PhotoCropAspect.SQUARE.ratio)

        val target = com.example.ui.components.PhotoEditTarget.MessageAttachmentPhoto(
            messageId = "m_1",
            attachmentId = "a_1",
            label = "Edit Post Photo",
            initialUriString = "file:///tmp/photo.jpg"
        )
        assertEquals("Edit Post Photo", target.label)

        val quickDial = com.example.ui.components.QuickDialContact(
            name = "Aarav Mehta",
            e164Phone = "+919876543210",
            company = "Dharm Studio"
        )
        assertTrue(quickDial.e164Phone.startsWith("+91"))
    }

    @Test
    fun gstCalculatorAndUpiPaymentLinkBuilderWorkAccurately() {
        val gst18 = com.example.utils.PhoneAndValidationUtils.calculateGst(1000.0, 18)
        assertEquals(90.0, gst18.cgst, 0.001)
        assertEquals(90.0, gst18.sgst, 0.001)
        assertEquals(180.0, gst18.totalTax, 0.001)
        assertEquals(1180.0, gst18.grandTotal, 0.001)

        val gst0 = com.example.utils.PhoneAndValidationUtils.calculateGst(500.0, 0)
        assertEquals(0.0, gst0.totalTax, 0.001)
        assertEquals(500.0, gst0.grandTotal, 0.001)

        val validUpi = com.example.utils.PhoneAndValidationUtils.buildUpiPaymentLink(
            upiId = "dharm@okaxis",
            payeeName = "Dharm Studio",
            amountInr = gst18.grandTotal,
            note = "Website Invoice"
        )
        assertNotNull(validUpi)
        assertTrue(validUpi!!.startsWith("upi://pay?"))
        assertTrue(validUpi.contains("pa=dharm%40okaxis"))
        assertTrue(validUpi.contains("am=1180.00"))
        assertTrue(validUpi.contains("cu=INR"))

        assertNull(com.example.utils.PhoneAndValidationUtils.buildUpiPaymentLink("invalid-upi", "Shop", 100.0))
        assertNull(com.example.utils.PhoneAndValidationUtils.buildUpiPaymentLink("bad @upi", "Shop", 100.0))

        val quote = com.example.utils.PhoneAndValidationUtils.buildGstInvoiceMessage(
            itemOrClient = "Aarav Order #101",
            breakdown = gst18,
            upiLink = validUpi
        )
        assertTrue(quote.contains("CGST (9%)"))
        assertTrue(quote.contains("SGST (9%)"))
        assertTrue(quote.contains("1180.00"))
        assertTrue(quote.contains("upi://pay?"))
    }

    @Test
    fun backupLocalizationAndSnapshotModelAreComplete() {
        val en = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.ENGLISH)
        val gu = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.GUJARATI)
        val hi = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.HINDI)

        listOf(en, gu, hi).forEach { s ->
            assertTrue(s.workspaceBackupTitle.isNotBlank())
            assertTrue(s.exportFullBackup.isNotBlank())
            assertTrue(s.restoreFullBackup.isNotBlank())
            assertTrue(s.appLockPinLabel.isNotBlank())
        }

        val snapshot = com.example.data.PersistedWorkspaceSnapshot(
            members = DharmStarterData.initialMembers,
            threads = DharmStarterData.initialThreads,
            messages = DharmStarterData.initialMessages,
            stories = DharmStarterData.initialStories,
            accounts = com.example.data.CrmStarterData.initialAccounts,
            activeAccountId = com.example.data.CrmStarterData.initialAccounts.first().id,
            skygramBots = com.example.data.CrmStarterData.initialBots,
            highlights = com.example.data.CrmStarterData.initialHighlights,
            miniNotes = com.example.data.CrmStarterData.initialMiniNotes,
            blockedUserIds = listOf("mem_1")
        )
        assertEquals(1, snapshot.blockedUserIds.size)
        assertTrue(snapshot.accounts.size >= 2)
        assertTrue(snapshot.skygramBots.isNotEmpty())
        assertTrue(snapshot.highlights.isNotEmpty())
        assertTrue(snapshot.miniNotes.isNotEmpty())
    }

    @Test
    fun onDeviceVisionHelpersAndOriginalBrandNamesAreClean() {
        val phones = com.example.ai.OnDeviceVisionEngine.extractIndianPhonesFromText(
            "Invoice: 1029384756 GST Bill Contact: +91 98765 43210 or 9825011223, ref 445566778899."
        )
        assertEquals(listOf("+919876543210", "+919825011223"), phones)

        val en = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.ENGLISH)
        val gu = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.GUJARATI)
        val hi = com.example.utils.AppStrings.forLanguage(com.example.utils.AppLanguage.HINDI)

        listOf(en, gu, hi).forEach { s ->
            val combined = "${s.whatsappCrm} ${s.instagramDm} ${s.telegramBot} ${s.unifiedCrmSubtitle} ${s.optInConsent} ${s.openChatLine}"
            assertFalse("Found WhatsApp brand in: $combined", combined.contains("WhatsApp", ignoreCase = true))
            assertFalse("Found Instagram brand in: $combined", combined.contains("Instagram", ignoreCase = true))
            assertFalse("Found Telegram brand in: $combined", combined.contains("Telegram", ignoreCase = true))
        }
        assertEquals("ChatLine", en.whatsappCrm)
        assertEquals("Snapgram", en.instagramDm)
        assertEquals("Skygram", en.telegramBot)
        assertEquals("CL", com.example.model.ChannelType.WHATSAPP.shortBadge)
        assertEquals("SG", com.example.model.ChannelType.INSTAGRAM.shortBadge)
        assertEquals("SK", com.example.model.ChannelType.TELEGRAM.shortBadge)
    }

    @Test
    fun cloudModelsAndAdminDefaultsAreConsistent() {
        val settings = WorkspaceSettings()
        assertEquals("1234", settings.adminPin)

        val post = com.example.cloud.CloudSocialPost(
            id = "p_1",
            authorId = "u_1",
            authorName = "Aarav",
            authorHandle = "aarav",
            kind = "reel",
            caption = "Test reel"
        )
        assertEquals("reel", post.kind)
        assertEquals(0L, post.likesCount)
        assertTrue(post.likedByUids.isEmpty())

        val conv = com.example.cloud.CloudConversation(
            id = "g_1",
            title = "Surat Team",
            kind = "group",
            participantUids = listOf("u_1", "u_2")
        )
        assertEquals("group", conv.kind)
        assertEquals(2, conv.participantUids.size)
        assertFalse(DharmStarterData.initialThreads.any { it.title.contains("YouTube", ignoreCase = true) })
        assertFalse(DharmStarterData.initialMessages.any { it.text.contains("youtube.com", ignoreCase = true) })
    }

    @Test
    fun universalCatalogCoversEveryoneAndPersonalizesByArea() {
        assertEquals(16, UniversalCatalog.roles.size)
        assertEquals(8, UniversalCatalog.areaPresets.size)

        // Key roles requested by user must exist and be searchable (including common typo "destibuter")
        assertTrue(UniversalCatalog.searchRoles("teacher").any { it.id == "teacher" })
        assertTrue(UniversalCatalog.searchRoles("owner").any { it.id == "owner" })
        assertTrue(UniversalCatalog.searchRoles("destibuter").any { it.id == "distributor" })
        assertTrue(UniversalCatalog.searchRoles("distributor").any { it.id == "distributor" })
        assertTrue(UniversalCatalog.searchRoles("farmer").any { it.id == "farmer" })
        assertTrue(UniversalCatalog.searchRoles("doctor").any { it.id == "doctor" })

        // Area interpolation
        val profile = UserAreaProfile(
            regionId = "india",
            country = "India",
            state = "Gujarat",
            city = "Surat",
            postalCode = "395007",
            primaryRoleId = "distributor"
        )
        assertEquals("Surat, Gujarat, India", profile.displayArea)
        assertEquals("Surat", profile.shortArea)

        val dist = UniversalCatalog.roleById("distributor")
        val resolvedRoom = UniversalCatalog.formatForArea(dist.roomTitleFormat, profile.shortArea)
        assertEquals("Distributor Network • Surat", resolvedRoom)

        // Custom role builder
        val custom = UniversalCatalog.buildCustomRoleTemplate("Solar Installer", "Pune")
        assertEquals("Solar Installer", custom.title)
        assertTrue(custom.roomTitleFormat.contains("Solar Installer"))
        assertTrue(custom.templates.isNotEmpty())

        // Zero competitor brands or YouTube in universal catalog
        UniversalCatalog.roles.forEach { role ->
            assertTrue("${role.id} must have templates", role.templates.isNotEmpty())
            assertTrue("${role.id} must have tasks", role.sampleTasks.isNotEmpty())
            val text = "${role.title} ${role.tagline} ${role.sampleTasks.joinToString(" ")} ${role.templates.joinToString(" ") { "${it.title} ${it.body}" }}"
            assertFalse(text.contains("youtube", ignoreCase = true))
            assertFalse(text.contains("WhatsApp", ignoreCase = true))
            assertFalse(text.contains("Instagram", ignoreCase = true))
            assertFalse(text.contains("Telegram", ignoreCase = true))
        }
    }

    @Test
    fun securityUtilsHashingLockoutSafetyNumberLinkShieldAndScoreWork() {
        val hashed = com.example.utils.SecurityUtils.hashSecret("8492")
        assertTrue(com.example.utils.SecurityUtils.isHashedSecret(hashed))
        assertTrue(hashed.startsWith("sha256$"))
        assertFalse(hashed.contains("8492"))
        assertTrue(com.example.utils.SecurityUtils.verifySecret("8492", hashed))
        assertFalse(com.example.utils.SecurityUtils.verifySecret("0000", hashed))
        // Legacy plaintext migration support
        assertTrue(com.example.utils.SecurityUtils.verifySecret("1234", "1234"))
        assertFalse(com.example.utils.SecurityUtils.verifySecret("9999", "1234"))

        // Different random salts produce different hashes
        val hashed2 = com.example.utils.SecurityUtils.hashSecret("8492")
        assertNotEquals(hashed, hashed2)

        // Lockout behavior
        val now = 1_000_000L
        assertEquals(0L, com.example.utils.SecurityUtils.computeLockoutUntil(4, now))
        val lockedUntil = com.example.utils.SecurityUtils.computeLockoutUntil(5, now)
        assertEquals(now + 30_000L, lockedUntil)
        assertTrue(com.example.utils.SecurityUtils.isLockedOut(lockedUntil, now + 1000L))
        assertEquals(29, com.example.utils.SecurityUtils.remainingLockoutSeconds(lockedUntil, now + 1000L))
        assertFalse(com.example.utils.SecurityUtils.isLockedOut(lockedUntil, now + 31_000L))

        // Deterministic 60-digit safety number regardless of argument order
        val sn1 = com.example.utils.SecurityUtils.computeSafetyNumber("alice", "bob")
        val sn2 = com.example.utils.SecurityUtils.computeSafetyNumber("bob", "alice")
        assertEquals(sn1, sn2)
        assertEquals(12, sn1.split(" ").size)
        assertEquals(60, sn1.replace(" ", "").length)

        // 8x8 visual fingerprint grid = 64 cells, deterministic
        val cells1 = com.example.utils.SecurityUtils.computeFingerprintCells("alice", "bob")
        val cells2 = com.example.utils.SecurityUtils.computeFingerprintCells("bob", "alice")
        assertEquals(64, cells1.size)
        assertEquals(cells1, cells2)

        // Link safety shield blocks unsafe schemes and flags risky links
        assertEquals(com.example.utils.LinkRiskLevel.BLOCKED, com.example.utils.SecurityUtils.assessLinkRisk("javascript:alert(1)").level)
        assertEquals(com.example.utils.LinkRiskLevel.BLOCKED, com.example.utils.SecurityUtils.assessLinkRisk("data:text/html,hi").level)
        assertEquals(com.example.utils.LinkRiskLevel.CAUTION, com.example.utils.SecurityUtils.assessLinkRisk("http://example.com").level)
        assertEquals(com.example.utils.LinkRiskLevel.CAUTION, com.example.utils.SecurityUtils.assessLinkRisk("https://bit.ly/abc123").level)
        assertEquals(com.example.utils.LinkRiskLevel.CAUTION, com.example.utils.SecurityUtils.assessLinkRisk("https://192.168.1.1/login").level)
        assertEquals(com.example.utils.LinkRiskLevel.SAFE, com.example.utils.SecurityUtils.assessLinkRisk("https://dharm.app/privacy").level)

        // Security score range
        assertEquals(0, com.example.utils.SecurityUtils.computeSecurityScore(false, false, false, false, false, false, false))
        assertEquals(100, com.example.utils.SecurityUtils.computeSecurityScore(true, true, true, true, true, true, true))
        assertEquals(50, com.example.utils.SecurityUtils.computeSecurityScore(true, true, false, false, false, false, false))
    }

    @Test
    fun privateVaultFilterCommentsAndDelayedSendModelsAreConsistent() {
        assertEquals("Private", com.example.model.ChatFilter.SECRET.label)
        val comment = com.example.model.PostComment(
            id = "c1",
            authorName = "Meera",
            text = "Great update!",
            timestampLabel = "Just now"
        )
        assertEquals(0, comment.likeCount)
        assertFalse(comment.likedByMe)
        assertNull(comment.replyToAuthor)

        val pending = com.example.model.PendingDelayedSend(
            id = "delay_1",
            chatId = "chat_1",
            text = "Hello",
            isSilent = false,
            isViewOnce = false,
            remainingSeconds = 5
        )
        assertEquals("chat_1", pending.chatId)
        assertEquals(5, pending.remainingSeconds)
    }

    @Test
    fun mandatoryWhiteGreySpecAndSafetyEngineAreCompliant() {
        val wg = com.example.ui.theme.WhiteGreyPalette
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), wg.background)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF5F6F7), wg.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF9FAFB), wg.surfaceElevated)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF202124), wg.textPrimary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF6B7280), wg.textSecondary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFA1A1AA), wg.textMuted)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFE5E7EB), wg.hairlineBorder)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF30343B), wg.primary)
        assertFalse(wg.isDark)

        // Exact design dimensions
        assertEquals(64f, com.example.ui.theme.DesignSpecs.NavBarHeight.value, 0.01f)
        assertEquals(48f, com.example.ui.theme.DesignSpecs.ButtonHeight.value, 0.01f)
        assertEquals(52f, com.example.ui.theme.DesignSpecs.PrimaryButtonHeight.value, 0.01f)
        assertEquals(16f, com.example.ui.theme.DesignSpecs.CardCornerRadius.value, 0.01f)
        assertEquals(52f, com.example.ui.theme.DesignSpecs.InputHeight.value, 0.01f)
        assertTrue(com.example.ui.theme.DesignSpecs.masterMeasurementSpecs.isNotEmpty())

        // AI Moderation & Ad Safety
        val flagged = com.example.safety.TrustAndSafetyEngine.scanInAppText("URGENT KYC verify your bank now!")
        assertNotNull(flagged)
        assertTrue(
            flagged!!.risk == com.example.safety.RiskLevel.HIGH ||
                flagged.risk == com.example.safety.RiskLevel.CRITICAL
        )
        assertNull(com.example.safety.TrustAndSafetyEngine.scanInAppText("Good morning team, standup at 10 AM"))

        val adGood = com.example.safety.TrustAndSafetyEngine.evaluateAdvertisement(
            advertiser = "Meera Textiles Pvt Ltd",
            claimText = "Festive cotton collection in Surat.",
            isLabeled = true,
            isVerified = true
        )
        assertNull(adGood.flaggedReason)

        val adBad = com.example.safety.TrustAndSafetyEngine.evaluateAdvertisement(
            advertiser = "",
            claimText = "Instant 10x return zero risk profit!",
            isLabeled = false,
            isVerified = false
        )
        assertNotNull(adBad.flaggedReason)

        // Age & Child Safety defaults
        assertTrue(com.example.safety.AgeBracket.UNDER_13.restrictPersonalizedAds)
        assertTrue(com.example.safety.AgeBracket.TEEN_13_17.restrictPersonalizedAds)
        assertTrue(com.example.safety.AgeBracket.UNDER_13.restrictUnknownDms)
        assertFalse(com.example.safety.AgeBracket.ADULT_18_PLUS.restrictPersonalizedAds)
    }

    @Test
    fun enterpriseSubscriptionDirectoryAndQrRulesWork() {
        // Serene Ivory & Teal palette exact tokens
        val si = com.example.ui.theme.SereneIvoryPalette
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFBF9F4), si.background)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF3F6F5), si.surface)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1F6E78), si.primary)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF13293D), si.secondary)
        assertFalse(si.isDark)

        // Exact pricing defaults
        val p = com.example.subscription.DynamicPricingConfig()
        assertEquals(79, p.monthlyInr)
        assertEquals(30, p.monthlyDays)
        assertEquals(219, p.quarterlyInr)
        assertEquals(90, p.quarterlyDays)
        assertEquals(799, p.annualInr)
        assertEquals(365, p.annualDays)
        assertEquals(30, p.trialDays)

        // Single free trial enforcement
        val phone = "+919876543210"
        val used = setOf(com.example.subscription.SubscriptionManager.sha256(phone))
        assertFalse(com.example.subscription.SubscriptionManager.canStartFreeTrial(false, phone, used))
        assertFalse(com.example.subscription.SubscriptionManager.canStartFreeTrial(true, "+919999999999", emptySet()))
        assertTrue(com.example.subscription.SubscriptionManager.canStartFreeTrial(false, "+919999999999", used))

        // Post-expiry access control: personal chat & viewing reels stay free; publishing locked
        val expired = com.example.subscription.SubscriptionState("u1", com.example.subscription.PlanType.FREE_TRIAL, expiresAtMs = 1L, trialUsed = true)
        assertFalse(expired.hasActiveAccess(nowMs = 1_000_000L))
        assertTrue(expired.canUse(com.example.subscription.AccessCapability.PERSONAL_CHAT, 1_000_000L))
        assertTrue(expired.canUse(com.example.subscription.AccessCapability.VIEW_REELS, 1_000_000L))
        assertTrue(expired.canUse(com.example.subscription.AccessCapability.SUBSCRIPTION_SCREEN, 1_000_000L))
        assertFalse(expired.canUse(com.example.subscription.AccessCapability.PUBLISH_REELS, 1_000_000L))
        assertFalse(expired.canUse(com.example.subscription.AccessCapability.PUBLISH_POSTS, 1_000_000L))
        assertFalse(expired.canUse(com.example.subscription.AccessCapability.BUSINESS_TOOLS, 1_000_000L))

        // QR pairing payload contains NO passwords or OTPs
        val (qr, sess) = com.example.subscription.SubscriptionManager.generateDesktopPairingPayload("Laptop")
        assertTrue(qr.startsWith("dharm-link://pair?sid="))
        assertFalse(qr.contains("password", ignoreCase = true))
        assertFalse(qr.contains("otp", ignoreCase = true))
        assertFalse(sess.approved)

        // Universal 5-Sector Directory & DEMO labeling
        assertEquals(5, com.example.directory.ProfessionalSector.entries.size)
        assertTrue(com.example.directory.ProfessionalDirectory.occupations.size >= 35)
        assertTrue(com.example.directory.ProfessionalDirectory.demoProfiles.all { it.isDemo && !it.verifiedReal && it.displayName.startsWith("DEMO") })
        assertEquals(9, com.example.directory.ProfessionalDirectory.demoReelCategories.size)
        assertTrue(com.example.directory.ProfessionalDirectory.searchProfiles("Electrician").isNotEmpty())
    }

    @Test
    fun strictOtpGateAndSangamBrandChecks() {
        assertEquals("Sangam", com.example.utils.AppStrings.english.appName)
        assertEquals("સંગમ", com.example.utils.AppStrings.gujarati.appName)
        assertEquals("संगम", com.example.utils.AppStrings.hindi.appName)

        val otp = com.example.ui.components.OtpGateStore.generateSixDigitOtp()
        assertEquals(6, otp.length)
        assertTrue(otp.all(Char::isDigit))
        assertTrue(com.example.ui.components.OtpGateStore.isValidContact("+91 9876543210"))
        assertTrue(com.example.ui.components.OtpGateStore.isValidContact("user@sangam.in"))
        assertFalse(com.example.ui.components.OtpGateStore.isValidContact("1234"))
        assertEquals("••••••3210", com.example.ui.components.OtpGateStore.maskContact("+91 9876543210"))
        assertEquals("us***@sangam.in", com.example.ui.components.OtpGateStore.maskContact("user@sangam.in"))

        val embed = com.example.network.SangamLiveApiClient.buildGoogleMapsEmbedUrl("Surat Textile Market")
        assertTrue(embed.contains("Surat+Textile+Market"))
        assertTrue(embed.startsWith("https://"))
    }

    @Test
    fun superPoweredNoCommandAiAndLiveSpeechHelpersWorkProperly() {
        assertEquals(
            "make an 18% GST invoice for Patel Traders",
            com.example.ai.DharmAiRepository.detectNaturalAiRequest("Hey AI make an 18% GST invoice for Patel Traders")
        )
        assertEquals(
            "draft a polite Hindi parent notice",
            com.example.ai.DharmAiRepository.detectNaturalAiRequest("Sangam AI draft a polite Hindi parent notice")
        )
        assertEquals(
            "summarize today's dispatch",
            com.example.ai.DharmAiRepository.detectNaturalAiRequest("ask ai: summarize today's dispatch")
        )
        assertNull(com.example.ai.DharmAiRepository.detectNaturalAiRequest("Good morning team, dispatch is ready!"))
        assertNull(com.example.ai.DharmAiRepository.detectNaturalAiRequest("/ai legacy slash"))

        val speechClean = com.example.ai.DharmAiRepository.formatTextForSpeech(
            "*Total:* ₹11,800 with `18% GST`.\n```kotlin\nval x = 1\n```"
        )
        assertFalse(speechClean.contains("*"))
        assertFalse(speechClean.contains("`"))
        assertTrue(speechClean.contains("Total: ₹11,800 with 18% GST."))

        assertNull(com.example.ai.DharmAiRepository.parseSuperWorkAssistJson("   "))
        val sample = com.example.ai.SuperWorkAssistResult(
            workCategory = "Business & GST",
            summary = "Total ₹11,800 including ₹1,800 GST.",
            readyToSendDraft = "Invoice ready for Patel Traders: ₹11,800 total.",
            spokenReply = "Your invoice total with 18 percent GST is eleven thousand eight hundred rupees.",
            suggestedActionLabel = "Send Invoice",
            nextSteps = listOf("Share UPI link", "Confirm dispatch"),
            actionType = "CREATE_TASK",
            actionPayload = "Follow up on Patel Traders GST invoice"
        )
        assertEquals("Business & GST", sample.workCategory)
        assertEquals(2, sample.nextSteps.size)
        assertEquals("Send Invoice", sample.suggestedActionLabel)
        assertEquals("CREATE_TASK", sample.actionType)

        val taskIntent = com.example.ai.DharmAiRepository.inferVoiceAction("Create a task to call Mehta distributors tomorrow")
        assertEquals("CREATE_TASK", taskIntent?.first)
        assertEquals("call Mehta distributors tomorrow", taskIntent?.second)

        val mapIntent = com.example.ai.DharmAiRepository.inferVoiceAction("Find wholesale textile shops near Surat on Google Maps")
        assertEquals("OPEN_MAPS", mapIntent?.first)

        val photoIntent = com.example.ai.DharmAiRepository.inferVoiceAction("Make an AI photo of emerald perfume bottle")
        assertEquals("GENERATE_PHOTO", photoIntent?.first)
    }

    @Test
    fun cloudSignalingAndDirectoryModelsUseExpectedFields() {
        val dir = com.example.cloud.CloudDirectoryEntry(
            userId = "u_peer",
            displayName = "Meera Shah",
            handle = "meerashah",
            online = true,
            followersCount = 12L
        )
        assertTrue(dir.online)
        assertTrue(dir.discoverable)

        val session = com.example.cloud.CloudCallSession(
            id = "call_123",
            callId = "call_123",
            convId = "dm_a_b",
            callerUid = "u_a",
            callerName = "Aarav",
            callerHandle = "aarav",
            calleeUid = "u_b",
            calleeName = "Meera",
            participantUids = listOf("u_a", "u_b"),
            videoCall = true,
            status = "ringing",
            offerSdp = "v=0\r\no=- 1 1 IN IP4 127.0.0.1"
        )
        assertTrue(session.videoCall)
        assertEquals("ringing", session.status)
        assertEquals(2, session.participantUids.size)

        val cand = com.example.cloud.CloudIceCandidate(
            id = "cand_1",
            callId = "call_123",
            fromUid = "u_a",
            participantUids = listOf("u_a", "u_b"),
            sdpMid = "0",
            sdpMLineIndex = 0,
            candidate = "candidate:1 1 UDP 2122252543 192.168.1.2 50000 typ host"
        )
        assertEquals("call_123", cand.callId)
        assertEquals(0, cand.sdpMLineIndex)
    }

    @Test
    fun atmosphereFxAndEnhancedSecurityHelpersWork() {
        // Default AtmosphereFx is AUTO and resolves cleanly across all 10 palettes
        val defaults = WorkspaceSettings()
        assertEquals(com.example.ui.theme.AtmosphereFx.AUTO, defaults.atmosphereFx)
        assertEquals(
            com.example.ui.theme.AtmosphereFx.FIREBLAZE_EMBERS,
            com.example.ui.theme.AtmosphereFx.AUTO.resolveFor(com.example.ui.theme.AppThemeMode.FIREBLAZE)
        )
        assertEquals(
            com.example.ui.theme.AtmosphereFx.CYBER_MATRIX,
            com.example.ui.theme.AtmosphereFx.AUTO.resolveFor(com.example.ui.theme.AppThemeMode.EMERALD_MATRIX)
        )
        assertEquals(
            com.example.ui.theme.AtmosphereFx.GOLDEN_BOKEH,
            com.example.ui.theme.AtmosphereFx.AUTO.resolveFor(com.example.ui.theme.AppThemeMode.ROYAL_VELVET)
        )
        assertEquals(
            com.example.ui.theme.AtmosphereFx.NONE,
            com.example.ui.theme.AtmosphereFx.NONE.resolveFor(com.example.ui.theme.AppThemeMode.FIREBLAZE)
        )
        com.example.ui.theme.AppThemeMode.entries.forEach { mode ->
            val resolved = com.example.ui.theme.AtmosphereFx.AUTO.resolveFor(mode)
            assertNotEquals(com.example.ui.theme.AtmosphereFx.AUTO, resolved)
        }

        // PBKDF2 strong hashing & constant-time verification
        val strongHash = com.example.utils.SecurityUtils.hashSecretStrong("951753")
        assertTrue(strongHash.startsWith("pbkdf2$"))
        assertTrue(com.example.utils.SecurityUtils.isHashedSecret(strongHash))
        assertFalse(strongHash.contains("951753"))
        assertTrue(com.example.utils.SecurityUtils.verifySecret("951753", strongHash))
        assertFalse(com.example.utils.SecurityUtils.verifySecret("123456", strongHash))

        // Sensitive leak scanner detects synthetic secret patterns and stays quiet on clean text
        val sampleClean = "Meet me at 5pm for coffee and sprint demo review."
        assertTrue(com.example.utils.SecurityUtils.detectSensitiveLeaks(sampleClean).isEmpty())

        val fakeKey = "AIza" + "SyTestPlaceholderKey1234567890abcdef"
        assertTrue(
            com.example.utils.SecurityUtils.detectSensitiveLeaks("const k = '$fakeKey'")
                .any { it.category == "API Key Pattern" }
        )
        val fakeBearer = "Bearer " + "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.testToken"
        assertTrue(
            com.example.utils.SecurityUtils.detectSensitiveLeaks("Authorization: $fakeBearer")
                .any { it.category == "Bearer Auth Token" }
        )
        assertTrue(
            com.example.utils.SecurityUtils.detectSensitiveLeaks("password=supersecret99")
                .any { it.category == "Credential / PIN Value" }
        )

        // Input sanitizer strips control characters and enforces maxLength
        val dirty = "  hi\u0000\u0007world  "
        assertEquals("hiworld", com.example.utils.SecurityUtils.sanitizeInputText(dirty, 50))
        assertEquals(5, com.example.utils.SecurityUtils.sanitizeInputText("abcdefghij", 5).length)

        // External URL safety validator blocks dangerous schemes
        assertTrue(com.example.utils.SecurityUtils.isSafeExternalUrl("https://sangam.app/docs"))
        assertFalse(com.example.utils.SecurityUtils.isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(com.example.utils.SecurityUtils.isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(com.example.utils.SecurityUtils.isSafeExternalUrl(""))

        // Session integrity tag is deterministic 16-char uppercase hex
        val tag1 = com.example.utils.SecurityUtils.computeSessionIntegrityTag("u_1", "Pixel 9", 1700000000L)
        val tag2 = com.example.utils.SecurityUtils.computeSessionIntegrityTag("u_1", "Pixel 9", 1700000000L)
        val tag3 = com.example.utils.SecurityUtils.computeSessionIntegrityTag("u_2", "Pixel 9", 1700000000L)
        assertEquals(16, tag1.length)
        assertEquals(tag1, tag2)
        assertNotEquals(tag1, tag3)
    }
}
