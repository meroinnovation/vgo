const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "meroinnovation@gmail.com";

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

test("Unauthenticated user cannot read or write any user workspace", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("channels").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_1")
      .set({
        name: "Unauthorized TV",
        channelNumber: 1,
        categoryName: "News",
        m3u8Url: "https://example.com/live.m3u8",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("User account creation enforces role isolation and prevents privilege escalation", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Self-assigning SUPER_ADMIN must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid SUBSCRIBER creation succeeds (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "SUBSCRIBER",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofedDb.collection("users").get());
  await assertFails(
    spoofedDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoof",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, individually update URL, and delete channels; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_101")
      .set({
        name: "Kantipur HD",
        channelNumber: 50,
        categoryName: "Nepali Channel",
        m3uUrl: "https://example.com/ch50.m3u",
        m3u8Url: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
        backupUrls: ["https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8"],
        previousUrls: [],
        quality: "HD",
        enabled: true,
        visible: true,
        healthStatus: "ONLINE",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update on individual channel URL succeeds without altering createdAt
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_101")
      .update({
        m3u8Url: "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
        previousUrls: ["https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Ghost field shadow update fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_101")
      .update({
        ghostAdminOverride: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cross-user read/write fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("channels").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_101")
      .delete()
  );

  // Owner list & delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("channels").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("ch_101")
      .delete()
  );
});

test("VOD, EPG, Profiles, Servers, Homepage Sections, Subscriptions, Tickets validate cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vod").doc("vod_1").set({
      title: "Sintel",
      type: "MOVIE",
      genre: "Animation",
      releaseYear: 2010,
      durationMinutes: 15,
      rating: 8.4,
      ageRating: "PG",
      streamUrl: "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
      qualityOptions: ["HD", "4K"],
      audioLanguages: ["English"],
      subtitleLanguages: ["English", "Nepali"],
      featured: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_kids").set({
      name: "Kids Zone",
      kidsProfile: true,
      maxAgeRating: "ALL",
      pinProtected: true,
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("servers").doc("srv_1").set({
      name: "Kathmandu Edge 01",
      baseUrl: "https://edge-ktm.vgo-ott.example",
      region: "Asia-South",
      priority: 1,
      status: "ONLINE",
      maintenance: false,
      latencyMs: 24,
      uptimePercent: 99.98,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("homepage_sections")
      .doc("sec_1")
      .set({
        title: "Hero Spotlight",
        sectionType: "HERO",
        sortOrder: 0,
        enabled: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("support_tickets")
      .doc("tkt_1")
      .set({
        subject: "4K Buffer Question",
        category: "Streaming",
        priority: "MEDIUM",
        status: "OPEN",
        message: "How do I switch backup CDN stream?",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Oversized or future-timestamp write fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("epg")
      .doc("epg_bad")
      .set({
        channelEpgId: "ch50",
        title: "Future Program",
        startTimeMs: 1000,
        endTimeMs: 2000,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});
