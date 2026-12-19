"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const {
  DELIVERY_STATES,
  normalizeDeliveryStatus,
  canTransitionStatus,
  canAccessRoom,
  computeDeliveryTransition,
  computeReadTransition,
} = require("./receipts");

test("normalizeDeliveryStatus derives SENT -> DELIVERED -> READ accurately", () => {
  assert.equal(normalizeDeliveryStatus("SENT", {}), DELIVERY_STATES.SENT);
  assert.equal(normalizeDeliveryStatus("DELIVERED", {}), DELIVERY_STATES.DELIVERED);
  assert.equal(normalizeDeliveryStatus("SENT", { deliveredAt: 1000 }), DELIVERY_STATES.DELIVERED);
  assert.equal(normalizeDeliveryStatus("DELIVERED", { readAt: 2000 }), DELIVERY_STATES.READ);
  assert.equal(normalizeDeliveryStatus("SENT", { readBy: ["bob"] }), DELIVERY_STATES.READ);
});

test("canTransitionStatus prevents downgrading READ or DELIVERED receipts", () => {
  assert.equal(canTransitionStatus("SENT", "DELIVERED"), true);
  assert.equal(canTransitionStatus("SENT", "READ"), true);
  assert.equal(canTransitionStatus("DELIVERED", "READ"), true);
  assert.equal(canTransitionStatus("DELIVERED", "SENT"), false);
  assert.equal(canTransitionStatus("READ", "DELIVERED"), false);
  assert.equal(canTransitionStatus("READ", "SENT"), false);
});

test("computeDeliveryTransition marks peer SENT messages as DELIVERED and skips own/already-delivered", () => {
  assert.equal(
    computeDeliveryTransition({ authorUid: "alice", deliveryStatus: "SENT" }, "alice"),
    null,
  );
  assert.deepEqual(
    computeDeliveryTransition({ authorUid: "alice", deliveryStatus: "SENT" }, "bob"),
    { deliveryStatus: "DELIVERED", needsDeliveredAt: true },
  );
  assert.equal(
    computeDeliveryTransition({ authorUid: "alice", deliveryStatus: "DELIVERED", deliveredAt: 123 }, "bob"),
    null,
  );
  assert.equal(
    computeDeliveryTransition({ authorUid: "alice", deliveryStatus: "READ", readAt: 456 }, "bob"),
    null,
  );
});

test("computeReadTransition promotes SENT/DELIVERED to READ, adds reader UID, and is idempotent", () => {
  assert.equal(
    computeReadTransition({ authorUid: "alice", deliveryStatus: "SENT" }, "alice"),
    null,
  );
  assert.deepEqual(
    computeReadTransition({ authorUid: "alice", deliveryStatus: "SENT", readBy: [] }, "bob"),
    {
      deliveryStatus: "READ",
      addReadByUid: "bob",
      needsDeliveredAt: true,
      needsReadAt: true,
    },
  );
  assert.deepEqual(
    computeReadTransition(
      { authorUid: "alice", deliveryStatus: "DELIVERED", deliveredAt: 100, readBy: [] },
      "bob",
    ),
    {
      deliveryStatus: "READ",
      addReadByUid: "bob",
      needsDeliveredAt: false,
      needsReadAt: true,
    },
  );
  assert.equal(
    computeReadTransition(
      { authorUid: "alice", deliveryStatus: "READ", deliveredAt: 100, readAt: 200, readBy: ["bob"] },
      "bob",
    ),
    null,
  );
});

test("canAccessRoom enforces membership and publicRoom access", () => {
  assert.equal(canAccessRoom({ publicRoom: false, ownerId: "alice", memberUids: ["alice", "bob"] }, "bob"), true);
  assert.equal(canAccessRoom({ publicRoom: false, ownerId: "alice", memberUids: ["alice", "bob"] }, "charlie"), false);
  assert.equal(canAccessRoom({ publicRoom: true, ownerId: "alice", memberUids: ["alice"] }, "charlie"), true);
  assert.equal(canAccessRoom(null, "bob"), false);
});
