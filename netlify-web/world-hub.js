// Sangam Universal World Hub — All 16 Global Roles, Custom Role Builder & Area Personalization
// Exact parity with Android UniversalCatalog.kt & WorldHubSection.kt

const WORLD_AREA_PRESETS = [
  { id: "india", label: "India", country: "India", currency: "₹", cities: ["Surat", "Ahmedabad", "Mumbai", "Delhi", "Bengaluru", "Pune", "Jaipur", "Hyderabad"], code: "IN" },
  { id: "south_asia", label: "South Asia", country: "Nepal", currency: "Rs", cities: ["Kathmandu", "Dhaka", "Colombo", "Pokhara"], code: "SA" },
  { id: "middle_east", label: "Middle East", country: "UAE", currency: "AED", cities: ["Dubai", "Abu Dhabi", "Riyadh", "Doha"], code: "ME" },
  { id: "europe", label: "Europe", country: "United Kingdom", currency: "£", cities: ["London", "Manchester", "Berlin", "Paris"], code: "EU" },
  { id: "americas", label: "Americas", country: "United States", currency: "$", cities: ["New York", "Austin", "Toronto", "Sao Paulo"], code: "AM" },
  { id: "africa", label: "Africa", country: "Kenya", currency: "KSh", cities: ["Nairobi", "Lagos", "Cape Town", "Cairo"], code: "AF" },
  { id: "apac", label: "Asia-Pacific", country: "Singapore", currency: "$", cities: ["Singapore", "Tokyo", "Sydney", "Jakarta"], code: "AP" },
  { id: "global", label: "Global", country: "Global", currency: "$", cities: ["Remote", "Worldwide", "Online"], code: "GL" }
];

const WORLD_CATEGORIES = [
  { id: "all", label: "All" },
  { id: "education", label: "Education" },
  { id: "business", label: "Business & Trade" },
  { id: "services", label: "Services & Health" },
  { id: "tech", label: "Tech & Creators" },
  { id: "community", label: "Community & Home" }
];

