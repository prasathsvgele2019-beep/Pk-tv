const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_viewer_123";
const BOB_UID = "bob_creator_456";
const ADMIN_UID = "admin_prasath_789";
const ADMIN_EMAIL = "prasathsvgele2019@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function sampleCatalogItem(creatorId, published = true) {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Aether Horizon",
    mediaType: "MOVIE",
    synopsis: "An astronaut uncovers a deep-space signal.",
    genres: ["Sci-Fi", "Thriller"],
    category: "Originals",
    language: "English",
    releaseYear: 2026,
    releaseDate: "2026-03-14",
    rating: 8.9,
    popularityScore: 950,
    durationMinutes: 118,
    maxResolution: "4K UHD",
    posterKey: "img_hero_nebula",
    backdropKey: "img_hero_nebula",
    trailerUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
    streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    downloadable: true,
    premiumOnly: false,
    published,
    creatorId,
    creatorName: "PK Originals",
    owners: "PK Original Studios LLC",
    productionCompany: "PK Studios",
    director: "Elena Rostova",
    actors: ["Aria Sterling", "Marcus Chen"],
    distributor: "PK Global Media Distribution",
    copyrightInfo: "© 2026 PK Original Studios. All Rights Reserved.",
    licensingDetails: "Authorized SVOD / AVOD Streaming",
    regionAvailability: "Global (4K UHD)",
    viewCount: 1200,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleLiveChannel(active = true) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "PK Cinema Live",
    category: "MOVIES",
    language: "English",
    country: "USA",
    channelNumber: 101,
    logoKey: "img_live_studio",
    streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    currentProgram: "Midnight Premiere",
    nextProgram: "Director Commentary",
    programDescription: "24/7 cinema feed in HD & 4K",
    popularityScore: 950,
    active,
    viewerCount: 4200,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users are denied across catalog, live channels, and user profiles", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("catalog").where("published", "==", true).get());
  await assertFails(unauth.collection("live_channels").where("active", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("User profile enforces self-registration defaults, prevents role escalation & email spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid self-create as VIEWER/FREE
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "VIEWER",
      subscriptionTier: "FREE",
      subscriptionActive: false,
      creatorEarningsUsd: 0,
      rewardPoints: 0,
      accountSuspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role escalation via partial update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject spoofed admin email without email_verified == true
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("users").get());
});

test("User-scoped subcollections (favorites, watch_history, download_records) isolate per user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("movie_1").set({
      mediaId: "movie_1",
      title: "Aether Horizon",
      posterKey: "img_hero_nebula",
      mediaType: "MOVIE",
      rating: 8.9,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("movie_1").set({
      mediaId: "movie_1",
      title: "Aether Horizon",
      posterKey: "img_hero_nebula",
      mediaType: "MOVIE",
      positionMs: 45000,
      durationMs: 600000,
      episodeId: "",
      episodeTitle: "",
      deviceName: "Pixel 9 Pro",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("download_records").doc("movie_1").set({
      mediaId: "movie_1",
      title: "Aether Horizon",
      qualityLabel: "4K (2160p)",
      streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      posterKey: "img_hero_nebula",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watch_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("download_records").get());
});

test("Catalog list requires published filter for viewers; admin can manage catalog, channels, and monetization", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("catalog").doc("movie_1").set(sampleCatalogItem(ADMIN_UID, true))
  );
  await assertSucceeds(
    adminDb.collection("catalog").doc("movie_draft").set(sampleCatalogItem(ADMIN_UID, false))
  );
  await assertSucceeds(
    adminDb.collection("live_channels").doc("ch_1").set(sampleLiveChannel(true))
  );

  // Viewer filtered queries succeed
  await assertSucceeds(aliceDb.collection("catalog").where("published", "==", true).get());
  await assertSucceeds(aliceDb.collection("live_channels").where("active", "==", true).get());

  // Unfiltered viewer list queries fail
  await assertFails(aliceDb.collection("catalog").get());
  await assertFails(aliceDb.collection("live_channels").get());

  // Viewer cannot create or delete catalog or channels
  await assertFails(aliceDb.collection("catalog").doc("hack").set(sampleCatalogItem(ALICE_UID, true)));
  await assertFails(aliceDb.collection("live_channels").doc("ch_hack").set(sampleLiveChannel(true)));

  // Monetization config: admin writes, viewer reads single doc
  await assertSucceeds(
    adminDb.collection("monetization_config").doc("global").set({
      bannerAdsEnabled: true,
      interstitialAdsEnabled: true,
      rewardedAdsEnabled: true,
      bannerAdUnitId: "ca-app-pub-3940256099942544/6300978111",
      interstitialAdUnitId: "ca-app-pub-3940256099942544/1033173712",
      rewardedAdUnitId: "ca-app-pub-3940256099942544/5224354917",
      interstitialFrequencyViews: 3,
      plusMonthlyPriceUsd: 4.99,
      vipMonthlyPriceUsd: 9.99,
      creatorRevenueSharePct: 70,
      sponsorshipEnabled: true,
      sponsorshipPartner: "Nova Spatial Audio",
      sponsorshipTagline: "Sponsored Showcase • Stream 4K HDR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("monetization_config").doc("global").get());
  await assertFails(
    aliceDb.collection("monetization_config").doc("global").update({
      bannerAdsEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
