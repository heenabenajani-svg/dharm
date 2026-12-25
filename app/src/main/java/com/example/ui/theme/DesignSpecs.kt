package com.example.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Authoritative White + Grey Design System Exact Dimensions Specification.
 * Primary source of truth: density-independent dp (dimensions) and sp (typography).
 * Physical mm reference values assume mdpi (160 dpi ≈ 0.15875 mm per dp) as estimates.
 */
object DesignSpecs {
    // Spacing system
    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space20 = 20.dp
    val Space24 = 24.dp
    val Space32 = 32.dp
    val Space40 = 40.dp
    val Space48 = 48.dp

    // Navigation
    val NavBarHeight = 64.dp
    val NavIconSize = 24.dp
    val NavLabelSize = 11.sp
    val NavItemMinTouch = 48.dp
    val NavHorizontalPadding = 12.dp

    // Buttons
    val ButtonHeight = 48.dp
    val PrimaryButtonHeight = 52.dp
    val CompactButtonHeight = 40.dp
    val IconOnlyButtonSize = 48.dp
    val PrimaryButtonRadius = 14.dp
    val SecondaryButtonRadius = 12.dp
    val ButtonHorizontalPadding = 16.dp
    val ButtonIconSize = 20.dp
    val ButtonTextSize = 14.sp
    val ButtonBorderWidth = 1.dp
    const val DisabledOpacity = 0.50f

    // Cards
    val CardCornerRadius = 16.dp
    val CardInternalPadding = 16.dp
    val CardBorderWidth = 1.dp
    val CardSpacing = 12.dp

    // Chat
    const val ChatBubbleMaxWidthFraction = 0.78f
    val ChatBubbleRadius = 16.dp
    val ChatMessageTextSize = 15.sp
    val ChatTimestampTextSize = 11.sp
    val ChatMessageSpacing = 6.dp
    val ChatInputMinHeight = 48.dp
    val ChatAttachmentIconSize = 24.dp
    val ChatSendIconSize = 24.dp
    val ChatProfileImageSize = 44.dp

    // Profile
    val ProfileImageMain = 104.dp
    val AvatarSmall = 36.dp
    val AvatarMedium = 48.dp
    val ProfileTitleSize = 22.sp
    val UsernameTextSize = 14.sp
    val BioTextSize = 14.sp

    // Dialogs
    val DialogRadius = 20.dp
    val DialogPadding = 24.dp
    val DialogTitleSize = 20.sp
    val DialogDescriptionSize = 14.sp
    val DialogActionButtonHeight = 48.dp

    // Input fields
    val InputHeight = 52.dp
    val InputRadius = 12.dp
    val InputBorderWidth = 1.dp
    val InputTextSize = 15.sp
    val InputPlaceholderSize = 14.sp
    val InputHorizontalPadding = 14.dp

    // White + Grey Hex Reference Tokens
    const val HexMainBg = "#FFFFFF"
    const val HexSecondaryBg = "#F5F6F7"
    const val HexCardBg = "#FFFFFF"
    const val HexElevatedSurface = "#F9FAFB"
    const val HexTextPrimary = "#202124"
    const val HexTextSecondary = "#6B7280"
    const val HexTextDisabled = "#A1A1AA"
    const val HexBorderPrimary = "#E5E7EB"
    const val HexBorderSecondary = "#D1D5DB"
    const val HexIconDefault = "#4B5563"
    const val HexSelectedNav = "#30343B"
    const val HexSelectedBg = "#E9EAEC"
    const val HexInputBg = "#F7F7F8"
    const val HexError = "#DC2626"
    const val HexSuccess = "#15803D"
    const val HexWarning = "#D97706"
    const val HexInfo = "#2563EB"

    data class ComponentMeasurementSpec(
        val componentId: String,
        val screen: String,
        val xPos: String,
        val yPos: String,
        val width: String,
        val height: String,
        val padding: String,
        val margin: String,
        val cornerRadius: String,
        val fontSize: String,
        val iconSize: String,
        val borderWidth: String,
        val colorHex: String
    )

    val masterMeasurementSpecs: List<ComponentMeasurementSpec> = listOf(
        ComponentMeasurementSpec("main_nav_bar", "Global", "0dp", "bottom", "100%", "64dp (~10.2mm)", "0dp/12dp", "0dp", "0dp", "11sp", "24dp", "1dp top", "#FFFFFF / #E5E7EB"),
        ComponentMeasurementSpec("nav_item", "Global", "flex", "center", "min 48dp", "min 48dp (~7.6mm)", "8dp", "4dp", "12dp", "11sp", "24dp", "0dp", "#30343B / #E9EAEC"),
        ComponentMeasurementSpec("btn_primary", "Global", "16dp", "flow", "100%", "52dp (~8.3mm)", "0dp/16dp", "8dp", "14dp", "14sp", "20dp", "1dp", "#30343B / #FFFFFF"),
        ComponentMeasurementSpec("btn_standard", "Global", "16dp", "flow", "auto", "48dp (~7.6mm)", "0dp/16dp", "8dp", "12dp", "14sp", "20dp", "1dp", "#FFFFFF / #D1D5DB"),
        ComponentMeasurementSpec("btn_compact", "Global", "flow", "flow", "auto", "40dp (~6.4mm)", "0dp/12dp", "4dp", "12dp", "13sp", "18dp", "1dp", "#F5F6F7 / #E5E7EB"),
        ComponentMeasurementSpec("card_standard", "Hub / Feed", "16dp", "flow", "100%-32dp", "wrap", "16dp", "12dp v", "16dp", "14sp", "24dp", "1dp", "#FFFFFF / #E5E7EB"),
        ComponentMeasurementSpec("chat_bubble_out", "Chats", "right", "flow", "max 78%", "wrap", "10dp/14dp", "6dp v", "16dp", "15sp/11sp", "16dp", "1dp", "#E9EAEC / #D1D5DB"),
        ComponentMeasurementSpec("chat_bubble_in", "Chats", "left", "flow", "max 78%", "wrap", "10dp/14dp", "6dp v", "16dp", "15sp/11sp", "16dp", "1dp", "#FFFFFF / #E5E7EB"),
        ComponentMeasurementSpec("chat_input_bar", "Chats", "12dp", "bottom", "100%-24dp", "min 48dp", "8dp/14dp", "8dp", "12dp", "15sp", "24dp", "1dp", "#F7F7F8 / #E5E7EB"),
        ComponentMeasurementSpec("profile_avatar_main", "Profile", "center", "24dp", "104dp (~16.5mm)", "104dp", "0dp", "12dp", "52dp", "22sp", "24dp", "2dp", "#E5E7EB"),
        ComponentMeasurementSpec("avatar_chat_row", "Chats", "16dp", "center", "44dp", "44dp", "0dp", "12dp r", "22dp", "14sp", "16dp", "1dp", "#F5F6F7"),
        ComponentMeasurementSpec("dialog_root", "Global", "center", "center", "max 420dp", "wrap", "24dp", "24dp", "20dp", "20sp/14sp", "24dp", "1dp", "#FFFFFF / #E5E7EB"),
        ComponentMeasurementSpec("input_standard", "Forms", "16dp", "flow", "100%", "52dp (~8.3mm)", "0dp/14dp", "8dp v", "12dp", "15sp/14sp", "20dp", "1dp", "#F7F7F8 / #D1D5DB")
    )
}