const WORLD_ROLES = [
  {
    id: "teacher", title: "Teacher & Educator", shortTitle: "Teacher", emoji: "🎓", category: "education", accent: "#38BDF8",
    tagline: "Classes, homework, parent updates, attendance & coaching batches.",
    roomFormat: "Teachers & Classes • {AREA}",
    tasks: ["Share today's homework & study notes for {AREA} batch", "Send attendance summary to parents", "Prepare weekly revision quiz sheet"],
    deal: { title: "Coaching Batch Enrollment ({AREA})", amount: 180 },
    tags: ["school", "tuition", "tutor", "coaching", "professor", "academy", "education", "class"],
    templates: [
      { title: "Daily Class & Homework Update", body: "Hello Parents & Students ({AREA}), today we completed Chapter 4. Please review the notes and submit the practice questions by tomorrow morning. Reply here for any doubts." },
      { title: "Exam & PTM Reminder", body: "Reminder ({AREA}): Parent-Teacher Meeting is scheduled this Saturday, 10:00 AM - 1:00 PM. Please bring the student progress notebook." },
      { title: "New Batch Admission Open", body: "Admissions open in {AREA}! Small-batch guidance, weekly tests, and personal doubt-clearing sessions. Message us to reserve a demo class." }
    ]
  },
  {
    id: "owner", title: "Business Owner & Founder", shortTitle: "Owner", emoji: "🏢", category: "business", accent: "#F59E0B",
    tagline: "Customers, staff updates, quotes, daily sales & growth pipeline.",
    roomFormat: "Business Owners • {AREA}",
    tasks: ["Review daily orders & pending quotes in {AREA}", "Confirm supplier deliveries for tomorrow", "Follow up with top 5 repeat clients"],
    deal: { title: "Annual Service Contract ({AREA})", amount: 1200 },
    tags: ["owner", "founder", "ceo", "msme", "enterprise", "company", "manager", "business"],
    templates: [
      { title: "Welcome New Client", body: "Welcome to our {AREA} business family! Your account is active and our team is ready to support your orders, custom quotes, and fast delivery." },
      { title: "Payment & Invoice Follow-Up", body: "Hi! Friendly reminder regarding your open invoice from our {AREA} office. Please let us know if you need a revised copy or payment link." },
      { title: "Team Daily Standup", body: "Good morning team ({AREA})! Please share today's 3 priorities, pending client follow-ups, and any blockers by 10:00 AM." }
    ]
  },
  {
    id: "distributor", title: "Distributor & Wholesaler", shortTitle: "Distributor", emoji: "📦", category: "business", accent: "#10F0A8",
    tagline: "Dealer network, bulk rate lists, dispatch tracking & stock alerts.",
    roomFormat: "Distributor Network • {AREA}",
    tasks: ["Publish updated wholesale rate list for {AREA} dealers", "Verify morning dispatch lorry & LR numbers", "Reconcile weekly credit ledger & restock fast movers"],
    deal: { title: "Bulk Dealer Stock Order ({AREA})", amount: 2500 },
    tags: ["distributor", "destibuter", "wholesaler", "dealer", "stockist", "supply", "agency", "bulk"],
    templates: [
      { title: "Fresh Stock & Rate List", body: "Fresh stock arrived at our {AREA} depot! Updated wholesale slab rates are live. Reply with SKU + quantity to lock today's dispatch slot." },
      { title: "Dispatch & Tracking Confirmation", body: "Your bulk order has been dispatched from {AREA} hub. Estimated arrival is tomorrow morning. Reply 'RECEIVED' after checking carton count." },
      { title: "New Dealer Onboarding", body: "Looking for active dealers & retailers in {AREA}! Attractive margins, reliable supply, and fast reorder support via Sangam. Message your shop name & city." }
    ]
  },
  {
    id: "retailer", title: "Shopkeeper & Retailer", shortTitle: "Shopkeeper", emoji: "🛍️", category: "business", accent: "#FB7185",
    tagline: "Local offers, order pickup, catalog updates & loyal shoppers.",
    roomFormat: "Local Store & Offers • {AREA}",
    tasks: ["Post new arrivals photo in {AREA} customer broadcast", "Pack afternoon home-delivery orders", "Check low-stock shelf items before closing"],
    deal: { title: "Festival Bundle Order ({AREA})", amount: 320 },
    tags: ["shop", "retail", "kirana", "store", "boutique", "mart", "supermarket", "seller"],
    templates: [
      { title: "Today's Special Offer", body: "Special offer at our {AREA} store today! Flat 15% off on featured combos. Reply with your list for quick pickup or doorstep delivery." },
      { title: "Order Ready for Pickup", body: "Great news! Your order is packed and ready at our {AREA} counter. Swing by anytime before 9:00 PM or ask us to dispatch a rider." },
      { title: "Thank You & Feedback", body: "Thank you for shopping local in {AREA}! We'd love to hear how you liked your purchase. Save our contact for instant reorders." }
    ]
  },
  {
    id: "student", title: "Student & Learner", shortTitle: "Student", emoji: "📚", category: "education", accent: "#A78BFA",
    tagline: "Study groups, exam prep, notes sharing & project collaboration.",
    roomFormat: "Study Circle • {AREA}",
    tasks: ["Revise key formulas for upcoming test", "Share group project slides with teammates", "Plan tomorrow's 2-hour focused study block"],
    deal: { title: "Peer Project Sprint ({AREA})", amount: 40 },
    tags: ["student", "college", "university", "learner", "exam", "study", "school"],
    templates: [
      { title: "Study Group Check-In", body: "Hey everyone ({AREA})! Starting our 60-minute revision session at 7:00 PM. Drop the topics you want to solve together." },
      { title: "Notes Request", body: "Hi! Could someone share today's lecture notes or solved examples from class? Happy to share my summary sheet in exchange!" },
      { title: "Project Task Split", body: "Quick update for our project team: research slides are drafted. Let's review sections tomorrow evening and finalize formatting." }
    ]
  },
  {
    id: "doctor", title: "Healthcare & Clinic", shortTitle: "Healthcare", emoji: "🩺", category: "services", accent: "#2DD4BF",
    tagline: "Appointments, reminders, lab report alerts & wellness tips.",
    roomFormat: "Clinic & Wellness Desk • {AREA}",
    tasks: ["Confirm tomorrow's appointment slots ({AREA})", "Send follow-up check-in reminders", "Verify essential clinic & pharmacy stock"],
    deal: { title: "Annual Wellness Camp ({AREA})", amount: 650 },
    tags: ["doctor", "clinic", "hospital", "pharmacy", "medical", "dentist", "nurse", "health", "wellness"],
    templates: [
      { title: "Appointment Confirmation", body: "Hello from our {AREA} clinic. Your consultation is confirmed for tomorrow. Please arrive 10 minutes early and carry previous reports if any." },
      { title: "Prescription & Refill Reminder", body: "Gentle wellness reminder from our {AREA} desk: check if your regular prescription needs a refill or follow-up consultation this week." },
      { title: "Health Camp Invite", body: "Community Health Checkup Camp in {AREA} this Sunday! Basic screening, nutrition tips, and Q&A desk open for all families." }
    ]
  },
  {
    id: "farmer", title: "Farmer & Agri-Business", shortTitle: "Agriculture", emoji: "🌾", category: "business", accent: "#4ADE80",
    tagline: "Harvest updates, mandi prices, seeds, dairy & buyer coordination.",
    roomFormat: "Farmers & Mandi • {AREA}",
    tasks: ["Check today's mandi prices in {AREA}", "Confirm irrigation & fertilizer schedule", "Coordinate harvest transport with local buyers"],
    deal: { title: "Direct Farm Produce Lot ({AREA})", amount: 900 },
    tags: ["farmer", "agriculture", "agri", "dairy", "mandi", "crop", "seeds", "farm"],
    templates: [
      { title: "Fresh Harvest Available", body: "Direct from our farm near {AREA}! Fresh grade-A harvest ready for pickup or bulk dispatch. Message for today's per-kg rate and sample photos." },
      { title: "Daily Rate Sharing", body: "{AREA} Market Update: Share today's morning crop & dairy rates here so everyone stays informed before loading." },
      { title: "Equipment / Input Group Buy", body: "Planning a combined order of quality seeds & organic inputs for {AREA} growers to save transport cost. Reply with required bags." }
    ]
  },
  {
    id: "creator", title: "Creator & Freelancer", shortTitle: "Creator", emoji: "🎨", category: "tech", accent: "#F472B6",
    tagline: "Reels, brand deals, portfolios, client briefs & project milestones.",
    roomFormat: "Creators & Freelancers • {AREA}",
    tasks: ["Publish short reel & caption for {AREA} audience", "Deliver draft revisions to active client", "Send monthly pitch deck to 3 brands"],
    deal: { title: "Brand Content & Reels Pack ({AREA})", amount: 750 },
    tags: ["creator", "freelancer", "designer", "photographer", "video", "editor", "influencer", "artist"],
    templates: [
      { title: "Collaboration Pitch", body: "Hi! I'm a creator based in {AREA}. I'd love to collaborate on a fresh reel + showcase campaign tailored for local and global customers." },
      { title: "Draft Ready for Review", body: "Your latest design/video draft is ready for feedback! Reply with any tweaks on copy, pacing, or colors so we can lock the final export." },
      { title: "Booking Availability", body: "Bookings open for next month ({AREA} & remote)! Photography, short reels, branding, and web assets. Message your goal & timeline." }
    ]
  },
  {
    id: "engineer", title: "Engineer & Developer", shortTitle: "Engineer", emoji: "💻", category: "tech", accent: "#60A5FA",
    tagline: "Sprints, code reviews, site inspections, deployments & specs.",
    roomFormat: "Engineers & Builders • {AREA}",
    tasks: ["Review pull requests & unblock pending releases", "Audit security & backup checkpoints", "Document architecture updates for team"],
    deal: { title: "Custom App & Web Build ({AREA})", amount: 3200 },
    tags: ["engineer", "developer", "coder", "software", "civil", "electrical", "mechanical", "architect", "tech"],
    templates: [
      { title: "Release Notes Broadcast", body: "New build is live ({AREA} & global)! Performance optimizations, bug fixes, and smoother workflows are rolled out. Reply if you spot any issue." },
      { title: "Site / Technical Check-In", body: "Technical inspection complete. All core checks passed; two minor follow-up items are logged on our Sprint Board for completion tomorrow." },
      { title: "Project Discovery Call", body: "Thanks for reaching out! Share your key goals, target deadline, and sample references so we can prepare a crisp engineering plan." }
    ]
  },
  {
    id: "realestate", title: "Real Estate & Builder", shortTitle: "Real Estate", emoji: "🏗️", category: "business", accent: "#EAB308",
    tagline: "Property listings, site visits, rentals & buyer follow-ups.",
    roomFormat: "Property & Builders • {AREA}",
    tasks: ["Schedule weekend site visits in {AREA}", "Update sold/available inventory sheet", "Share floor plan brochures with new inquiries"],
    deal: { title: "Commercial Lease / Sale ({AREA})", amount: 1800 },
    tags: ["real estate", "property", "broker", "builder", "contractor", "rent", "housing", "flat"],
    templates: [
      { title: "New Property Alert", body: "New verified listing in {AREA}! Prime location, natural light, and ready possession. Reply 'VISIT' for floor plan & tour timing." },
      { title: "Site Visit Confirmation", body: "Your site visit in {AREA} is confirmed! We'll share the exact landmark pin 30 minutes prior. Feel free to bring family or advisors." },
      { title: "Rental / Buyer Requirement", body: "Share your budget, preferred locality in {AREA}, and BHK/office size. I'll send the top 3 matching options right away." }
    ]
  },
  {
    id: "logistics", title: "Transport & Delivery", shortTitle: "Logistics", emoji: "🚚", category: "services", accent: "#34D399",
    tagline: "Route planning, pickup confirmations, fleet status & parcels.",
    roomFormat: "Fleet & Delivery • {AREA}",
    tasks: ["Assign vehicles to morning {AREA} routes", "Confirm proof-of-delivery photos for completed trips", "Log fuel & maintenance schedule"],
    deal: { title: "Monthly Delivery Contract ({AREA})", amount: 950 },
    tags: ["driver", "delivery", "transport", "logistics", "courier", "fleet", "truck", "shipping"],
    templates: [
      { title: "Pickup Scheduled", body: "Driver assigned for your pickup in {AREA}! Vehicle reaches shortly. Please keep packages labeled with recipient phone & city." },
      { title: "Out for Delivery", body: "Your shipment is out for delivery in {AREA} today. Kindly ensure someone is available to receive and sign off." },
      { title: "Fleet Capacity Open", body: "Available cargo space heading out from {AREA} tomorrow morning! Message weight, destination, and pickup time to book." }
    ]
  },
  {
    id: "hospitality", title: "Food & Hospitality", shortTitle: "Hospitality", emoji: "🍽️", category: "services", accent: "#FB923C",
    tagline: "Menus, table bookings, tiffins, catering & guest hospitality.",
    roomFormat: "Food & Catering • {AREA}",
    tasks: ["Post today's fresh menu & combos for {AREA}", "Confirm weekend event catering headcount", "Check fresh ingredient prep list"],
    deal: { title: "Event Catering Package ({AREA})", amount: 1400 },
    tags: ["chef", "food", "restaurant", "cafe", "hotel", "catering", "bakery", "tiffin", "hospitality"],
    templates: [
      { title: "Today's Fresh Menu", body: "Freshly prepared today in {AREA}! Check out our daily specials & family meal boxes. Reply with count + delivery slot before 12:30 PM." },
      { title: "Booking Confirmed", body: "Your table/catering booking in {AREA} is confirmed! We look forward to hosting you warmly. Reply for any dietary preferences." },
      { title: "Event Catering Inquiry", body: "Planning a wedding, office lunch, or birthday in {AREA}? Share guest count, date, and cuisine preference for a custom menu quote." }
    ]
  },
  {
    id: "finance", title: "Accountant & Finance", shortTitle: "Finance", emoji: "📊", category: "business", accent: "#818CF8",
    tagline: "Tax deadlines, billing reminders, bookkeeping & advisory.",
    roomFormat: "Finance & Tax Desk • {AREA}",
    tasks: ["Send monthly filing reminders to {AREA} clients", "Reconcile weekly sales & expense entries", "Review upcoming tax deadline calendar"],
    deal: { title: "Annual Accounting Retainer ({AREA})", amount: 850 },
    tags: ["accountant", "finance", "tax", "gst", "ca", "audit", "banking", "insurance", "advisory"],
    templates: [
      { title: "Filing Deadline Reminder", body: "Friendly reminder ({AREA}): Monthly return documents are due in 3 days. Please upload purchase & sales invoices to avoid late fees." },
      { title: "Statement Ready", body: "Your monthly financial summary is ready for review. Reply to schedule a quick 15-minute call to walk through key insights." },
      { title: "Document Checklist", body: "To start your filing smoothly, please send: 1) Bank statement 2) Sales/expense register 3) Previous return copy." }
    ]
  },
  {
    id: "artisan", title: "Maker & Technician", shortTitle: "Technician", emoji: "🔧", category: "services", accent: "#38BDF8",
    tagline: "Repair visits, service estimates, custom tailoring & craftwork.",
    roomFormat: "Local Services & Makers • {AREA}",
    tasks: ["Confirm afternoon service calls in {AREA}", "List spare parts needed for pending repairs", "Send completed-job warranty notes"],
    deal: { title: "Maintenance & Service Plan ({AREA})", amount: 220 },
    tags: ["electrician", "plumber", "mechanic", "tailor", "carpenter", "repair", "salon", "technician", "maker"],
    templates: [
      { title: "Technician Visit Window", body: "Hi! Our technician will reach your {AREA} address between 2:00 PM - 3:30 PM today. Please reply if you need a different time slot." },
      { title: "Job Estimate", body: "Estimated cost after inspection: parts + labor clearly itemized with zero hidden charges. Reply 'APPROVE' to begin work right away." },
      { title: "Work Completed", body: "Your service job in {AREA} is complete & tested! Keep this message for warranty reference and reach out anytime you need support." }
    ]
  },
  {
    id: "community", title: "Community & NGO Leader", shortTitle: "Community", emoji: "🤝", category: "community", accent: "#22D3EE",
    tagline: "Neighborhood notices, volunteer drives, events & safety alerts.",
    roomFormat: "Community Circle • {AREA}",
    tasks: ["Publish weekend event poster for {AREA}", "Coordinate volunteer shift roster", "Share emergency helpline & local updates"],
    deal: { title: "Community Drive & Event ({AREA})", amount: 500 },
    tags: ["community", "ngo", "volunteer", "society", "event", "welfare", "leader", "charity", "club"],
    templates: [
      { title: "Neighborhood Notice", body: "Community Update ({AREA}): Our monthly gathering is this Sunday at 9:30 AM. All residents & volunteers are warmly invited!" },
      { title: "Volunteer Call", body: "We're organizing a clean-up & support drive in {AREA}. Reply 'COUNT ME IN' with your available hour slot!" },
      { title: "Event Thank You", body: "Huge thank you to every neighbor and volunteer in {AREA} who showed up and contributed! Photos & highlights are posted inside our Updates tab." }
    ]
  },
  {
    id: "family", title: "Family & Everyday", shortTitle: "Family", emoji: "🏠", category: "community", accent: "#C084FC",
    tagline: "Home plans, trips, memories, celebrations & daily check-ins.",
    roomFormat: "Family & Friends • {AREA}",
    tasks: ["Plan weekend dinner / family outing in {AREA}", "Share recent photos & memories in Updates", "Organize upcoming birthday or festival list"],
    deal: { title: "Family Trip & Celebration ({AREA})", amount: 450 },
    tags: ["family", "friends", "home", "personal", "everyday", "parent", "homemaker", "citizen"],
    templates: [
      { title: "Weekend Plan", body: "Hey everyone! Thinking of a relaxed get-together in {AREA} this Sunday evening. Vote for your favorite spot & time!" },
      { title: "Warm Check-In", body: "Just checking in on everyone today! Hope your week is going smoothly. Hop on a quick group call tonight whenever you're free." },
      { title: "Celebration Invite", body: "You're invited to celebrate together with us in {AREA}! Save the date, bring your smiles, and let us know if you need directions." }
    ]
  }
];

