"use strict";

const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const {
  DELIVERY_STATES,
  normalizeDeliveryStatus,
  canAccessRoom,
  computeDeliveryTransition,
  computeReadTransition,
} = require("./receipts");
const {
  MAX_TOKENS_PER_BATCH,
  sanitizeNotificationPreview,
  extractRecipientTokens,
  chunkItems,
  buildMessagePushMulticast,
  buildCallPushMulticast,
  buildAppUpdatePushMulticast,
  collectInvalidTokenRefs,
} = require("./notifications");

if (!admin.apps.length) {
  admin.initializeApp();
}

const DATABASE_ID = "ai-studio-android-nova-913a4bc6-715f-4944-acdd-8839199025f3";
const db = getFirestore(admin.app(), DATABASE_ID);

async function sendMulticastAndPrune(deviceDocs, buildPayloadFn) {
  const { tokens, refs } = extractRecipientTokens(deviceDocs);
  if (tokens.length === 0) return;

  const tokenChunks = chunkItems(tokens, MAX_TOKENS_PER_BATCH);
  const refChunks = chunkItems(refs, MAX_TOKENS_PER_BATCH);

  await Promise.all(
    tokenChunks.map(async (tokenBatch, idx) => {
      try {
        const message = buildPayloadFn(tokenBatch);
        const resp = await admin.messaging().sendEachForMulticast(message);
        const staleRefs = collectInvalidTokenRefs(refChunks[idx], resp);
        if (staleRefs.length > 0) {
          await Promise.all(staleRefs.map((ref) => ref.delete().catch(() => null)));
        }
      } catch (err) {
        console.warn("FCM multicast batch error:", err && err.message ? err.message : err);
      }
    }),
  );
}

/**
 * Real-time trigger when a new chat message document is created:
 * - Ensures initial deliveryStatus is SENT (or READ for self-notes/AI chats).
 * - Automatically advances deliveryStatus to DELIVERED in real time when at least
 *   one recipient member is currently online in the directory.
 * - Dispatches external FCM push notifications to all recipient device tokens.
 */
