package com.example.model

enum class RoleCategory(val label: String) {
    ALL("All"),
    EDUCATION("Education"),
    BUSINESS("Business & Trade"),
    SERVICES("Services & Health"),
    TECH_CREATIVE("Tech & Creators"),
    COMMUNITY("Community & Home")
}

data class AreaPreset(
    val id: String,
    val label: String,
    val defaultCountry: String,
    val currencySymbol: String,
    val sampleCities: List<String>,
    val emoji: String
)

data class RoleMessageTemplate(
    val title: String,
    val body: String
)

data class RoleDealTemplate(
    val title: String,
    val summary: String,
    val suggestedAmountUsd: Int,
    val weeks: Int
)

data class WorldRoleTemplate(
    val id: String,
    val title: String,
    val shortTitle: String,
    val emoji: String,
    val category: RoleCategory,
    val tagline: String,
    val accentHex: Long,
    val roomTitleFormat: String,
    val roomSubtitle: String,
    val mappedMemberRole: MemberRole,
    val sampleTasks: List<String>,
    val sampleDeal: RoleDealTemplate,
    val templates: List<RoleMessageTemplate>,
    val tags: List<String>
)

data class UserAreaProfile(
    val regionId: String = "india",
    val country: String = "India",
    val state: String = "",
    val city: String = "",
    val postalCode: String = "",
    val primaryRoleId: String = "owner",
    val selectedRoleIds: List<String> = listOf("owner", "teacher", "distributor"),
    val customRoleTitle: String = ""
) {
    val displayArea: String
        get() {
            val parts = listOf(city.trim(), state.trim(), country.trim()).filter { it.isNotEmpty() }
            return if (parts.isEmpty()) "Global / Anywhere" else parts.joinToString(", ")
        }

    val shortArea: String
        get() = city.trim().ifEmpty {
            state.trim().ifEmpty {
                country.trim().ifEmpty { "Your Area" }
            }
        }
}

object UniversalCatalog {

    val areaPresets: List<AreaPreset> = listOf(
        AreaPreset(
            id = "india",
            label = "India",
            defaultCountry = "India",
            currencySymbol = "₹",
            sampleCities = listOf("Surat", "Ahmedabad", "Mumbai", "Delhi", "Bengaluru", "Pune", "Jaipur", "Hyderabad"),
            emoji = "IN"
        ),
        AreaPreset(
            id = "south_asia",
            label = "South Asia",
            defaultCountry = "Nepal",
            currencySymbol = "Rs",
            sampleCities = listOf("Kathmandu", "Dhaka", "Colombo", "Pokhara"),
            emoji = "SA"
        ),
        AreaPreset(
            id = "middle_east",
            label = "Middle East",
            defaultCountry = "UAE",
            currencySymbol = "AED",
            sampleCities = listOf("Dubai", "Abu Dhabi", "Riyadh", "Doha"),
            emoji = "ME"
        ),
        AreaPreset(
            id = "europe",
            label = "Europe",
            defaultCountry = "United Kingdom",
            currencySymbol = "£",
            sampleCities = listOf("London", "Manchester", "Berlin", "Paris"),
            emoji = "EU"
        ),
        AreaPreset(
            id = "americas",
            label = "Americas",
            defaultCountry = "United States",
            currencySymbol = "$",
            sampleCities = listOf("New York", "Austin", "Toronto", "Sao Paulo"),
            emoji = "AM"
        ),
        AreaPreset(
            id = "africa",
            label = "Africa",
            defaultCountry = "Kenya",
            currencySymbol = "KSh",
            sampleCities = listOf("Nairobi", "Lagos", "Cape Town", "Cairo"),
            emoji = "AF"
        ),
        AreaPreset(
            id = "apac",
            label = "Asia-Pacific",
            defaultCountry = "Singapore",
            currencySymbol = "$",
            sampleCities = listOf("Singapore", "Tokyo", "Sydney", "Jakarta"),
            emoji = "AP"
        ),
        AreaPreset(
            id = "global",
            label = "Global",
            defaultCountry = "Global",
            currencySymbol = "$",
            sampleCities = listOf("Remote", "Worldwide", "Online"),
            emoji = "GL"
        )
    )

