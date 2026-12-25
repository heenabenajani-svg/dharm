// Realistic sample workspace data for Sangam Web (synced visually with Android PulseDevData)
// Strictly NO YouTube content or dummy/junk payloads.

export const SAMPLE_CONVERSATIONS = [
  {
    id: "sample_dev_core",
    title: "Aarav Mehta · Core Build",
    folder: "deals",
    unread: 2,
    lastMessage: "Firebase rules passed 6/6 and dharm.apk is signed!",
    time: "Now",
    participantUids: ["sample_me", "demo_aarav"],
    messages: [
      { senderName: "Aarav Mehta", text: "Morning! Latest Android build compiles cleanly on API 36.", mine: false, time: "10:12" },
      { senderName: "You", text: "Awesome — make sure the Web App uses the exact 7 themes from Color.kt.", mine: true, time: "10:14" },
      { senderName: "Aarav Mehta", text: "Firebase rules passed 6/6 and dharm.apk is signed!", mine: false, time: "10:16" }
    ]
  },
  {
    id: "sample_surat_gst",
    title: "Patel Traders (Surat)",
    folder: "deals",
    unread: 1,
    lastMessage: "Please send the 18% GST quote with UPI link.",
    time: "18m",
    participantUids: ["sample_me", "demo_patel"],
    messages: [
      { senderName: "Patel Traders", text: "We need 500 units invoiced under GST 18% slab.", mine: false, time: "09:42" },
      { senderName: "Patel Traders", text: "Please send the 18% GST quote with UPI link.", mine: false, time: "09:44" }
    ]
  },
  {
    id: "sample_reels_team",
    title: "Snapgram Creators Hub",
    folder: "team",
    unread: 0,
    lastMessage: "Priya: New vertical showcase banner uploaded!",
    time: "1h",
    participantUids: ["sample_me", "demo_priya", "demo_rohan"],
    messages: [
      { senderName: "Priya Shah", text: "New vertical showcase banner uploaded!", mine: false, time: "08:50" },
      { senderName: "Rohan Desai", text: "Color contrast looks super crisp on Pure Black OLED.", mine: false, time: "08:55" }
    ]
  }
];

export const SAMPLE_POSTS = [
  {
    id: "preview_1",
    authorName: "Aarav Mehta",
    authorHandle: "aaravmehta",
    kind: "post",
    caption: "Shipping Sangam across Android & Netlify Web on the exact same Firestore database and Pure Black OLED design tokens.",
    mediaType: "image",
    mediaUrl: "./assets/dharm-banner.jpg",
    likesCount: 42,
    commentsCount: 2,
    likedByUids: [],
    comments: [
      { id: "c_1", authorName: "Priya Shah", text: "The Pure Black contrast and live sync feel super smooth!", time: "10m ago" },
      { id: "c_2", authorName: "Rohan Desai", text: "Great job shipping Android + Web together.", time: "4m ago" }
    ]
  },
  {
    id: "preview_2",
    authorName: "Priya Shah",
    authorHandle: "priyashah",
    kind: "reel",
    caption: "Vertical Reels Spotlight — smooth hardware Media3 playback on Android and responsive cards on Web.",
    mediaType: "image",
    mediaUrl: "./assets/reels-showcase.jpg",
    likesCount: 89,
    commentsCount: 2,
    likedByUids: [],
    comments: [
      { id: "c_3", authorName: "Aarav Mehta", text: "Love the typography and card spacing on this reel!", time: "22m ago" },
      { id: "c_4", authorName: "Kiran Joshi", text: "Works smoothly on both mobile and desktop.", time: "12m ago" }
    ]
  },
  {
    id: "preview_3",
    authorName: "Rohan Desai",
    authorHandle: "rohandesai",
    kind: "story",
    caption: "Smart Lens tested on Surat GST invoices — instant UPI payee extraction & +91 mobile validation!",
    mediaType: "image",
    mediaUrl: "./assets/scanner-hero.jpg",
    likesCount: 27,
    commentsCount: 1,
    likedByUids: [],
    comments: [
      { id: "c_5", authorName: "Patel Traders", text: "Saved us 15 minutes per bill today!", time: "30m ago" }
    ]
  },
  {
    id: "preview_4",
    authorName: "Kiran Joshi",
    authorHandle: "kiranjoshi",
    kind: "status",
    caption: "Online on Sangam • Working on Q4 client proposals & release checklists.",
    mediaType: "text",
    likesCount: 15,
    commentsCount: 1,
    likedByUids: [],
    comments: [
      { id: "c_6", authorName: "Priya Shah", text: "Ping me in ChatLine when the checklist is ready!", time: "18m ago" }
    ]
  }
];