exports.onMessageCreatedReceipt = onDocumentCreated(
  {
    document: "chats/{chatId}/messages/{messageId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const msg = snap.data() || {};
    const { chatId, messageId } = event.params;
    const authorUid = msg.authorUid || msg.senderId || "";
    const members = Array.isArray(msg.memberUids) ? msg.memberUids : [];
    const recipients = members.filter((uid) => uid && uid !== authorUid);

    if (msg.senderType === "AI" || recipients.length === 0) {
      if (msg.deliveryStatus !== DELIVERY_STATES.READ || !msg.readAt) {
        await snap.ref.update({
          deliveryStatus: DELIVERY_STATES.READ,
          deliveredAt: msg.deliveredAt || FieldValue.serverTimestamp(),
          readAt: msg.readAt || FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
      return;
    }

    const current = normalizeDeliveryStatus(msg.deliveryStatus, msg);

    // Check online presence + chat room metadata + recipient device tokens in parallel.
    const cappedRecipients = recipients.slice(0, 20);
    const [onlineChecks, chatSnap, ...deviceSnaps] = await Promise.all([
      Promise.all(
        recipients.slice(0, 10).map((uid) =>
          db.collection("directory").doc(uid).get().catch(() => null),
        ),
      ),
      db.collection("chats").doc(chatId).get().catch(() => null),
      ...cappedRecipients.map((uid) =>
        db.collection("users").doc(uid).collection("devices").limit(5).get().catch(() => null),
      ),
    ]);

    const anyRecipientOnline = onlineChecks.some((doc) => {
      if (!doc || !doc.exists) return false;
      const profile = doc.data() || {};
      return profile.online === true && profile.status !== "INVISIBLE";
    });

    if (current !== DELIVERY_STATES.READ) {
      if (anyRecipientOnline && current === DELIVERY_STATES.SENT) {
        await snap.ref.update({
          deliveryStatus: DELIVERY_STATES.DELIVERED,
          deliveredAt: msg.deliveredAt || FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      } else if (!msg.deliveryStatus) {
        await snap.ref.update({
          deliveryStatus: DELIVERY_STATES.SENT,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }

    const deviceDocs = deviceSnaps.flatMap((qSnap) => (qSnap && Array.isArray(qSnap.docs) ? qSnap.docs : []));
    if (deviceDocs.length > 0) {
      const chatData = chatSnap && chatSnap.exists ? chatSnap.data() || {} : {};
      const chatTitle =
        chatData.chatType === "DIRECT"
          ? msg.senderName || "Notechat"
          : chatData.title || msg.senderName || "Notechat";
      const preview = sanitizeNotificationPreview(msg);
      await sendMulticastAndPrune(deviceDocs, (tokens) =>
        buildMessagePushMulticast({
          tokens,
          chatId,
          chatTitle,
          senderName: msg.senderName || "",
          messageId,
          preview,
          senderUid: authorUid,
        }),
      );
    }
  },
);

/**
 * Real-time trigger when an incoming call document is created:
 * Sends high-priority FCM push to callee device tokens so notifications appear outside the app.
 */
exports.onCallCreatedPush = onDocumentCreated(
  {
    document: "calls/{callId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const call = snap.data() || {};
    const { callId } = event.params;
    if (call.status !== "RINGING" || !call.calleeUid) return;

    const deviceSnap = await db
      .collection("users")
      .doc(call.calleeUid)
      .collection("devices")
      .limit(8)
      .get()
      .catch(() => null);
    if (!deviceSnap || deviceSnap.empty) return;

    await sendMulticastAndPrune(deviceSnap.docs, (tokens) =>
      buildCallPushMulticast({
        tokens,
        callId,
        callerName: call.callerName || "Абонент Notechat",
        callType: call.callType || "VOICE",
        callerUid: call.callerUid || "",
      }),
    );
  },
);

/**
 * Real-time trigger when a new release/update document is published to `appUpdates/{releaseId}`:
 * Broadcasts an external update notification payload to registered Android devices.
 */
exports.onAppUpdateCreatedPush = onDocumentCreated(
  {
    document: "appUpdates/{releaseId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const release = snap.data() || {};
    const { releaseId } = event.params;
    const versionCode = Number(release.versionCode || 0);
    if (!versionCode) return;

    const deviceGroupSnap = await db
      .collectionGroup("devices")
      .limit(1000)
      .get()
      .catch(() => null);
    if (!deviceGroupSnap || deviceGroupSnap.empty) return;

    await sendMulticastAndPrune(deviceGroupSnap.docs, (tokens) =>
      buildAppUpdatePushMulticast({
        tokens,
        releaseId,
        versionCode,
        versionName: release.versionName || `${versionCode}.0`,
        title: release.title || "",
        changelog: release.changelog || "",
        releaseUrl: release.releaseUrl || "",
        isMandatory: release.isMandatory === true,
      }),
    );
  },
);

/**
 * HTTPS Callable Cloud Function:
 * Marks incoming messages in a chat as DELIVERED in real time when recipient device syncs.
 */
exports.acknowledgeMessageDelivery = onCall(
  { region: "us-central1" },
  async (request) => {
    const uid = request.auth && request.auth.uid;
    if (!uid) {
      throw new HttpsError("unauthenticated", "Authentication required.");
    }

    const data = request.data || {};
    const chatId = typeof data.chatId === "string" ? data.chatId.trim() : "";
    const messageIds = Array.isArray(data.messageIds)
      ? data.messageIds.filter((id) => typeof id === "string" && id.trim().length > 0).slice(0, 30)
      : [];

    if (!chatId || messageIds.length === 0) {
      return { updatedCount: 0 };
    }

    const chatRef = db.collection("chats").doc(chatId);
    const chatSnap = await chatRef.get();
    if (!chatSnap.exists || !canAccessRoom(chatSnap.data(), uid)) {
      throw new HttpsError("permission-denied", "Not a participant of this chat.");
    }

    const msgRefs = messageIds.map((id) => chatRef.collection("messages").doc(id));
    const msgSnaps = await db.getAll(...msgRefs);

    const batch = db.batch();
    let updatedCount = 0;

    msgSnaps.forEach((docSnap) => {
      if (!docSnap.exists) return;
      const transition = computeDeliveryTransition(docSnap.data(), uid);
      if (!transition) return;

      const patch = {
        deliveryStatus: transition.deliveryStatus,
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (transition.needsDeliveredAt) {
        patch.deliveredAt = FieldValue.serverTimestamp();
      }
      batch.update(docSnap.ref, patch);
      updatedCount += 1;
    });

    if (updatedCount > 0) {
      await batch.commit();
    }

    return { updatedCount, status: DELIVERY_STATES.DELIVERED };
  },
);

/**
 * HTTPS Callable Cloud Function:
 * Atomically promotes messages to READ and records the reader's UID in readBy
 * when the recipient views the conversation.
 */
exports.markConversationMessagesRead = onCall(
  { region: "us-central1" },
  async (request) => {
    const uid = request.auth && request.auth.uid;
    if (!uid) {
      throw new HttpsError("unauthenticated", "Authentication required.");
    }

    const data = request.data || {};
    const chatId = typeof data.chatId === "string" ? data.chatId.trim() : "";
    const messageIds = Array.isArray(data.messageIds)
      ? data.messageIds.filter((id) => typeof id === "string" && id.trim().length > 0).slice(0, 30)
      : [];

    if (!chatId || messageIds.length === 0) {
      return { updatedCount: 0 };
    }

    const chatRef = db.collection("chats").doc(chatId);
    const chatSnap = await chatRef.get();
    if (!chatSnap.exists || !canAccessRoom(chatSnap.data(), uid)) {
      throw new HttpsError("permission-denied", "Not a participant of this chat.");
    }

    const msgRefs = messageIds.map((id) => chatRef.collection("messages").doc(id));
    const msgSnaps = await db.getAll(...msgRefs);

    const batch = db.batch();
    let updatedCount = 0;

    msgSnaps.forEach((docSnap) => {
      if (!docSnap.exists) return;
      const transition = computeReadTransition(docSnap.data(), uid);
      if (!transition) return;

      const patch = {
        deliveryStatus: transition.deliveryStatus,
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (transition.addReadByUid) {
        patch.readBy = FieldValue.arrayUnion(transition.addReadByUid);
      }
      if (transition.needsDeliveredAt) {
        patch.deliveredAt = FieldValue.serverTimestamp();
      }
      if (transition.needsReadAt) {
        patch.readAt = FieldValue.serverTimestamp();
      }
      batch.update(docSnap.ref, patch);
      updatedCount += 1;
    });

    if (updatedCount > 0) {
      await batch.commit();
    }

    return { updatedCount, status: DELIVERY_STATES.READ };
  },
);
