const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const ADMIN_UID = "admin_uid_03";
const ADMIN_EMAIL = "hasibkhettouf@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validListingPayload(userId, overrides = {}) {
  const ts = pastTime(10000);
  return {
    userId,
    publisherName: "أحمد بن علي",
    title: "هاتف سامسونج بحالة ممتازة",
    description: "هاتف مستعمل نظيف جداً مع العلبة والشاحن الأصلي في براقي.",
    type: "classified",
    category: "هواتف",
    condition: "used",
    priceDzd: 45000,
    contactOnCall: false,
    neighborhood: "وسط مدينة براقي",
    phone: "0550123456",
    whatsapp: "0550123456",
    contactMethod: "both",
    photos: ["preset:classifieds_goods"],
    viewsCount: 0,
    featured: false,
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validShopPayload(userId, overrides = {}) {
  const ts = pastTime(10000);
  return {
    userId,
    ownerName: "كريم منصوري",
    name: "متجر النور للهواتف",
    activityType: "هواتف وإكسسوارات",
    description: "بيع وصيانة جميع أنواع الهواتف الذكية وإكسسواراتها الأصلية.",
    address: "شارع 1 نوفمبر قرب الساحة",
    neighborhood: "حي بن طلحة",
    phone: "0661234567",
    whatsapp: "0661234567",
    hours: "السبت – الخميس: 08:30 – 20:00",
    daysOff: "الجمعة",
    locationHint: "مقابل البلدية",
    photos: ["preset:shop_showcase"],
    products: ["هواتف جديدة", "تصليح شاشات"],
    featured: false,
    verified: false,
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("listings").where("status", "==", "approved").get());
  await assertFails(db.collection("shops").where("status", "==", "approved").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("reports").get());
  await assertFails(
    db.collection("listings").doc("ad_unauth").set(validListingPayload(ALICE_UID))
  );
});

test("Users collection: owner PII isolation & anti-privilege-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أليس",
      email: "alice@example.com",
      phone: "0551112233",
      whatsapp: "0551112233",
      neighborhood: "وسط مدينة براقي",
      role: "user",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice cannot self-promote to admin or modify suspended
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastTime(1000),
    })
  );

  // Alice can update her contact info
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "0770998877",
      updatedAt: pastTime(1000),
    })
  );

  // Favorites subcollection owner-only isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("ad_1").set({
      listingId: "ad_1",
      title: "هاتف للبيع",
      priceDzd: 30000,
      contactOnCall: false,
      neighborhood: "حي بن طلحة",
      photo: "preset:classifieds_goods",
      type: "classified",
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
});

test("Listings: Kotlin-aligned create, pending moderation, no @DocumentId field, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid pending listing create
  await assertSucceeds(
    aliceDb.collection("listings").doc("ad_1").set(validListingPayload(ALICE_UID))
  );

  // Reject extra @DocumentId `id` field
  await assertFails(
    aliceDb.collection("listings").doc("ad_bad_id").set(
      validListingPayload(ALICE_UID, { id: "ad_bad_id" })
    )
  );

  // Reject non-admin self-approval or self-featured
  await assertFails(
    aliceDb.collection("listings").doc("ad_self_approve").set(
      validListingPayload(ALICE_UID, { status: "approved" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("ad_self_feat").set(
      validListingPayload(ALICE_UID, { featured: true })
    )
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("listings").doc("ad_future").set(
      validListingPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Bob cannot read Alice's pending listing
  await assertFails(bobDb.collection("listings").doc("ad_1").get());

  // Alice can list her own listings with where("userId", "==", ALICE_UID)
  await assertSucceeds(
    aliceDb.collection("listings").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list query on listings must fail for normal users
  await assertFails(bobDb.collection("listings").get());

  // Seed approved listing and verify Bob can read via status filter & increment view by 1
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("ad_pub").set(
      validListingPayload(ALICE_UID, { status: "approved", viewsCount: 5 })
    );
  });
  await assertSucceeds(
    bobDb.collection("listings").where("status", "==", "approved").get()
  );
  await assertSucceeds(
    bobDb.collection("listings").doc("ad_pub").update({ viewsCount: 6 })
  );
  // Reject arbitrary view jump
  await assertFails(
    bobDb.collection("listings").doc("ad_pub").update({ viewsCount: 99 })
  );
  // Bob cannot hijack Alice's listing title
  await assertFails(
    bobDb.collection("listings").doc("ad_pub").update({
      title: "إعلان مخترق",
      updatedAt: pastTime(500),
    })
  );
});

test("Admin security: spoofed unverified email denied; verified admin succeeds", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("ad_pend").set(
      validListingPayload(ALICE_UID, { status: "pending" })
    );
    await ctx.firestore().collection("shops").doc("shop_pend").set(
      validShopPayload(ALICE_UID, { status: "pending" })
    );
  });

  // Spoof attack: matching email but email_verified = false
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("listings").doc("ad_pend").update({
      status: "approved",
      updatedAt: pastTime(500),
    })
  );

  // Real verified admin
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("listings").doc("ad_pend").update({
      status: "approved",
      featured: true,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("shops").doc("shop_pend").update({
      status: "approved",
      verified: true,
      featured: true,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("categories").doc("cat_1").set({
      nameAr: "رياضة",
      nameFr: "Sport",
      iconKey: "category",
      section: "classified",
      sortOrder: 50,
      active: true,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    })
  );
});

test("Shops, reviews, and reports security invariants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("shops").doc("shop_1").set(validShopPayload(ALICE_UID))
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc("shop_1").update({ status: "approved" });
  });
  await assertSucceeds(
    bobDb.collection("shops").where("status", "==", "approved").get()
  );

  // Bob submits review on approved shop
  await assertSucceeds(
    bobDb.collection("shops").doc("shop_1").collection("reviews").doc("rev_1").set({
      shopId: "shop_1",
      userId: BOB_UID,
      authorName: "بوب",
      rating: 5,
      comment: "تعامل ممتاز وخدمة سريعة.",
      status: "published",
      createdAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("shops").doc("shop_1").collection("reviews").where("status", "==", "published").get()
  );

  // Bob submits safety report; Alice cannot read Bob's report
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      reporterName: "بوب",
      targetType: "shop",
      targetId: "shop_1",
      targetTitle: "متجر النور",
      reason: "إعلان مضلل أو غير صحيح",
      details: "تفاصيل للاختبار",
      status: "open",
      createdAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").get());
});