const STORE_KEY = "dharm_world_profile";
const DEFAULT_PROFILE = {
  regionId: "india",
  country: "India",
  state: "",
  city: "",
  postalCode: "",
  primaryRoleId: "owner",
  selectedRoleIds: ["owner", "teacher", "distributor"],
  customRoleTitle: ""
};

function esc(str) {
  return String(str ?? "").replace(/[&<>"']/g, (m) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[m]));
}

function loadProfile() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    return raw ? { ...DEFAULT_PROFILE, ...JSON.parse(raw) } : { ...DEFAULT_PROFILE };
  } catch { return { ...DEFAULT_PROFILE }; }
}

function saveProfile(p) {
  localStorage.setItem(STORE_KEY, JSON.stringify(p));
}

function shortAreaOf(p) {
  return (p.city || "").trim() || (p.state || "").trim() || (p.country || "").trim() || "Your Area";
}

function displayAreaOf(p) {
  const parts = [p.city, p.state, p.country].map((x) => (x || "").trim()).filter(Boolean);
  return parts.length ? parts.join(", ") : "Global / Anywhere";
}

function fmtArea(text, area) {
  return String(text).replaceAll("{AREA}", area || "Your Area");
}

function showWorldToast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__dharmToastTimer);
  window.__dharmToastTimer = setTimeout(() => el.classList.add("hidden"), 2600);
}

