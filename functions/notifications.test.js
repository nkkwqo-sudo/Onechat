"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  sanitizeNotificationPreview,
  extractRecipientTokens,
  chunkItems,
  buildMessagePushMulticast,
  buildCallPushMulticast,
  buildAppUpdatePushMulticast,
  collectInvalidTokenRefs,
} = require("./notifications");

test("sanitizeNotificationPreview never leaks encrypted ciphertext or E2EE prefix", () => {
  assert.equal(
    sanitizeNotificationPreview({
      messageType: "TEXT",
      encrypted: true,
      ciphertext: "base64SecretCiphertext==",
    }),
    "🔒 Новое сообщение",
  );
  assert.equal(
    sanitizeNotificationPreview({
      messageType: "TEXT",
      encrypted: false,
      ciphertext: "E2EE:abcdef",
    }),
    "🔒 Новое сообщение",
  );
  assert.equal(
    sanitizeNotificationPreview({
      messageType: "TEXT",
      encrypted: false,
      ciphertext: "Привет, как дела?",
    }),
    "Привет, как дела?",
  );
  assert.equal(
    sanitizeNotificationPreview({
      messageType: "POLL",
      pollQuestion: "Когда релиз?",
    }),
    "📊 Опрос: Когда релиз?",
  );
  assert.equal(
    sanitizeNotificationPreview({ messageType: "VOICE" }),
    "🎤 Голосовое сообщение",
  );
  assert.equal(
    sanitizeNotificationPreview({
      messageType: "IMAGE",
      mediaMimeType: "image/gif",
      mediaFileName: "party.gif",
    }),
    "🎞 GIF",
  );
});

test("extractRecipientTokens deduplicates and filters short tokens", () => {
  const refA = { id: "a" };
  const refB = { id: "b" };
  const result = extractRecipientTokens([
    { ref: { id: "short" }, data: () => ({ token: "too_short" }) },
    { ref: refA, data: () => ({ token: "fcm_token_valid_1234567890" }) },
    { ref: { id: "dup" }, data: () => ({ token: "fcm_token_valid_1234567890" }) },
    { ref: refB, data: () => ({ token: "fcm_token_second_1234567890" }) },
  ]);
  assert.deepEqual(result.tokens, [
    "fcm_token_valid_1234567890",
    "fcm_token_second_1234567890",
  ]);
  assert.deepEqual(result.refs, [refA, refB]);
});

test("buildMessagePushMulticast builds external Android push with deep-link chatId", () => {
  const payload = buildMessagePushMulticast({
    tokens: ["tok_1234567890123456"],
    chatId: "grp_dev",
    chatTitle: "Разработка Notechat",
    senderName: "Алиса",
    messageId: "msg_99",
    preview: "Сборка готова",
    senderUid: "u_alice",
  });
  assert.equal(payload.notification.title, "Разработка Notechat");
  assert.equal(payload.notification.body, "Алиса: Сборка готова");
  assert.equal(payload.android.priority, "high");
  assert.equal(payload.android.notification.channelId, "nova_messages_channel");
  assert.equal(payload.data.type, "MESSAGE");
  assert.equal(payload.data.chatId, "grp_dev");
  assert.equal(payload.data.open_chat_id, "grp_dev");
});

test("buildCallPushMulticast and buildAppUpdatePushMulticast produce expected payloads", () => {
  const callPayload = buildCallPushMulticast({
    tokens: ["tok_1234567890123456"],
    callId: "call_77",
    callerName: "Максим",
    callType: "VOICE",
    callerUid: "u_max",
  });
  assert.equal(callPayload.android.notification.channelId, "nova_calls_channel");
  assert.equal(callPayload.data.type, "CALL");
  assert.equal(callPayload.data.callId, "call_77");
  assert.equal(callPayload.data.call_id, "call_77");

  const updatePayload = buildAppUpdatePushMulticast({
    tokens: ["tok_1234567890123456"],
    releaseId: "v2_5",
    versionCode: 25,
    versionName: "2.5.0",
    title: "Notechat 2.5.0",
    changelog: "Стикерпаки из Cloud Storage и внешние push",
    releaseUrl: "https://notechat.app/releases/2.5.0",
    isMandatory: false,
  });
  assert.equal(updatePayload.android.notification.channelId, "nova_updates_channel");
  assert.equal(updatePayload.data.type, "APP_UPDATE");
  assert.equal(updatePayload.data.open_updates_dialog, "true");
  assert.equal(updatePayload.data.versionCode, "25");
  assert.equal(updatePayload.data.versionName, "2.5.0");
  assert.equal(updatePayload.data.isMandatory, "false");
});

test("chunkItems and collectInvalidTokenRefs batch and identify stale registrations", () => {
  assert.deepEqual(chunkItems([1, 2, 3, 4, 5], 2), [[1, 2], [3, 4], [5]]);
  const r1 = { path: "users/u1/devices/d1" };
  const r2 = { path: "users/u2/devices/d2" };
  const stale = collectInvalidTokenRefs([r1, r2], {
    responses: [
      { success: true },
      { success: false, error: { code: "messaging/registration-token-not-registered" } },
    ],
  });
  assert.deepEqual(stale, [r2]);
});
