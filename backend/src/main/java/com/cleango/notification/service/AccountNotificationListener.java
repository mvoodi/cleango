package com.cleango.notification.service;

import com.cleango.admin.event.AccountBlockChangedEvent;
import com.cleango.cleaner.event.CleanerApplicationReviewedEvent;
import com.cleango.company.event.CompanyApplicationReviewedEvent;
import com.cleango.company.event.CompanyInvitationCreatedEvent;
import com.cleango.notification.domain.NotificationType;
import com.cleango.notification.service.NotificationService.Message;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/** Notifications about applications and invitations; decisions are also sent by e-mail. */
@Component
public class AccountNotificationListener {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Asia/Bishkek"));

  private final NotificationService notifications;

  public AccountNotificationListener(NotificationService notifications) {
    this.notifications = notifications;
  }

  /** Tells the applicant the decision on the cleaner application. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onCleanerReviewed(CleanerApplicationReviewedEvent event) {
    String key = event.approved() ? "notify.cleaner.approved" : "notify.cleaner.rejected";
    notifications.notifyWithEmail(event.userId(), new Message(NotificationType.APPLICATION, key,
        "/profile/cleaner", event.reason()));
  }

  /** Tells the owner the decision on the company application. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onCompanyReviewed(CompanyApplicationReviewedEvent event) {
    String key = event.approved() ? "notify.company.approved" : "notify.company.rejected";
    notifications.notifyWithEmail(event.ownerId(), new Message(NotificationType.APPLICATION, key,
        "/profile/company", event.companyName(), event.reason()));
  }

  /** Tells a user about an invitation to a company's staff. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onInvitation(CompanyInvitationCreatedEvent event) {
    notifications.notify(event.userId(), new Message(NotificationType.INVITATION,
        "notify.company.invitation", "/profile/invitations", event.companyName()));
  }

  /** Tells the user about a block (with the reason and the end date) or its lifting. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onBlockChanged(AccountBlockChangedEvent event) {
    if (!event.blocked()) {
      notifications.notifyWithEmail(event.userId(), new Message(NotificationType.ACCOUNT,
          "notify.account.unblocked", "/profile"));
      return;
    }
    String key = event.until() == null ? "notify.account.blocked" : "notify.account.blockedUntil";
    String until = event.until() == null ? "" : DATE_TIME.format(event.until());
    notifications.notifyWithEmail(event.userId(), new Message(NotificationType.ACCOUNT, key,
        "/profile", event.reason(), until));
  }
}
