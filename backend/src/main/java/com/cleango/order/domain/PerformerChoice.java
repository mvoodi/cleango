package com.cleango.order.domain;

/** How the client chose who will do the job. */
public enum PerformerChoice {
  /** "Любой свободный": the order goes to the open feed. */
  ANY,
  /** A personal offer to one independent cleaner. */
  CLEANER,
  /** An order addressed to one company. */
  COMPANY
}
