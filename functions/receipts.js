"use strict";

const DELIVERY_STATES = Object.freeze({
  SENT: "SENT",
  DELIVERED: "DELIVERED",
  READ: "READ",
});

const STATUS_RANK = Object.freeze({
  SENT: 1,
  DELIVERED: 2,
  READ: 3,
});

function normalizeDeliveryStatus(rawStatus, message = {}) {
  const readBy = Array.isArray(message.readBy) ? message.readBy : [];
  if (message.readAt != null || rawStatus === DELIVERY_STATES.READ || readBy.length > 0) {
    return DELIVERY_STATES.READ;
  }
  if (message.deliveredAt != null || rawStatus === DELIVERY_STATES.DELIVERED) {
    return DELIVERY_STATES.DELIVERED;
  }
  return DELIVERY_STATES.SENT;
}

function canTransitionStatus(currentStatus, targetStatus) {
  const curRank = STATUS_RANK[currentStatus] || STATUS_RANK.SENT;
  const nextRank = STATUS_RANK[targetStatus] || STATUS_RANK.SENT;
  return nextRank >= curRank;
}

function canAccessRoom(chatData, uid) {
  if (!chatData || !uid) return false;
  if (chatData.publicRoom === true) return true;
  if (chatData.ownerId === uid) return true;
  const members = Array.isArray(chatData.memberUids) ? chatData.memberUids : [];
  return members.includes(uid);
}

/**
 * Computes monotonic server-side update fields for SENT -> DELIVERED transition.
 * Returns null if the message does not need updating (e.g., own message or already DELIVERED/READ).
 */
function computeDeliveryTransition(message, actorUid) {
  if (!message || !actorUid) return null;
  if (message.authorUid === actorUid || message.senderId === actorUid) return null;

  const currentStatus = normalizeDeliveryStatus(message.deliveryStatus, message);
  if (currentStatus === DELIVERY_STATES.READ || currentStatus === DELIVERY_STATES.DELIVERED) {
    return null;
  }
  if (!canTransitionStatus(currentStatus, DELIVERY_STATES.DELIVERED)) {
    return null;
  }

  return {
    deliveryStatus: DELIVERY_STATES.DELIVERED,
    needsDeliveredAt: message.deliveredAt == null,
  };
}

/**
 * Computes monotonic server-side update fields for SENT/DELIVERED -> READ transition.
 * Preserves existing deliveredAt/readAt timestamps and deduplicates readBy.
 */
function computeReadTransition(message, actorUid) {
  if (!message || !actorUid) return null;
  if (message.authorUid === actorUid || message.senderId === actorUid) return null;

  const currentReadBy = Array.isArray(message.readBy)
    ? message.readBy.filter((id) => typeof id === "string" && id.length > 0)
    : [];
  const alreadyReadByActor = currentReadBy.includes(actorUid);
  const currentStatus = normalizeDeliveryStatus(message.deliveryStatus, message);

  if (alreadyReadByActor && currentStatus === DELIVERY_STATES.READ && message.readAt != null) {
    return null;
  }

  return {
    deliveryStatus: DELIVERY_STATES.READ,
    addReadByUid: alreadyReadByActor ? null : actorUid,
    needsDeliveredAt: message.deliveredAt == null,
    needsReadAt: message.readAt == null,
  };
}

module.exports = {
  DELIVERY_STATES,
  normalizeDeliveryStatus,
  canTransitionStatus,
  canAccessRoom,
  computeDeliveryTransition,
  computeReadTransition,
};
