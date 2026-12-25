package com.example.directory

enum class ProfessionalSector(val label: String, val dashboardHint: String) {
    BUSINESS_COMMERCE("Business & Commerce", "Deals pipeline, distributor orders, GST quotes & storefront analytics"),
    EDUCATION("Education", "Classrooms, lesson plans, student inquiries & tutorial reels"),
    SKILLED_SERVICES("Skilled Professionals & Services", "Local job requests, service quotes, bookings & before/after reels"),
    CORPORATE_EMPLOYMENT("Corporate & Employment", "Hiring board, recruiter outreach, portfolio & team workflows"),
    HEALTHCARE_OTHER("Healthcare & Other Services", "Appointment scheduling, verified service notices & patient education")
}

data class ProfessionalOccupation(
    val id: String,
    val title: String,
    val sector: ProfessionalSector,
    val defaultTools: List<String>
)

data class DemoProfessionalProfile(
    val id: String,
    val displayName: String,
    val occupation: String,
    val sector: ProfessionalSector,
    val company: String,
    val location: String,
    val skills: List<String>,
    val isDemo: Boolean = true,
    val verifiedReal: Boolean = false
)

data class DemoReelCategory(
    val id: String,
    val title: String,
    val sector: ProfessionalSector,
    val summary: String,
    val isDemo: Boolean = true
)

/**
 * Universal 5-Sector Professional Connectivity Catalog + clearly labeled DEMO profiles & reels.
 * Demo entries are NEVER mixed with real financial records and NEVER presented as verified real users.
 */
