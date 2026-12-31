const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sakaalak";
const ADMIN_EMAIL = "smdy12212722@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("products").doc("teff").set({
      name: "Teff",
      amharicName: "ጤፍ",
      categoryId: "deals",
      price: 90,
      oldPrice: 110,
      weightKg: 1,
      stock: 50,
      modelType: "sack",
      active: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Admin with verified email can CRUD products; customer can only read", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  const productPayload = {
    name: "Teff Flour 1kg",
    amharicName: "የጤፍ ዱቄት",
    categoryId: "deals",
    price: 90,
    oldPrice: 110,
    weightKg: 1.0,
    stock: 40,
    modelType: "sack",
    description: "Stone-milled Ethiopian teff flour",
    active: true,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  };

  await assertFails(aliceDb.collection("products").doc("teff").set(productPayload));
  await assertFails(spoofAdminDb.collection("products").doc("teff").set(productPayload));
  await assertSucceeds(adminDb.collection("products").doc("teff").set(productPayload));
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("products").doc("teff").get());

  // Partial update by admin succeeds
  await assertSucceeds(
    adminDb.collection("products").doc("teff").update({
      price: 95,
      stock: 38,
      updatedAt: pastTime(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    adminDb.collection("products").doc("teff").update({
      price: 95,
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject ghost field / @DocumentId 'id' inside doc body
  await assertFails(
    adminDb.collection("products").doc("teff2").set({
      ...productPayload,
      id: "teff2",
    })
  );

  await assertFails(aliceDb.collection("products").doc("teff").delete());
  await assertSucceeds(adminDb.collection("products").doc("teff").delete());
});

test("User profile isolation, role escalation prevention, cart & favorites", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const aliceProfile = {
    userId: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice Bekele",
    role: "customer",
    orderCount: 0,
    totalSpent: 0,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  };

  // Self-assigning admin role must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ ...aliceProfile, role: "admin" })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(aliceProfile));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").get());

  // Customer cannot elevate own role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastTime(1000),
    })
  );

  // Valid cart item CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("teff").set({
      productId: "teff",
      name: "Teff Flour 1kg",
      amharicName: "የጤፍ ዱቄት",
      price: 90,
      weightKg: 1.0,
      quantity: 2,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());

  // Valid favorite CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("teff").set({
      productId: "teff",
      name: "Teff Flour 1kg",
      price: 90,
      createdAt: pastTime(),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
});

test("Orders: owner creates and filters own orders; admin lists all and tracks status", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const orderPayload = {
    orderNumber: "VM-102030",
    userId: ALICE_UID,
    customerName: "Alice Bekele",
    customerEmail: "alice@example.com",
    customerPhone: "+251911223344",
    deliveryType: "Home delivery",
    deliveryArea: "Bole",
    deliveryStreet: "Woreda 03, near Edna Mall",
    paymentMethod: "telebirr",
    paymentStatus: "Awaiting Gateway",
    paymentReference: "TB-123456",
    subtotal: 280,
    deliveryFee: 150,
    total: 430,
    itemCount: 1,
    itemsSummary: "1x Natural Honey 500g (ETB 280)",
    status: "Confirmed",
    createdAt: pastTime(),
    updatedAt: pastTime(),
  };

  // Creating order with forged userId fails
  await assertFails(
    bobDb.collection("orders").doc("ord_forged").set(orderPayload)
  );

  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(orderPayload));
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get()); // Unfiltered list denied for non-admin
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(adminDb.collection("orders").get());

  // Customer cannot jump order to Delivered
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Delivered",
      updatedAt: pastTime(500),
    })
  );

  // Admin updates tracking status and payment status
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "On the way",
      paymentStatus: "Paid",
      trackingNote: "Rider left Bole depot",
      updatedAt: pastTime(500),
    })
  );

  // Customer cannot overwrite after admin moved past Confirmed
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Cancelled",
      updatedAt: pastTime(200),
    })
  );
});
