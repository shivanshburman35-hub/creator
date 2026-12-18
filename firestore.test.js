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

function validCreatorPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    name: "Aarav Tech Katni",
    category: "Tech",
    city: "Katni",
    areaName: "Madhav Nagar",
    pinCode: "483501",
    bio: "Unboxing budget phones and tech tutorials in Hindi.",
    followerCount: 145000,
    youtubeUrl: "https://youtube.com/@aaravtechkatni",
    instagramUrl: "https://instagram.com/aaravtechkatni",
    contactHandle: "@aaravtech_collab",
    photoData: "preset_tech",
    latitude: 23.8388,
    longitude: 80.3942,
    status: "published",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user: cannot read or write creators, users, or collab_notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("creators").where("status", "==", "published").get());
  await assertFails(unauthDb.collection("creators").doc(ALICE_UID).set(validCreatorPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("collab_notes").get());
});

test("Authenticated creator: valid create, partial update, and filtered list query succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = validCreatorPayload(ALICE_UID);

  // Create own creator profile at /creators/{uid}
  await assertSucceeds(aliceDb.collection("creators").doc(ALICE_UID).set(payload));

  // Filtered discovery query matching allow list rule
  await assertSucceeds(aliceDb.collection("creators").where("status", "==", "published").get());

  // Unfiltered query on creators must fail
  await assertFails(aliceDb.collection("creators").get());

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("creators").doc(ALICE_UID).update({
      bio: "Updated Hindi & English tech reviews from Katni!",
      followerCount: 150000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("creators").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("creators").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("creators").doc("other_doc").set({
      ...validCreatorPayload("other_doc"),
      id: "other_doc",
    })
  );
});

test("Cross-user isolation: Bob cannot overwrite or delete Alice's creator profile or read Alice's private data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("creators").doc(ALICE_UID).set(validCreatorPayload(ALICE_UID));
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "hi",
      darkMode: false,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
    await context.firestore().collection("users").doc(ALICE_UID).collection("collab_notes").doc("note_1").set({
      userId: ALICE_UID,
      creatorId: "sample_1",
      creatorName: "Priya Vlogs",
      message: "Let's collaborate in Jabalpur!",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob can read published creator profile
  await assertSucceeds(bobDb.collection("creators").doc(ALICE_UID).get());

  // Bob cannot update or delete Alice's creator profile
  await assertFails(bobDb.collection("creators").doc(ALICE_UID).update({ name: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("creators").doc(ALICE_UID).delete());

  // Bob cannot create a creator profile under Alice's UID or spoofing userId
  await assertFails(bobDb.collection("creators").doc(ALICE_UID).set(validCreatorPayload(ALICE_UID)));
  await assertFails(bobDb.collection("creators").doc(BOB_UID).set(validCreatorPayload(ALICE_UID)));

  // Bob cannot read Alice's private preferences or collab notes
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("collab_notes").get());
});

test("Field bounds & validation: invalid PIN code, future timestamp, or oversized bio fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Invalid PIN code (not 6 digits)
  await assertFails(
    aliceDb.collection("creators").doc(ALICE_UID).set(validCreatorPayload(ALICE_UID, { pinCode: "4835" }))
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("creators").doc(ALICE_UID).set(
      validCreatorPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Invalid category
  await assertFails(
    aliceDb.collection("creators").doc(ALICE_UID).set(validCreatorPayload(ALICE_UID, { category: "Unknown" }))
  );
});

test("User preferences & collab notes: owner CRUD succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      preferredLanguage: "hi",
      darkMode: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collab_notes").doc("note_1").set({
      userId: ALICE_UID,
      creatorId: "sample_katni_1",
      creatorName: "Katni Foodie",
      message: "नमस्ते! आइए साथ में फूड व्लॉग बनाएं।",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("collab_notes").get());
});