export const SAMPLE_CUSTOMERS = [
  { id: "cust_1", name: "Patel Traders", city: "Surat, GJ", phone: "+91 98765 43210", handle: "@pateltraders", channel: "CL", stage: "Proposal", valueInr: 185000 },
  { id: "cust_2", name: "Mehta Digital Studio", city: "Ahmedabad, GJ", phone: "+91 98250 11223", handle: "@mehtadigital", channel: "SG", stage: "Negotiation", valueInr: 320000 },
  { id: "cust_3", name: "Vortex Cloud Labs", city: "Mumbai, MH", phone: "+91 97690 44556", handle: "@vortexlabs", channel: "SK", stage: "Won", valueInr: 450000 },
  { id: "cust_4", name: "Surya Textiles", city: "Rajkot, GJ", phone: "+91 99099 77881", handle: "@suryatextiles", channel: "CL", stage: "Lead", valueInr: 95000 }
];

export const SAMPLE_CALLS = [
  { id: "call_1", name: "Patel Traders", phone: "+91 98765 43210", type: "audio", status: "completed", duration: "04:32", time: "Today, 11:05" },
  { id: "call_2", name: "Aarav Mehta", phone: "+91 98251 22334", type: "video", status: "missed", duration: "00:00", time: "Today, 09:18" },
  { id: "call_3", name: "Priya Shah", phone: "+91 98980 55667", type: "video", status: "completed", duration: "12:10", time: "Yesterday" },
  { id: "call_4", name: "Surya Textiles", phone: "+91 99099 77881", type: "audio", status: "missed", duration: "00:00", time: "Yesterday" }
];

export const SAMPLE_CHANNELS = [
  { id: "ch_1", name: "Sangam Release Updates", handle: "SG · 1.2k members", desc: "Official Android & Netlify deployment notes and feature rollouts." },
  { id: "ch_2", name: "India GST & UPI Founders", handle: "CL · 840 members", desc: "Practical invoice templates, CGST/SGST tips, and payment links." },
  { id: "ch_3", name: "Compose & Web Design", handle: "SK · 620 members", desc: "OLED palettes, micro-interactions, and responsive layout patterns." }
];

export const SAMPLE_STARRED = [
  { id: "st_1", from: "Aarav Mehta", text: "Firebase database ID: ai-studio-android-devsync-23ed646e-e1d3-4c17-901b-46aa6a0e9e21" },
  { id: "st_2", from: "Patel Traders", text: "Confirmed GST slab 18% — send UPI payment link after final quote." }
];

export const SAMPLE_TASKS = [
  { id: "T-101", title: "Verify Pure Black OLED contrast across 7 themes", tag: "UI", status: "DONE" },
  { id: "T-102", title: "Send Surat GST invoice quote with UPI link", tag: "DEAL", status: "IN PROGRESS" },
  { id: "T-103", title: "Add Netlify custom domain to Firebase Auth", tag: "OPS", status: "TODO" },
  { id: "T-104", title: "Test +91 quick dialer on Android & Safari", tag: "QA", status: "IN PROGRESS" }
];

export const SAMPLE_DEALS = [
  { id: "D-201", client: "Vortex Cloud Labs", title: "Enterprise Chat & CRM Rollout", amountInr: 450000, stage: "WON" },
  { id: "D-202", client: "Mehta Digital Studio", title: "Reels Campaign & Studio Toolkit", amountInr: 320000, stage: "NEGOTIATION" },
  { id: "D-203", client: "Patel Traders", title: "GST Billing & Smart Lens Setup", amountInr: 185000, stage: "PROPOSAL" },
  { id: "D-204", client: "Surya Textiles", title: "Sales Team +91 Dialer Onboarding", amountInr: 95000, stage: "LEAD" }
];

export const OUTREACH_TEMPLATES = [
  { title: "GST Quote Follow-Up", body: "Namaste! Your updated Sangam GST quote is ready. Reply YES to receive your instant UPI payment link." },
  { title: "Meeting Confirmation", body: "Hi! Confirming our Sangam video call today. Tap Join when ready — no extra app install required." },
  { title: "Payment Thank You", body: "Thank you for your payment! Your invoice and project updates are now available inside your Sangam workspace." }
];

export const AI_PROMPT_TEMPLATES = {
  proposal: "Hi {name}, thank you for connecting on Sangam. Here is your streamlined project proposal covering scope, timeline, 18% GST billing breakdown, and instant UPI settlement link. Ready to kick off whenever you confirm!",
  gst: "GST Summary for {name}: Base ₹10,000 + CGST 9% (₹900) + SGST 9% (₹900) = Grand Total ₹11,800. Use the Studio GST calculator for custom amounts.",
  code: "// Clean Kotlin coroutine repository snippet\nsuspend fun syncProfile(uid: String, name: String) = runCatching {\n  db.collection(\"users\").document(uid).update(\"displayName\", name).await()\n}",
  status: "Building with Sangam — Pure Black OLED across Android & Web. Live Chat · Reels · Studio · CRM."
};