    val roles: List<WorldRoleTemplate> = listOf(
        WorldRoleTemplate(
            id = "teacher",
            title = "Teacher & Educator",
            shortTitle = "Teacher",
            emoji = "🎓",
            category = RoleCategory.EDUCATION,
            tagline = "Classes, homework, parent updates, attendance & coaching batches.",
            accentHex = 0xFF38BDF8,
            roomTitleFormat = "Teachers & Classes • {AREA}",
            roomSubtitle = "Daily notices, homework, exam schedules & parent replies",
            mappedMemberRole = MemberRole.CREATOR,
            sampleTasks = listOf(
                "Share today's homework & study notes for {AREA} batch",
                "Send attendance summary to parents",
                "Prepare weekly revision quiz sheet"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Coaching Batch Enrollment ({AREA})",
                summary = "New term admission, study material kit, and weekly mock test series.",
                suggestedAmountUsd = 180,
                weeks = 12
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Daily Class & Homework Update",
                    body = "Hello Parents & Students ({AREA}), today we completed Chapter 4. Please review the notes and submit the practice questions by tomorrow morning. Reply here for any doubts."
                ),
                RoleMessageTemplate(
                    title = "Exam & PTM Reminder",
                    body = "Reminder ({AREA}): Parent-Teacher Meeting is scheduled this Saturday, 10:00 AM - 1:00 PM. Please bring the student progress notebook."
                ),
                RoleMessageTemplate(
                    title = "New Batch Admission Open",
                    body = "Admissions open in {AREA}! Small-batch guidance, weekly tests, and personal doubt-clearing sessions. Message us to reserve a demo class."
                )
            ),
            tags = listOf("school", "tuition", "tutor", "coaching", "professor", "academy", "education", "class")
        ),
        WorldRoleTemplate(
            id = "owner",
            title = "Business Owner & Founder",
            shortTitle = "Owner",
            emoji = "🏢",
            category = RoleCategory.BUSINESS,
            tagline = "Customers, staff updates, quotes, daily sales & growth pipeline.",
            accentHex = 0xFFF59E0B,
            roomTitleFormat = "Business Owners • {AREA}",
            roomSubtitle = "Client deals, team coordination, invoices & local growth",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Review daily orders & pending quotes in {AREA}",
                "Confirm supplier deliveries for tomorrow",
                "Follow up with top 5 repeat clients"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Annual Service Contract ({AREA})",
                summary = "End-to-end fulfillment, priority support, and monthly review.",
                suggestedAmountUsd = 1200,
                weeks = 4
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Welcome New Client",
                    body = "Welcome to our {AREA} business family! Your account is active and our team is ready to support your orders, custom quotes, and fast delivery."
                ),
                RoleMessageTemplate(
                    title = "Payment & Invoice Follow-Up",
                    body = "Hi! Friendly reminder regarding your open invoice from our {AREA} office. Please let us know if you need a revised copy or payment link."
                ),
                RoleMessageTemplate(
                    title = "Team Daily Standup",
                    body = "Good morning team ({AREA})! Please share today's 3 priorities, pending client follow-ups, and any blockers by 10:00 AM."
                )
            ),
            tags = listOf("owner", "founder", "ceo", "msme", "enterprise", "company", "manager", "business")
        ),
        WorldRoleTemplate(
            id = "distributor",
            title = "Distributor & Wholesaler",
            shortTitle = "Distributor",
            emoji = "📦",
            category = RoleCategory.BUSINESS,
            tagline = "Dealer network, bulk rate lists, dispatch tracking & stock alerts.",
            accentHex = 0xFF10F0A8,
            roomTitleFormat = "Distributor Network • {AREA}",
            roomSubtitle = "Stockists, dealers, bulk orders, rate sheets & route dispatch",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Publish updated wholesale rate list for {AREA} dealers",
                "Verify morning dispatch lorry & LR numbers",
                "Reconcile weekly credit ledger & restock fast movers"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Bulk Dealer Stock Order ({AREA})",
                summary = "Quarterly wholesale supply agreement with slab discount and route delivery.",
                suggestedAmountUsd = 2500,
                weeks = 2
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Fresh Stock & Rate List",
                    body = "Fresh stock arrived at our {AREA} depot! Updated wholesale slab rates are live. Reply with SKU + quantity to lock today's dispatch slot."
                ),
                RoleMessageTemplate(
                    title = "Dispatch & Tracking Confirmation",
                    body = "Your bulk order has been dispatched from {AREA} hub. Estimated arrival is tomorrow morning. Reply 'RECEIVED' after checking carton count."
                ),
                RoleMessageTemplate(
                    title = "New Dealer Onboarding",
                    body = "Looking for active dealers & retailers in {AREA}! Attractive margins, reliable supply, and fast reorder support via Sangam. Message your shop name & city."
                )
            ),
            tags = listOf("distributor", "destibuter", "wholesaler", "dealer", "stockist", "supply", "agency", "bulk")
        ),
        WorldRoleTemplate(
            id = "retailer",
            title = "Shopkeeper & Retailer",
            shortTitle = "Shopkeeper",
            emoji = "🛍️",
            category = RoleCategory.BUSINESS,
            tagline = "Local offers, order pickup, catalog updates & loyal shoppers.",
            accentHex = 0xFFFB7185,
            roomTitleFormat = "Local Store & Offers • {AREA}",
            roomSubtitle = "New arrivals, pickup orders, home delivery & festival deals",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Post new arrivals photo in {AREA} customer broadcast",
                "Pack afternoon home-delivery orders",
                "Check low-stock shelf items before closing"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Festival Bundle Order ({AREA})",
                summary = "Curated family/corporate gift bundle with same-day local delivery.",
                suggestedAmountUsd = 320,
                weeks = 1
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Today's Special Offer",
                    body = "Special offer at our {AREA} store today! Flat 15% off on featured combos. Reply with your list for quick pickup or doorstep delivery."
                ),
                RoleMessageTemplate(
                    title = "Order Ready for Pickup",
                    body = "Great news! Your order is packed and ready at our {AREA} counter. Swing by anytime before 9:00 PM or ask us to dispatch a rider."
                ),
                RoleMessageTemplate(
                    title = "Thank You & Feedback",
                    body = "Thank you for shopping local in {AREA}! We'd love to hear how you liked your purchase. Save our contact for instant reorders."
                )
            ),
            tags = listOf("shop", "retail", "kirana", "store", "boutique", "mart", "supermarket", "seller")
        ),
        WorldRoleTemplate(
            id = "student",
            title = "Student & Learner",
            shortTitle = "Student",
            emoji = "📚",
            category = RoleCategory.EDUCATION,
            tagline = "Study groups, exam prep, notes sharing & project collaboration.",
            accentHex = 0xFFA78BFA,
            roomTitleFormat = "Study Circle • {AREA}",
            roomSubtitle = "Shared notes, mock tests, projects & campus announcements",
            mappedMemberRole = MemberRole.EVERYDAY_USER,
            sampleTasks = listOf(
                "Revise key formulas for upcoming test",
                "Share group project slides with teammates",
                "Plan tomorrow's 2-hour focused study block"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Peer Project Sprint ({AREA})",
                summary = "Collaborative capstone submission, slide deck, and live demo prep.",
                suggestedAmountUsd = 40,
                weeks = 2
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Study Group Check-In",
                    body = "Hey everyone ({AREA})! Starting our 60-minute revision session at 7:00 PM. Drop the topics you want to solve together."
                ),
                RoleMessageTemplate(
                    title = "Notes Request",
                    body = "Hi! Could someone share today's lecture notes or solved examples from class? Happy to share my summary sheet in exchange!"
                ),
                RoleMessageTemplate(
                    title = "Project Task Split",
                    body = "Quick update for our project team: research slides are drafted. Let's review sections tomorrow evening and finalize formatting."
                )
            ),
            tags = listOf("student", "college", "university", "learner", "exam", "study", "school")
        ),
        WorldRoleTemplate(
            id = "doctor",
            title = "Healthcare & Clinic",
            shortTitle = "Healthcare",
            emoji = "🩺",
            category = RoleCategory.SERVICES,
            tagline = "Appointments, reminders, lab report alerts & wellness tips.",
            accentHex = 0xFF2DD4BF,
            roomTitleFormat = "Clinic & Wellness Desk • {AREA}",
            roomSubtitle = "Appointments, follow-ups, pharmacy desk & health camps",
            mappedMemberRole = MemberRole.CLIENT_PARTNER,
            sampleTasks = listOf(
                "Confirm tomorrow's appointment slots ({AREA})",
                "Send follow-up check-in reminders",
                "Verify essential clinic & pharmacy stock"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Annual Wellness Camp ({AREA})",
                summary = "Preventive checkup package for families, schools, and local offices.",
                suggestedAmountUsd = 650,
                weeks = 3
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Appointment Confirmation",
                    body = "Hello from our {AREA} clinic. Your consultation is confirmed for tomorrow. Please arrive 10 minutes early and carry previous reports if any."
                ),
                RoleMessageTemplate(
                    title = "Prescription & Refill Reminder",
                    body = "Gentle wellness reminder from our {AREA} desk: check if your regular prescription needs a refill or follow-up consultation this week."
                ),
                RoleMessageTemplate(
                    title = "Health Camp Invite",
                    body = "Community Health Checkup Camp in {AREA} this Sunday! Basic screening, nutrition tips, and Q&A desk open for all families."
                )
            ),
            tags = listOf("doctor", "clinic", "hospital", "pharmacy", "medical", "dentist", "nurse", "health", "wellness")
        ),
        WorldRoleTemplate(
            id = "farmer",
            title = "Farmer & Agri-Business",
            shortTitle = "Agriculture",
            emoji = "🌾",
            category = RoleCategory.BUSINESS,
            tagline = "Harvest updates, mandi prices, seeds, dairy & buyer coordination.",
            accentHex = 0xFF4ADE80,
            roomTitleFormat = "Farmers & Mandi • {AREA}",
            roomSubtitle = "Daily rates, crop care, weather notes & direct buyers",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Check today's mandi prices in {AREA}",
                "Confirm irrigation & fertilizer schedule",
                "Coordinate harvest transport with local buyers"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Direct Farm Produce Lot ({AREA})",
                summary = "Fresh seasonal produce supply directly from farm to buyer/retailer.",
                suggestedAmountUsd = 900,
                weeks = 1
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Fresh Harvest Available",
                    body = "Direct from our farm near {AREA}! Fresh grade-A harvest ready for pickup or bulk dispatch. Message for today's per-kg rate and sample photos."
                ),
                RoleMessageTemplate(
                    title = "Daily Rate Sharing",
                    body = "{AREA} Market Update: Share today's morning crop & dairy rates here so everyone stays informed before loading."
                ),
                RoleMessageTemplate(
                    title = "Equipment / Input Group Buy",
                    body = "Planning a combined order of quality seeds & organic inputs for {AREA} growers to save transport cost. Reply with required bags."
                )
            ),
            tags = listOf("farmer", "agriculture", "agri", "dairy", "mandi", "crop", "seeds", "farm")
        ),
        WorldRoleTemplate(
            id = "creator",
            title = "Creator & Freelancer",
            shortTitle = "Creator",
            emoji = "🎨",
            category = RoleCategory.TECH_CREATIVE,
            tagline = "Reels, brand deals, portfolios, client briefs & project milestones.",
            accentHex = 0xFFF472B6,
            roomTitleFormat = "Creators & Freelancers • {AREA}",
            roomSubtitle = "Collabs, reels, design critiques, briefs & client bookings",
            mappedMemberRole = MemberRole.CREATOR,
            sampleTasks = listOf(
                "Publish short reel & caption for {AREA} audience",
                "Deliver draft revisions to active client",
                "Send monthly pitch deck to 3 brands"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Brand Content & Reels Pack ({AREA})",
                summary = "4 high-impact short reels, 6 graphic posts, and monthly campaign report.",
                suggestedAmountUsd = 750,
                weeks = 4
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Collaboration Pitch",
                    body = "Hi! I'm a creator based in {AREA}. I'd love to collaborate on a fresh reel + showcase campaign tailored for local and global customers."
                ),
                RoleMessageTemplate(
                    title = "Draft Ready for Review",
                    body = "Your latest design/video draft is ready for feedback! Reply with any tweaks on copy, pacing, or colors so we can lock the final export."
                ),
                RoleMessageTemplate(
                    title = "Booking Availability",
                    body = "Bookings open for next month ({AREA} & remote)! Photography, short reels, branding, and web assets. Message your goal & timeline."
                )
            ),
            tags = listOf("creator", "freelancer", "designer", "photographer", "video", "editor", "influencer", "artist")
        ),
        WorldRoleTemplate(
            id = "engineer",
            title = "Engineer & Developer",
            shortTitle = "Engineer",
            emoji = "💻",
            category = RoleCategory.TECH_CREATIVE,
            tagline = "Sprints, code reviews, site inspections, deployments & specs.",
            accentHex = 0xFF60A5FA,
            roomTitleFormat = "Engineers & Builders • {AREA}",
            roomSubtitle = "Architecture, sprints, QA checks, site updates & releases",
            mappedMemberRole = MemberRole.TECH_LEAD,
            sampleTasks = listOf(
                "Review pull requests & unblock pending releases",
                "Audit security & backup checkpoints",
                "Document architecture updates for team"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Custom App & Web Build ({AREA})",
                summary = "Full-stack product engineering, QA automation, and cloud rollout.",
                suggestedAmountUsd = 3200,
                weeks = 6
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Release Notes Broadcast",
                    body = "New build is live ({AREA} & global)! Performance optimizations, bug fixes, and smoother workflows are rolled out. Reply if you spot any issue."
                ),
                RoleMessageTemplate(
                    title = "Site / Technical Check-In",
                    body = "Technical inspection complete. All core checks passed; two minor follow-up items are logged on our Sprint Board for completion tomorrow."
                ),
                RoleMessageTemplate(
                    title = "Project Discovery Call",
                    body = "Thanks for reaching out! Share your key goals, target deadline, and sample references so we can prepare a crisp engineering plan."
                )
            ),
            tags = listOf("engineer", "developer", "coder", "software", "civil", "electrical", "mechanical", "architect", "tech")
        ),
        WorldRoleTemplate(
            id = "realestate",
            title = "Real Estate & Builder",
            shortTitle = "Real Estate",
            emoji = "🏗️",
            category = RoleCategory.BUSINESS,
            tagline = "Property listings, site visits, rentals & buyer follow-ups.",
            accentHex = 0xFFEAB308,
            roomTitleFormat = "Property & Builders • {AREA}",
            roomSubtitle = "Verified listings, rentals, site visits & local projects",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Schedule weekend site visits in {AREA}",
                "Update sold/available inventory sheet",
                "Share floor plan brochures with new inquiries"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Commercial Lease / Sale ({AREA})",
                summary = "End-to-end property advisory, inspection, and paperwork coordination.",
                suggestedAmountUsd = 1800,
                weeks = 3
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "New Property Alert",
                    body = "New verified listing in {AREA}! Prime location, natural light, and ready possession. Reply 'VISIT' for floor plan & tour timing."
                ),
                RoleMessageTemplate(
                    title = "Site Visit Confirmation",
                    body = "Your site visit in {AREA} is confirmed! We'll share the exact landmark pin 30 minutes prior. Feel free to bring family or advisors."
                ),
                RoleMessageTemplate(
                    title = "Rental / Buyer Requirement",
                    body = "Share your budget, preferred locality in {AREA}, and BHK/office size. I'll send the top 3 matching options right away."
                )
            ),
            tags = listOf("real estate", "property", "broker", "builder", "contractor", "rent", "housing", "flat")
        ),
        WorldRoleTemplate(
            id = "logistics",
            title = "Transport & Delivery",
            shortTitle = "Logistics",
            emoji = "🚚",
            category = RoleCategory.SERVICES,
            tagline = "Route planning, pickup confirmations, fleet status & parcels.",
            accentHex = 0xFF34D399,
            roomTitleFormat = "Fleet & Delivery • {AREA}",
            roomSubtitle = "Routes, pickup alerts, cargo status & driver coordination",
            mappedMemberRole = MemberRole.CLIENT_PARTNER,
            sampleTasks = listOf(
                "Assign vehicles to morning {AREA} routes",
                "Confirm proof-of-delivery photos for completed trips",
                "Log fuel & maintenance schedule"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Monthly Delivery Contract ({AREA})",
                summary = "Dedicated local & regional dispatch with live status updates.",
                suggestedAmountUsd = 950,
                weeks = 4
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Pickup Scheduled",
                    body = "Driver assigned for your pickup in {AREA}! Vehicle reaches shortly. Please keep packages labeled with recipient phone & city."
                ),
                RoleMessageTemplate(
                    title = "Out for Delivery",
                    body = "Your shipment is out for delivery in {AREA} today. Kindly ensure someone is available to receive and sign off."
                ),
                RoleMessageTemplate(
                    title = "Fleet Capacity Open",
                    body = "Available cargo space heading out from {AREA} tomorrow morning! Message weight, destination, and pickup time to book."
                )
            ),
            tags = listOf("driver", "delivery", "transport", "logistics", "courier", "fleet", "truck", "shipping")
        ),
        WorldRoleTemplate(
            id = "hospitality",
            title = "Food & Hospitality",
            shortTitle = "Hospitality",
            emoji = "🍽️",
            category = RoleCategory.SERVICES,
            tagline = "Menus, table bookings, tiffins, catering & guest hospitality.",
            accentHex = 0xFFFB923C,
            roomTitleFormat = "Food & Catering • {AREA}",
            roomSubtitle = "Daily menus, bookings, catering orders & kitchen notes",
            mappedMemberRole = MemberRole.BUSINESS_OWNER,
            sampleTasks = listOf(
                "Post today's fresh menu & combos for {AREA}",
                "Confirm weekend event catering headcount",
                "Check fresh ingredient prep list"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Event Catering Package ({AREA})",
                summary = "Custom menu, live counter service, and full setup for 80+ guests.",
                suggestedAmountUsd = 1400,
                weeks = 2
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Today's Fresh Menu",
                    body = "Freshly prepared today in {AREA}! Check out our daily specials & family meal boxes. Reply with count + delivery slot before 12:30 PM."
                ),
                RoleMessageTemplate(
                    title = "Booking Confirmed",
                    body = "Your table/catering booking in {AREA} is confirmed! We look forward to hosting you warmly. Reply for any dietary preferences."
                ),
                RoleMessageTemplate(
                    title = "Event Catering Inquiry",
                    body = "Planning a wedding, office lunch, or birthday in {AREA}? Share guest count, date, and cuisine preference for a custom menu quote."
                )
            ),
            tags = listOf("chef", "food", "restaurant", "cafe", "hotel", "catering", "bakery", "tiffin", "hospitality")
        ),
        WorldRoleTemplate(
            id = "finance",
            title = "Accountant & Finance",
            shortTitle = "Finance",
            emoji = "📊",
            category = RoleCategory.BUSINESS,
            tagline = "Tax deadlines, billing reminders, bookkeeping & advisory.",
            accentHex = 0xFF818CF8,
            roomTitleFormat = "Finance & Tax Desk • {AREA}",
            roomSubtitle = "Deadlines, invoices, audit checklists & client advisory",
            mappedMemberRole = MemberRole.CLIENT_PARTNER,
            sampleTasks = listOf(
                "Send monthly filing reminders to {AREA} clients",
                "Reconcile weekly sales & expense entries",
                "Review upcoming tax deadline calendar"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Annual Accounting Retainer ({AREA})",
                summary = "Monthly bookkeeping, tax compliance, and quarterly growth summary.",
                suggestedAmountUsd = 850,
                weeks = 4
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Filing Deadline Reminder",
                    body = "Friendly reminder ({AREA}): Monthly return documents are due in 3 days. Please upload purchase & sales invoices to avoid late fees."
                ),
                RoleMessageTemplate(
                    title = "Statement Ready",
                    body = "Your monthly financial summary is ready for review. Reply to schedule a quick 15-minute call to walk through key insights."
                ),
                RoleMessageTemplate(
                    title = "Document Checklist",
                    body = "To start your filing smoothly, please send: 1) Bank statement 2) Sales/expense register 3) Previous return copy."
                )
            ),
            tags = listOf("accountant", "finance", "tax", "gst", "ca", "audit", "banking", "insurance", "advisory")
        ),
        WorldRoleTemplate(
            id = "artisan",
            title = "Maker & Technician",
            shortTitle = "Technician",
            emoji = "🔧",
            category = RoleCategory.SERVICES,
            tagline = "Repair visits, service estimates, custom tailoring & craftwork.",
            accentHex = 0xFF38BDF8,
            roomTitleFormat = "Local Services & Makers • {AREA}",
            roomSubtitle = "Electricians, plumbers, mechanics, tailors & repair bookings",
            mappedMemberRole = MemberRole.CLIENT_PARTNER,
            sampleTasks = listOf(
                "Confirm afternoon service calls in {AREA}",
                "List spare parts needed for pending repairs",
                "Send completed-job warranty notes"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Maintenance & Service Plan ({AREA})",
                summary = "Quarterly preventive inspection, cleaning, and priority repair calls.",
                suggestedAmountUsd = 220,
                weeks = 2
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Technician Visit Window",
                    body = "Hi! Our technician will reach your {AREA} address between 2:00 PM - 3:30 PM today. Please reply if you need a different time slot."
                ),
                RoleMessageTemplate(
                    title = "Job Estimate",
                    body = "Estimated cost after inspection: parts + labor clearly itemized with zero hidden charges. Reply 'APPROVE' to begin work right away."
                ),
                RoleMessageTemplate(
                    title = "Work Completed",
                    body = "Your service job in {AREA} is complete & tested! Keep this message for warranty reference and reach out anytime you need support."
                )
            ),
            tags = listOf("electrician", "plumber", "mechanic", "tailor", "carpenter", "repair", "salon", "technician", "maker")
        ),
        WorldRoleTemplate(
            id = "community",
            title = "Community & NGO Leader",
            shortTitle = "Community",
            emoji = "🤝",
            category = RoleCategory.COMMUNITY,
            tagline = "Neighborhood notices, volunteer drives, events & safety alerts.",
            accentHex = 0xFF22D3EE,
            roomTitleFormat = "Community Circle • {AREA}",
            roomSubtitle = "Local events, volunteering, society notices & neighborhood help",
            mappedMemberRole = MemberRole.FRIEND_FAMILY,
            sampleTasks = listOf(
                "Publish weekend event poster for {AREA}",
                "Coordinate volunteer shift roster",
                "Share emergency helpline & local updates"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Community Drive & Event ({AREA})",
                summary = "Local awareness camp, volunteer kits, and transparent fund tracking.",
                suggestedAmountUsd = 500,
                weeks = 3
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Neighborhood Notice",
                    body = "Community Update ({AREA}): Our monthly gathering is this Sunday at 9:30 AM. All residents & volunteers are warmly invited!"
                ),
                RoleMessageTemplate(
                    title = "Volunteer Call",
                    body = "We're organizing a clean-up & support drive in {AREA}. Reply 'COUNT ME IN' with your available hour slot!"
                ),
                RoleMessageTemplate(
                    title = "Event Thank You",
                    body = "Huge thank you to every neighbor and volunteer in {AREA} who showed up and contributed! Photos & highlights are posted inside our Updates tab."
                )
            ),
            tags = listOf("community", "ngo", "volunteer", "society", "event", "welfare", "leader", "charity", "club")
        ),
        WorldRoleTemplate(
            id = "family",
            title = "Family & Everyday",
            shortTitle = "Family",
            emoji = "🏠",
            category = RoleCategory.COMMUNITY,
            tagline = "Home plans, trips, memories, celebrations & daily check-ins.",
            accentHex = 0xFFC084FC,
            roomTitleFormat = "Family & Friends • {AREA}",
            roomSubtitle = "Everyday chats, celebrations, photos, plans & group calls",
            mappedMemberRole = MemberRole.FRIEND_FAMILY,
            sampleTasks = listOf(
                "Plan weekend dinner / family outing in {AREA}",
                "Share recent photos & memories in Updates",
                "Organize upcoming birthday or festival list"
            ),
            sampleDeal = RoleDealTemplate(
                title = "Family Trip & Celebration ({AREA})",
                summary = "Shared itinerary, stay bookings, and budget checklist for everyone.",
                suggestedAmountUsd = 450,
                weeks = 3
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Weekend Plan",
                    body = "Hey everyone! Thinking of a relaxed get-together in {AREA} this Sunday evening. Vote for your favorite spot & time!"
                ),
                RoleMessageTemplate(
                    title = "Warm Check-In",
                    body = "Just checking in on everyone today! Hope your week is going smoothly. Hop on a quick group call tonight whenever you're free."
                ),
                RoleMessageTemplate(
                    title = "Celebration Invite",
                    body = "You're invited to celebrate together with us in {AREA}! Save the date, bring your smiles, and let us know if you need directions."
                )
            ),
            tags = listOf("family", "friends", "home", "personal", "everyday", "parent", "homemaker", "citizen")
        )
    )

    fun roleById(id: String): WorldRoleTemplate =
        roles.firstOrNull { it.id == id } ?: roles.first { it.id == "owner" }

    fun presetById(id: String): AreaPreset =
        areaPresets.firstOrNull { it.id == id } ?: areaPresets.first()

    fun formatForArea(text: String, areaLabel: String): String =
        text.replace("{AREA}", areaLabel.ifBlank { "Your Area" })

    fun searchRoles(query: String, category: RoleCategory = RoleCategory.ALL): List<WorldRoleTemplate> {
        val q = query.trim().lowercase()
        return roles.filter { role ->
            val catOk = category == RoleCategory.ALL || role.category == category
            val qOk = q.isEmpty() ||
                role.title.lowercase().contains(q) ||
                role.tagline.lowercase().contains(q) ||
                role.tags.any { it.contains(q) } ||
                role.templates.any { it.title.lowercase().contains(q) || it.body.lowercase().contains(q) }
            catOk && qOk
        }
    }

    fun buildCustomRoleTemplate(customTitle: String, areaLabel: String): WorldRoleTemplate {
        val clean = customTitle.trim().ifEmpty { "Local Member" }
        return WorldRoleTemplate(
            id = "custom",
            title = clean,
            shortTitle = clean.take(14),
            emoji = "🌟",
            category = RoleCategory.COMMUNITY,
            tagline = "Your custom role connected to people and opportunities in $areaLabel.",
            accentHex = 0xFF10F0A8,
            roomTitleFormat = "$clean • {AREA}",
            roomSubtitle = "Custom role hub for collaboration, updates & local networking",
            mappedMemberRole = MemberRole.EVERYDAY_USER,
            sampleTasks = listOf(
                "Publish an introduction post as $clean in {AREA}",
                "Connect with 3 local partners or learners in {AREA}",
                "Set weekly priorities & follow-ups"
            ),
            sampleDeal = RoleDealTemplate(
                title = "$clean Service Proposal ({AREA})",
                summary = "Tailored collaboration plan and clear deliverables for your local area.",
                suggestedAmountUsd = 350,
                weeks = 2
            ),
            templates = listOf(
                RoleMessageTemplate(
                    title = "Introduction",
                    body = "Hello {AREA}! I'm connecting on Sangam as a $clean. Reach out anytime for collaborations, questions, or local referrals."
                ),
                RoleMessageTemplate(
                    title = "Quick Update",
                    body = "Sharing a quick update from our {AREA} $clean desk: open for new requests and community partnerships this week."
                )
            ),
            tags = listOf(clean.lowercase(), "custom", "global")
        )
    }
}
