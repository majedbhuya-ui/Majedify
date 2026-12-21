const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_majed";
const VIEWER_UID = "viewer_alice";
const OTHER_UID = "viewer_bob";
const ADMIN_EMAIL = "majedbhuya@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function viewerContext(uid = VIEWER_UID) {
  return testEnv.authenticatedContext(uid, {
    email: "viewer@example.com",
    email_verified: true,
  });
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

function sampleProject(overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    title: "Beat Sync Shake Preset",
    description: "Clean shake preset for Alight Motion edits.",
    categorySlug: "shake-effect",
    thumbnailUrl: "",
    thumbnailBase64: "",
    previewVideoUrl: "https://example.com/preview.mp4",
    xmlFileUrl: "",
    xmlFileName: "beat_shake.xml",
    hasEmbeddedXml: true,
    alightMotionUrl: "https://alight.link/example",
    featured: true,
    trending: false,
    published: true,
    downloadCount: 0,
    authorUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("projects").where("published", "==", true).get());
  await assertFails(unauth.collection("project_xmls").doc("proj_1").get());
  await assertFails(unauth.collection("users").doc(VIEWER_UID).collection("favourites").get());
  await assertFails(unauth.collection("download_events").get());
});

test("Verified admin can create, update, read drafts, and delete projects + XML", async () => {
  const db = adminContext().firestore();
  await assertSucceeds(db.collection("projects").doc("proj_1").set(sampleProject({ published: false })));
  await assertSucceeds(
    db.collection("project_xmls").doc("proj_1").set({
      xmlContent: "<scene><shape/></scene>",
      fileName: "beat_shake.xml",
      sizeBytes: 22,
      published: false,
      authorUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(db.collection("projects").get());
  await assertSucceeds(
    db.collection("projects").doc("proj_1").update({
      title: "Updated Shake Preset",
      published: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Ghost field shadow update rejected
  await assertFails(
    db.collection("projects").doc("proj_1").update({
      hackedFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(db.collection("projects").doc("proj_1").delete());
  await assertSucceeds(db.collection("project_xmls").doc("proj_1").delete());
});

test("Spoofed unverified admin email is rejected", async () => {
  const db = spoofedAdminContext().firestore();
  await assertFails(db.collection("projects").doc("proj_spoof").set(sampleProject({ authorUid: "spoof_uid" })));
});

test("Viewer can query published projects and increment download count by +1 only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("projects").doc("pub_1").set(sampleProject({ published: true, downloadCount: 5 }));
    await db.collection("projects").doc("draft_1").set(sampleProject({ published: false, downloadCount: 0 }));
    await db.collection("project_xmls").doc("pub_1").set({
      xmlContent: "<scene/>",
      fileName: "pub.xml",
      sizeBytes: 8,
      published: true,
      authorUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const viewerDb = viewerContext().firestore();
  // Aligned filtered query succeeds
  await assertSucceeds(viewerDb.collection("projects").where("published", "==", true).get());
  // Unfiltered query fails
  await assertFails(viewerDb.collection("projects").get());
  // Draft read fails
  await assertFails(viewerDb.collection("projects").doc("draft_1").get());
  // Published XML read succeeds
  await assertSucceeds(viewerDb.collection("project_xmls").doc("pub_1").get());
  // Atomic +1 download count increment succeeds
  await assertSucceeds(
    viewerDb.collection("projects").doc("pub_1").update({
      downloadCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Tampered +100 increment fails
  await assertFails(
    viewerDb.collection("projects").doc("pub_1").update({
      downloadCount: 106,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Viewer cannot edit title or delete
  await assertFails(
    viewerDb.collection("projects").doc("pub_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(viewerDb.collection("projects").doc("pub_1").delete());
  // Viewer can create download event, cannot read all events
  await assertSucceeds(
    viewerDb.collection("download_events").doc("evt_1").set({
      projectId: "pub_1",
      categorySlug: "shake-effect",
      downloadType: "xml",
      userId: VIEWER_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(viewerDb.collection("download_events").get());
});

test("Favourites are strictly isolated per user", async () => {
  const alice = viewerContext(VIEWER_UID).firestore();
  const bob = viewerContext(OTHER_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(VIEWER_UID).collection("favourites").doc("pub_1").set({
      projectId: "pub_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(alice.collection("users").doc(VIEWER_UID).collection("favourites").get());
  await assertFails(bob.collection("users").doc(VIEWER_UID).collection("favourites").get());
  await assertFails(
    bob.collection("users").doc(VIEWER_UID).collection("favourites").doc("pub_2").set({
      projectId: "pub_2",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin can read download analytics events; invalid future timestamps rejected", async () => {
  const adminDb = adminContext().firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(adminDb.collection("projects").doc("proj_future").set(sampleProject({ createdAt: future, updatedAt: future })));
  await assertSucceeds(adminDb.collection("download_events").get());
});
