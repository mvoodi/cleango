package com.cleango.notification.dto;

import com.cleango.order.dto.FeedItem;

/** A change of the open order feed: a new card appears or a taken one disappears. */
public record FeedUpdatePush(Type type, long orderId, FeedItem item) {

  /** What happened to the card. */
  public enum Type { ADDED, REMOVED }
}
