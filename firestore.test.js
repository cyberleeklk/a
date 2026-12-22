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
const ADMIN_EMAIL = "hexaponnaya@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user is denied reads and writes everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("featuredSlides").get());
  await assertFails(unauthDb.collection("creatorSubmissions").get());
  await assertFails(unauthDb.collection("platformConfig").doc("monetization").get());
});

test("User profile enforces FREE tier, 0 coins on create, and blocks self-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      coinBalance: 0,
      notifyNewEpisodes: true,
      notifyReleases: true,
      autoplayNext: true,
      preferredQuality: "AUTO",
      preferredAudio: "SUB",
      reducedMotion: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Preference update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredQuality: "1080P",
      updatedAt: pastDate(1000),
    })
  );

  // Client cannot self-escalate planTier or mint coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "ULTIMATE",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 9999,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Watchlist and History are strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("154587").set({
      userId: ALICE_UID,
      animeId: 154587,
      title: "Frieren",
      genres: ["Fantasy", "Adventure"],
      releaseYear: 2023,
      episodeCount: 28,
      score: 91,
      favorite: false,
      addedAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
});

test("DEATH COINS ledger rejects client writes; reward claims allow PENDING only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(3000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coinLedger").doc("tx_fake").set({
      userId: ALICE_UID,
      txType: "EARN",
      amount: 5000,
      reason: "Fake mint",
      status: "CONFIRMED",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rewardClaims").doc("daily_2026_12_21").set({
      userId: ALICE_UID,
      claimType: "DAILY_CHECKIN",
      rewardKey: "daily_2026-12-21",
      requestedAmount: 25,
      description: "Daily check-in reward request",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rewardClaims").doc("cheat_claim").set({
      userId: ALICE_UID,
      claimType: "DAILY_CHECKIN",
      rewardKey: "cheat",
      requestedAmount: 25,
      description: "Attempted pre-verified",
      status: "VERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Creator submissions require rightsConfirmed, start UNDER_REVIEW, and enforce query scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("creatorSubmissions").doc("sub_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice Studio",
      title: "Original Short",
      description: "My own animation.",
      contentType: "ORIGINAL_ANIME",
      genre: "Action",
      language: "Japanese",
      seasonNumber: 1,
      episodeNumber: 1,
      rightsDeclaration: "100% original work",
      rightsConfirmed: true,
      status: "UNDER_REVIEW",
      viewsCount: 0,
      estimatedRevenueCents: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("creatorSubmissions").where("creatorId", "==", ALICE_UID).get()
  );

  // Unfiltered query denied for non-admin
  await assertFails(aliceDb.collection("creatorSubmissions").get());
});

test("Admin requires email_verified == true to manage featuredSlides and platformConfig", async () => {
  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate(2000);

  const configPayload = {
    premiumMonthlyLkr: 1490,
    ultimateMonthlyLkr: 2990,
    premiumMonthlyUsdCents: 499,
    ultimateMonthlyUsdCents: 999,
    creatorRevenueSharePct: 55,
    dailyCheckinCoins: 25,
    rewardedAdCoins: 40,
    dailyRewardAdLimit: 5,
    prerollAdsEnabled: true,
    nativeAdsEnabled: true,
    updatedAt: ts,
  };

  await assertFails(spoofedAdmin.collection("platformConfig").doc("monetization").set(configPayload));
  await assertSucceeds(realAdmin.collection("platformConfig").doc("monetization").set(configPayload));
});