function getActiveRole(profile) {
  const area = shortAreaOf(profile);
  if (profile.primaryRoleId === "custom" && profile.customRoleTitle.trim()) {
    const clean = profile.customRoleTitle.trim();
    return {
      id: "custom",
      title: clean,
      shortTitle: clean.slice(0, 14),
      emoji: "🌟",
      category: "community",
      accent: "#10F0A8",
      tagline: `Your custom role connected to people and opportunities in ${area}.`,
      roomFormat: `${clean} • {AREA}`,
      tasks: [
        `Publish an introduction post as ${clean} in {AREA}`,
        `Connect with 3 local partners or learners in {AREA}`,
        "Set weekly priorities & follow-ups"
      ],
      deal: { title: `${clean} Service Proposal ({AREA})`, amount: 350 },
      templates: [
        { title: "Introduction", body: `Hello {AREA}! I'm connecting on Sangam as a ${clean}. Reach out anytime for collaborations, questions, or local referrals.` },
        { title: "Quick Update", body: `Sharing a quick update from our {AREA} ${clean} desk: open for new requests and community partnerships this week.` }
      ]
    };
  }
  return WORLD_ROLES.find((r) => r.id === profile.primaryRoleId) || WORLD_ROLES[1];
}

function addLocalTask(title) {
  try {
    const list = JSON.parse(localStorage.getItem("dharm_tasks") || "[]");
    list.unshift({ id: `t_${Date.now()}_${Math.random().toString(36).slice(2, 5)}`, title, status: "TODO" });
    localStorage.setItem("dharm_tasks", JSON.stringify(list));
    window.dispatchEvent(new CustomEvent("dharm:data-sync"));
  } catch {}
}

