const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "habiybullohy@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminContext(emailVerified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: emailVerified,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("scholars").where("visibility", "==", "published").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sermons").get()
  );
});

test("Email spoofing attack with unverified email is rejected for admin writes", async () => {
  const spoofedDb = adminContext(false).firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofedDb.collection("scholars").doc("khalid_al_rashed").set({
      fullName: "Sheikh Khalid Al-Rashed",
      arabicName: "الشيخ خالد الراشد",
      title: "Khateeb & Preacher",
      shortBio: "Bio",
      introduction: "Intro",
      featured: true,
      priorityRank: 1,
      categories: ["Khutbahs"],
      officialLinks: [],
      socialLinks: [],
      visibility: "published",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified primary admin can create, update, hide, and list scholars and lectures", async () => {
  const admDb = adminContext(true).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    admDb.collection("scholars").doc("khalid_al_rashed").set({
      fullName: "Sheikh Khalid Al-Rashed",
      arabicName: "الشيخ خالد بن محمد الراشد",
      title: "Primary Featured Scholar",
      shortBio: "Prominent contemporary preacher and khateeb.",
      introduction: "Detailed verified introduction.",
      featured: true,
      priorityRank: 1,
      categories: ["Friday Khutbahs", "Repentance"],
      officialLinks: [],
      socialLinks: [],
      visibility: "published",
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Lecture referencing valid scholar succeeds
  await assertSucceeds(
    admDb.collection("lectures").doc("lec_001").set({
      scholarId: "khalid_al_rashed",
      scholarName: "Sheikh Khalid Al-Rashed",
      scholarArabicName: "الشيخ خالد بن محمد الراشد",
      title: "Caravans of the Returning",
      arabicTitle: "قوافل العائدين",
      description: "Admonition on returning to Allah.",
      mediaType: "AUDIO",
      category: "Repentance",
      durationSeconds: 1800,
      featured: true,
      verifiedSource: true,
      visibility: "published",
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update by admin succeeds
  await assertSucceeds(
    admDb.collection("scholars").doc("khalid_al_rashed").update({
      visibility: "hidden",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Primary admin can list all scholars
  await assertSucceeds(admDb.collection("scholars").get());
});

test("Regular users must filter catalog by visibility=published and cannot mutate scholars", async () => {
  const admDb = adminContext(true).firestore();
  const now = new Date(Date.now() - 5000);
  await admDb.collection("scholars").doc("khalid_al_rashed").set({
    fullName: "Sheikh Khalid Al-Rashed",
    arabicName: "الشيخ خالد بن محمد الراشد",
    title: "Primary Featured Scholar",
    shortBio: "Bio",
    introduction: "Intro",
    featured: true,
    priorityRank: 1,
    categories: ["Khutbahs"],
    officialLinks: [],
    socialLinks: [],
    visibility: "published",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Filtered query succeeds
  await assertSucceeds(
    aliceDb.collection("scholars").where("visibility", "==", "published").get()
  );
  // Unfiltered list fails
  await assertFails(aliceDb.collection("scholars").get());
  // Regular user cannot create or modify scholars
  await assertFails(
    aliceDb.collection("scholars").doc("khalid_al_rashed").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User profile prevents self-escalation to ADMIN and isolates PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Self-assigning ADMIN role fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid KHATEEB profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Imam Tariq",
      email: "tariq@example.com",
      role: "KHATEEB",
      preferredLanguage: "ar",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating own role to ADMIN fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Khateeb personal sermons, favorites, playback history, and preaching plan are owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_1").set({
      title: "Sincerity in Worship",
      sermonType: "FRIDAY_KHUTBAH",
      language: "bilingual",
      firstPart: "First part text...",
      secondPart: "Second part text...",
      quranReferences: ["Al-Bayyinah 98:5"],
      hadithReferences: ["Sahih al-Bukhari 1"],
      aiGenerated: false,
      verificationStatus: "VERIFIED_BY_KHATEEB",
      estimatedMinutes: 20,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sermons").get()
  );

  // Reject ghost field (@DocumentId `id` leakage or extra key)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_2").set({
      id: "sermon_2",
      title: "Ghost ID",
      sermonType: "POST_PRAYER",
      language: "ar",
      firstPart: "Text",
      secondPart: "",
      quranReferences: [],
      hadithReferences: [],
      aiGenerated: true,
      verificationStatus: "DRAFT",
      estimatedMinutes: 5,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user sermon access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sermons").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_1").get()
  );
});

test("Reports allow signed-in creation as OPEN, restrict list to owner/admin, and allow admin resolution", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext(true).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      targetType: "AI_OUTPUT",
      targetId: "draft_1",
      targetTitle: "Friday Draft",
      reason: "Needs Hadith grading review",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("reports").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("reports").get());

  await assertSucceeds(
    admDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      adminNotes: "Verified against Sahih Muslim.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
