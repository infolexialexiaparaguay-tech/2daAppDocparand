const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_abogada_123";
const BOB_UID = "bob_litigante_456";
const ADMIN_UID = "admin_estudio_999";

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

test("Usuario no autenticado: bloqueado para leer o escribir perfiles y expedientes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("expedientes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_1").set({
      userId: ALICE_UID,
      caratula: "Banco c/ Deudor s/ Ejecutivo",
      numeroExpediente: "104/2026",
      juzgado: "Juzgado Civil 4to Turno",
      categoria: "EJECUTIVO",
      estado: "ACTIVO",
      montoGs: 50000000,
      vigilanciaActiva: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Perfil de usuario: creación, actualización permitida, y bloqueo de campos fantasmas o cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dra. María González",
      email: "maria@estudio.py",
      role: "ABOGADO",
      planTier: "FREE",
      biometricEnabled: true,
      alertsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Actualización parcial permitida (rol + biometría)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ESTUDIO",
      biometricEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rechazar intento de cambiar createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rechazar campo fantasma
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      role: "ADMIN",
      planTier: "FREE",
      biometricEnabled: false,
      alertsEnabled: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob no puede leer perfil de Alice (aislamiento PII)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Expedientes: creación válida, actualización, bloqueo en estado ARCHIVADO y aislamiento entre usuarios", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_001").set({
      userId: ALICE_UID,
      caratula: "Pérez c/ Constructora Sur s/ Cobro",
      numeroExpediente: "458/2026",
      juzgado: "Juzgado Laboral 2do Turno",
      categoria: "LABORAL",
      estado: "ACTIVO",
      montoGs: 85000000,
      ultimaActuacion: "Providencia de apertura a prueba",
      proximoVencimiento: "2026-12-10",
      vigilanciaActiva: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Consulta list alineada a subcolección de usuario
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expedientes").get()
  );

  // Bob no puede listar ni leer expedientes de Alice
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expedientes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_001").get());

  // Rechazar campo id redundante (@DocumentId guard)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_002").set({
      id: "exp_002",
      userId: ALICE_UID,
      caratula: "Prueba ID",
      numeroExpediente: "99/2026",
      juzgado: "Civil 1ro",
      categoria: "CIVIL",
      estado: "ACTIVO",
      montoGs: 1000000,
      vigilanciaActiva: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Transición a estado terminal ARCHIVADO
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_001").update({
      estado: "ARCHIVADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Usuario estándar no puede editar expediente ya ARCHIVADO
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expedientes").doc("exp_001").update({
      estado: "ACTIVO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cálculos, Alertas y ChatMessages: validación estricta y bloqueo cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculos").doc("calc_1").set({
      userId: ALICE_UID,
      tipo: "HONORARIOS",
      titulo: "Juicio Ejecutivo 50M",
      montoBase: 50000000,
      resultadoMin: 825000,
      resultadoMax: 3300000,
      detalle: "Ejecutivo con oposición (1/3)",
      fundamentoLegal: "Art. 34 Ley 1376/88",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alertas").doc("alerta_1").set({
      userId: ALICE_UID,
      titulo: "Acordada CSJ sobre Mesa de Entrada Electrónica",
      resumen: "Actualización de horarios de notificaciones electrónicas en el Poder Judicial.",
      fuenteNombre: "CSJ Legislación",
      fuenteUrl: "https://www.csj.gov.py/legislacion/",
      categoria: "LEGISLACION",
      leida: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alertas").doc("alerta_1").update({
      leida: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "USER",
      texto: "¿Cuál es el plazo de prescripción laboral según el Código del Trabajo?",
      modo: "ESTANDAR",
      fuentes: ["https://www.bacn.gov.py/leyes-paraguayas"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rechazar timestamp futuro manipulado
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_fut").set({
      userId: ALICE_UID,
      role: "USER",
      texto: "Prueba tiempo futuro",
      modo: "ESTANDAR",
      fuentes: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob no puede leer alertas ni mensajes de Alice
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alertas").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});