function addLocalDeal(title, amount) {
  try {
    const list = JSON.parse(localStorage.getItem("dharm_deals") || "[]");
    list.unshift({ id: `d_${Date.now()}`, title, amount, stage: "LEAD" });
    localStorage.setItem("dharm_deals", JSON.stringify(list));
    window.dispatchEvent(new CustomEvent("dharm:data-sync"));
  } catch {}
}

function addLocalChannel(title) {
  try {
    const list = JSON.parse(localStorage.getItem("dharm_channels") || "[]");
    if (!list.some((c) => c.title === title)) {
      list.unshift({ id: `ch_${Date.now()}`, title, createdAt: new Date().toISOString() });
      localStorage.setItem("dharm_channels", JSON.stringify(list));
      window.dispatchEvent(new CustomEvent("dharm:data-sync"));
    }
  } catch {}
}

function initWorldHub() {
  const root = document.getElementById("world-hub-root");
  if (!root) return;

  let profile = loadProfile();
  let search = "";
  let category = "all";

  function render() {
    const area = shortAreaOf(profile);
    const fullArea = displayAreaOf(profile);
    const active = getActiveRole(profile);
    const preset = WORLD_AREA_PRESETS.find((p) => p.id === profile.regionId) || WORLD_AREA_PRESETS[0];

    const q = search.trim().toLowerCase();
    const filtered = WORLD_ROLES.filter((r) => {
      const catOk = category === "all" || r.category === category;
      const qOk = !q ||
        r.title.toLowerCase().includes(q) ||
        r.tagline.toLowerCase().includes(q) ||
        r.tags.some((t) => t.includes(q)) ||
        r.templates.some((t) => t.title.toLowerCase().includes(q) || t.body.toLowerCase().includes(q));
      return catOk && qOk;
    });

    root.innerHTML = `
      <div class="card stack world-hub-card" style="--role-accent:${active.accent}">
        <div class="row-between">
          <div class="stack" style="gap:4px">
            <span class="chip-brand" style="width:fit-content;background:${active.accent}22;color:${active.accent}">FOR EVERYONE • ${esc(area.toUpperCase())}</span>
            <h3>${esc(active.emoji)} Universal World Hub — ${esc(active.title)}</h3>
            <div class="post-handle">Area: ${esc(fullArea)} • ${WORLD_ROLES.length}+ roles + custom role (zero limits)</div>
          </div>
          <span class="chip-brand amber">${filtered.length} Shown</span>
        </div>

        <div class="world-region-row">
          ${WORLD_AREA_PRESETS.map((p) => `
            <button type="button" class="pill-btn ${profile.regionId === p.id ? "active" : ""}" data-region="${esc(p.id)}">${esc(p.code)} ${esc(p.label)}</button>
          `).join("")}
        </div>

        <div class="world-area-grid">
          <input id="wh-city" type="text" placeholder="City / Town / Area…" value="${esc(profile.city)}" />
          <input id="wh-state" type="text" placeholder="State / Province…" value="${esc(profile.state)}" />
          <input id="wh-postal" type="text" placeholder="PIN / ZIP…" value="${esc(profile.postalCode)}" />
          <input id="wh-country" type="text" placeholder="Country…" value="${esc(profile.country)}" />
        </div>

        <div class="row-wrap">
          ${preset.cities.map((c) => `<button type="button" class="ghost-btn sm" data-city="${esc(c)}">${esc(c)}</button>`).join("")}
        </div>

        <div class="composer-row">
          <input id="wh-custom-role" type="text" placeholder="Custom role (e.g. Baker, Coach, Tailor, Export Agent)…" value="${esc(profile.customRoleTitle)}" />
          <button id="wh-use-custom" type="button" class="ghost-btn sm">Use Custom</button>
          <button id="wh-save-area" type="button" class="primary-btn sm">Save &amp; Personalize</button>
        </div>

        <div class="world-kit">
          <div class="row-between">
            <strong>${esc(active.emoji)} ${esc(active.title)} Kit • ${esc(area)}</strong>
            <div class="row-wrap">
              <button id="wh-btn-room" type="button" class="primary-btn sm">+ Area Room</button>
              <button id="wh-btn-tasks" type="button" class="ghost-btn sm">+ ${active.tasks.length} Tasks</button>
              <button id="wh-btn-deal" type="button" class="ghost-btn sm">+ Starter Deal</button>
            </div>
          </div>
          <p class="post-handle">${esc(active.tagline)}</p>
          <div class="world-templates">
            ${active.templates.map((t, idx) => {
              const body = fmtArea(t.body, area);
              return `
                <div class="world-tmpl-card">
                  <strong>${esc(t.title)}</strong>
                  <p>${esc(body)}</p>
                  <div class="row-wrap">
                    <button type="button" class="ghost-btn sm" data-copy-tmpl="${idx}">Copy</button>
                    <button type="button" class="ghost-btn sm" data-share-tmpl="${idx}">Share</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        </div>

        <div class="composer-row">
          <input id="wh-search" type="search" placeholder="Search teacher, distributor, owner, doctor, farmer, tailor, student…" value="${esc(search)}" />
        </div>
        <div class="world-region-row">
          ${WORLD_CATEGORIES.map((c) => `
            <button type="button" class="pill-btn ${category === c.id ? "active" : ""}" data-cat="${esc(c.id)}">${esc(c.label)}</button>
          `).join("")}
        </div>

        <div class="world-role-grid">
          ${filtered.map((r) => {
            const isAct = profile.primaryRoleId === r.id;
            return `
              <button type="button" class="world-role-tile ${isAct ? "active" : ""}" style="--tile-accent:${r.accent}" data-role="${esc(r.id)}">
                <span class="world-role-emoji">${esc(r.emoji)}</span>
                <span class="world-role-body">
                  <strong>${esc(r.title)}</strong>
                  <span>${esc(r.tagline)}</span>
                </span>
              </button>
            `;
          }).join("")}
        </div>
      </div>
    `;

    root.querySelectorAll("[data-region]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const p = WORLD_AREA_PRESETS.find((x) => x.id === btn.dataset.region);
        if (!p) return;
        profile = { ...profile, regionId: p.id, country: p.country };
        saveProfile(profile);
        render();
        showWorldToast(`Region set to ${p.label}`);
      });
    });

    root.querySelectorAll("[data-city]").forEach((btn) => {
      btn.addEventListener("click", () => {
        profile = { ...profile, city: btn.dataset.city };
        saveProfile(profile);
        render();
        showWorldToast(`Area set to ${btn.dataset.city}`);
      });
    });

    root.querySelector("#wh-save-area")?.addEventListener("click", () => {
      profile = {
        ...profile,
        city: root.querySelector("#wh-city").value.trim(),
        state: root.querySelector("#wh-state").value.trim(),
        postalCode: root.querySelector("#wh-postal").value.trim(),
        country: root.querySelector("#wh-country").value.trim() || "Global",
        customRoleTitle: root.querySelector("#wh-custom-role").value.trim()
      };
      saveProfile(profile);
      render();
      showWorldToast(`Saved for ${displayAreaOf(profile)}`);
    });

    root.querySelector("#wh-use-custom")?.addEventListener("click", () => {
      const custom = root.querySelector("#wh-custom-role").value.trim();
      if (!custom) return showWorldToast("Enter your custom role first");
      profile = { ...profile, customRoleTitle: custom, primaryRoleId: "custom" };
      saveProfile(profile);
      render();
      showWorldToast(`Custom role active: ${custom}`);
    });

    root.querySelector("#wh-btn-room")?.addEventListener("click", () => {
      const title = fmtArea(active.roomFormat, area);
      addLocalChannel(title);
      showWorldToast(`Area room added: ${title}`);
    });

    root.querySelector("#wh-btn-tasks")?.addEventListener("click", () => {
      active.tasks.forEach((raw) => addLocalTask(fmtArea(raw, area)));
      showWorldToast(`Added ${active.tasks.length} ${active.shortTitle} tasks`);
    });

    root.querySelector("#wh-btn-deal")?.addEventListener("click", () => {
      const dTitle = fmtArea(active.deal.title, area);
      addLocalDeal(dTitle, active.deal.amount);
      showWorldToast(`Starter deal added: ${dTitle}`);
    });

    root.querySelectorAll("[data-copy-tmpl]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const t = active.templates[Number(btn.dataset.copyTmpl)];
        if (!t) return;
        const text = fmtArea(t.body, area);
        try { await navigator.clipboard.writeText(text); showWorldToast(`Copied: ${t.title}`); }
        catch { showWorldToast("Select & copy manually"); }
      });
    });

    root.querySelectorAll("[data-share-tmpl]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const t = active.templates[Number(btn.dataset.shareTmpl)];
        if (!t) return;
        const text = `${t.title}\n\n${fmtArea(t.body, area)}\n— Shared via Sangam`;
        if (navigator.share) {
          try { await navigator.share({ title: t.title, text }); } catch {}
        } else {
          try { await navigator.clipboard.writeText(text); showWorldToast("Copied share text"); } catch {}
        }
      });
    });

    const searchEl = root.querySelector("#wh-search");
    searchEl?.addEventListener("input", (e) => {
      search = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = root.querySelector("#wh-search");
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });

    root.querySelectorAll("[data-cat]").forEach((btn) => {
      btn.addEventListener("click", () => { category = btn.dataset.cat; render(); });
    });

    root.querySelectorAll("[data-role]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.dataset.role;
        const nextRoles = Array.from(new Set([id, ...(profile.selectedRoleIds || [])]));
        profile = { ...profile, primaryRoleId: id, selectedRoleIds: nextRoles };
        saveProfile(profile);
        render();
        showWorldToast(`Active role: ${getActiveRole(profile).shortTitle}`);
      });
    });
  }

  render();
}

initWorldHub();