object ProfessionalDirectory {
    val occupations: List<ProfessionalOccupation> = listOf(
        // A. Business & Commerce
        ProfessionalOccupation("biz_owner", "Business Owner", ProfessionalSector.BUSINESS_COMMERCE, listOf("Deals", "UPI Quotes", "CRM")),
        ProfessionalOccupation("entrepreneur", "Entrepreneur / Startup", ProfessionalSector.BUSINESS_COMMERCE, listOf("Pitch Deck", "CRM", "AI Studio")),
        ProfessionalOccupation("director_ceo", "Company Director / CEO", ProfessionalSector.BUSINESS_COMMERCE, listOf("Analytics", "Team Rooms", "Admin")),
        ProfessionalOccupation("manager", "Manager", ProfessionalSector.BUSINESS_COMMERCE, listOf("Sprint Tasks", "Approvals", "Reports")),
        ProfessionalOccupation("retailer", "Shop Owner / Retailer", ProfessionalSector.BUSINESS_COMMERCE, listOf("Catalog", "UPI QR", "Broadcast")),
        ProfessionalOccupation("wholesaler", "Wholesaler", ProfessionalSector.BUSINESS_COMMERCE, listOf("Bulk Orders", "GST Quotes", "Dealer Map")),
        ProfessionalOccupation("distributor", "Distributor / Dealer", ProfessionalSector.BUSINESS_COMMERCE, listOf("Dealer Network", "Route Map", "Orders")),
        ProfessionalOccupation("manufacturer", "Manufacturer / Supplier", ProfessionalSector.BUSINESS_COMMERCE, listOf("MOQ Quotes", "Inventory", "Exports")),
        ProfessionalOccupation("importer_exporter", "Importer / Exporter", ProfessionalSector.BUSINESS_COMMERCE, listOf("Trade Docs", "FX Notes", "Global Chat")),
        ProfessionalOccupation("sales_mkt", "Sales & Marketing Pro", ProfessionalSector.BUSINESS_COMMERCE, listOf("Leads", "Reels", "Campaigns")),
        // B. Education
        ProfessionalOccupation("school_owner", "School Owner / Admin", ProfessionalSector.EDUCATION, listOf("Notices", "Parent Rooms", "Schedules")),
        ProfessionalOccupation("teacher", "School Teacher / Tutor", ProfessionalSector.EDUCATION, listOf("Lesson Reels", "Student Q&A", "Notes")),
        ProfessionalOccupation("professor", "College Professor", ProfessionalSector.EDUCATION, listOf("Research", "Lectures", "Seminars")),
        ProfessionalOccupation("coaching", "Coaching Centre Owner", ProfessionalSector.EDUCATION, listOf("Batches", "Fee Alerts", "Study Packs")),
        ProfessionalOccupation("student", "Student", ProfessionalSector.EDUCATION, listOf("Study Groups", "Career Guidance", "AI Tutor")),
        ProfessionalOccupation("edu_consultant", "Educational Consultant", ProfessionalSector.EDUCATION, listOf("Counseling", "Checklists", "Webinars")),
        // C. Skilled Professionals & Services
        ProfessionalOccupation("plumber", "Plumber", ProfessionalSector.SKILLED_SERVICES, listOf("Service Requests", "Area Map", "Quick Quote")),
        ProfessionalOccupation("electrician", "Electrician", ProfessionalSector.SKILLED_SERVICES, listOf("Safety Check", "Jobs", "Estimates")),
        ProfessionalOccupation("carpenter", "Carpenter", ProfessionalSector.SKILLED_SERVICES, listOf("Portfolio Reels", "Measurements", "Orders")),
        ProfessionalOccupation("mechanic", "Mechanic / Technician", ProfessionalSector.SKILLED_SERVICES, listOf("Diagnostics", "Parts Log", "Bookings")),
        ProfessionalOccupation("housekeeper", "Housekeeping / Cleaning", ProfessionalSector.SKILLED_SERVICES, listOf("Schedules", "Checklists", "Clients")),
        ProfessionalOccupation("painter", "Painter / Construction", ProfessionalSector.SKILLED_SERVICES, listOf("Site Photos", "Material Quote", "Teams")),
        ProfessionalOccupation("architect", "Architect / Interior Designer", ProfessionalSector.SKILLED_SERVICES, listOf("Floor Plans", "Moodboards", "Reviews")),
        ProfessionalOccupation("delivery", "Delivery / Logistics Pro", ProfessionalSector.SKILLED_SERVICES, listOf("Route Map", "POD Photos", "Updates")),
        // D. Corporate & Employment
        ProfessionalOccupation("employee", "Employee", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Tasks", "Team Chat", "Growth")),
        ProfessionalOccupation("employer", "Employer", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Hiring", "Onboarding", "Policies")),
        ProfessionalOccupation("hr_recruiter", "HR / Recruiter", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Job Posts", "Interviews", "Shortlist")),
        ProfessionalOccupation("freelancer", "Freelancer / Consultant", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Invoices", "Portfolio", "Clients")),
        ProfessionalOccupation("developer", "Software Developer", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Code Snippets", "Reviews", "AI Pro")),
        ProfessionalOccupation("designer", "Designer", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Design Vault", "Feedback", "Reels")),
        ProfessionalOccupation("accountant", "Accountant", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("GST Helper", "Doc Vault", "Audit")),
        ProfessionalOccupation("legal", "Legal Professional", ProfessionalSector.CORPORATE_EMPLOYMENT, listOf("Compliance", "Agreements", "Encrypted Chat")),
        // E. Healthcare & Other Services
        ProfessionalOccupation("doctor", "Doctor / Clinic", ProfessionalSector.HEALTHCARE_OTHER, listOf("Appointments", "Care Notes", "Alerts")),
        ProfessionalOccupation("pharmacist", "Pharmacist", ProfessionalSector.HEALTHCARE_OTHER, listOf("Stock Alerts", "Supplier Chat", "Guides")),
        ProfessionalOccupation("fitness", "Fitness Trainer", ProfessionalSector.HEALTHCARE_OTHER, listOf("Workout Reels", "Plans", "Check-ins")),
        ProfessionalOccupation("event_org", "Event Organizer", ProfessionalSector.HEALTHCARE_OTHER, listOf("Vendors", "Schedules", "Media")),
        ProfessionalOccupation("travel_hosp", "Travel / Hospitality Pro", ProfessionalSector.HEALTHCARE_OTHER, listOf("Itineraries", "Bookings", "Support")),
        ProfessionalOccupation("agri", "Agricultural Professional", ProfessionalSector.HEALTHCARE_OTHER, listOf("Crop Guides", "Market Links", "Local Map"))
    )

    val demoProfiles: List<DemoProfessionalProfile> = listOf(
        DemoProfessionalProfile("demo_1", "DEMO • Aarav Mehta", "Distributor / Dealer", ProfessionalSector.BUSINESS_COMMERCE, "Mehta Trade Links (Sample)", "Surat, Gujarat", listOf("Wholesale", "FMCG", "Supply Chain")),
        DemoProfessionalProfile("demo_2", "DEMO • Priya Nair", "School Teacher / Tutor", ProfessionalSector.EDUCATION, "Greenfield Academy (Sample)", "Kochi, Kerala", listOf("Mathematics", "STEM Reels", "Exam Prep")),
        DemoProfessionalProfile("demo_3", "DEMO • Rohan Kulkarni", "Electrician", ProfessionalSector.SKILLED_SERVICES, "VoltSafe Home Services (Sample)", "Pune, Maharashtra", listOf("Wiring", "Solar Setup", "Safety Audits")),
        DemoProfessionalProfile("demo_4", "DEMO • Ananya Sharma", "HR / Recruiter", ProfessionalSector.CORPORATE_EMPLOYMENT, "Horizon Talent (Sample)", "Bengaluru, Karnataka", listOf("Tech Hiring", "Onboarding", "Career Guidance")),
        DemoProfessionalProfile("demo_5", "DEMO • Dr. Vikram Patel", "Doctor / Clinic", ProfessionalSector.HEALTHCARE_OTHER, "CarePlus Clinic (Sample)", "Ahmedabad, Gujarat", listOf("General Care", "Wellness Tips", "Tele-Consult")),
        DemoProfessionalProfile("demo_6", "DEMO • Neha Verma", "Architect / Interior Designer", ProfessionalSector.SKILLED_SERVICES, "CalmSpace Studio (Sample)", "Jaipur, Rajasthan", listOf("Modern Interiors", "3D Layouts", "Sustainable Homes"))
    )

    val demoReelCategories: List<DemoReelCategory> = listOf(
        DemoReelCategory("dr_biz", "Business Reels", ProfessionalSector.BUSINESS_COMMERCE, "DEMO product launches & wholesale distribution workflows"),
        DemoReelCategory("dr_edu", "Educational Reels", ProfessionalSector.EDUCATION, "DEMO micro-lessons & exam guidance clips"),
        DemoReelCategory("dr_prod", "Product Demonstrations", ProfessionalSector.BUSINESS_COMMERCE, "DEMO unboxing & quality inspection showcases"),
        DemoReelCategory("dr_skill", "Professional Skills", ProfessionalSector.CORPORATE_EMPLOYMENT, "DEMO communication & leadership techniques"),
        DemoReelCategory("dr_tut", "Tutorials", ProfessionalSector.EDUCATION, "DEMO step-by-step how-to guides"),
        DemoReelCategory("dr_srv", "Service Demonstrations", ProfessionalSector.SKILLED_SERVICES, "DEMO electrical, plumbing & interior projects"),
        DemoReelCategory("dr_tech", "Technology Videos", ProfessionalSector.CORPORATE_EMPLOYMENT, "DEMO mobile productivity & security tips"),
        DemoReelCategory("dr_car", "Career Guidance", ProfessionalSector.CORPORATE_EMPLOYMENT, "DEMO interview prep & resume clinics"),
        DemoReelCategory("dr_ind", "Industry Demonstrations", ProfessionalSector.HEALTHCARE_OTHER, "DEMO healthcare, hospitality & agriculture insights")
    )

    fun searchProfiles(query: String, sector: ProfessionalSector? = null): List<DemoProfessionalProfile> {
        val q = query.trim().lowercase()
        return demoProfiles.filter { p ->
            (sector == null || p.sector == sector) &&
                (q.isEmpty() ||
                    p.displayName.lowercase().contains(q) ||
                    p.occupation.lowercase().contains(q) ||
                    p.company.lowercase().contains(q) ||
                    p.location.lowercase().contains(q) ||
                    p.sector.label.lowercase().contains(q) ||
                    p.skills.any { it.lowercase().contains(q) })
        }
    }

    fun searchOccupations(query: String, sector: ProfessionalSector? = null): List<ProfessionalOccupation> {
        val q = query.trim().lowercase()
        return occupations.filter { o ->
            (sector == null || o.sector == sector) &&
                (q.isEmpty() || o.title.lowercase().contains(q) || o.sector.label.lowercase().contains(q) || o.defaultTools.any { it.lowercase().contains(q) })
        }
    }
}
