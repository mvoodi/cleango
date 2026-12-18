package com.cleango.admin.service;

import com.cleango.admin.dto.CreateOperatorRequest;
import com.cleango.admin.event.AccountBlockChangedEvent;
import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.security.Role;
import com.cleango.common.web.PageResponse;
import com.cleango.order.dto.OrderParticipants;
import com.cleango.order.service.OrderService;
import com.cleango.support.service.SupportDeskService;
import com.cleango.user.domain.UserStatus;
import com.cleango.user.dto.AccountState;
import com.cleango.user.dto.AdminUserView;
import com.cleango.user.service.AccountService;
import com.cleango.user.service.AccountService.NewAccount;
import com.cleango.user.service.UserService;
import java.time.Instant;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Account management by the main administrator: search, blocks and support operators. */
@Service
public class AdminUserService {

  private static final String TARGET = "USER";
  private static final Locale RUSSIAN = Locale.forLanguageTag("ru");

  private final UserService userService;
  private final AccountService accountService;
  private final OrderService orderService;
  private final SupportDeskService supportDesk;
  private final AuditService audit;
  private final MessageSource messages;
  private final ApplicationEventPublisher events;

  public AdminUserService(UserService userService, AccountService accountService,
      OrderService orderService, SupportDeskService supportDesk, AuditService audit,
      MessageSource messages, ApplicationEventPublisher events) {
    this.userService = userService;
    this.accountService = accountService;
    this.orderService = orderService;
    this.supportDesk = supportDesk;
    this.audit = audit;
    this.messages = messages;
    this.events = events;
  }

  /** Searches accounts by name, phone or e-mail, optionally by role and status. */
  @Transactional(readOnly = true)
  public PageResponse<AdminUserView> search(String query, Role role, UserStatus status,
      int page, int size) {
    return userService.search(query, role, status, page, size);
  }

  /** Returns one account. */
  @Transactional(readOnly = true)
  public AdminUserView get(long userId) {
    return userService.getAdminView(userId);
  }

  /**
   * Blocks an account for a period or permanently. Its unfinished orders are handed to support
   * as tickets, and the user gets an e-mail with the reason.
   */
  @Transactional
  public AdminUserView block(long adminId, long userId, String reason, Instant until) {
    AdminUserView view = userService.block(userId, reason.trim(), until);
    audit.record(adminId, AuditAction.USER_BLOCKED, TARGET, userId,
        until == null ? reason : reason + " (до " + until + ")");
    for (Long orderId : orderService.findActiveOrderIdsOf(userId)) {
      OrderParticipants order = orderService.getParticipants(orderId);
      supportDesk.openSystemTicket(userId, orderId,
          text("support.system.blockedSubject", order.number()),
          text("support.system.blockedText", view.fullName(), order.number(), reason));
    }
    events.publishEvent(new AccountBlockChangedEvent(userId, true, reason, until));
    return view;
  }

  /** Lifts a block. */
  @Transactional
  public AdminUserView unblock(long adminId, long userId) {
    AdminUserView view = userService.unblock(userId);
    audit.record(adminId, AuditAction.USER_UNBLOCKED, TARGET, userId, null);
    events.publishEvent(new AccountBlockChangedEvent(userId, false, null, null));
    return view;
  }

  /** Creates a support operator account; the operator can sign in at once. */
  @Transactional
  public AdminUserView createOperator(long adminId, CreateOperatorRequest request) {
    AccountState account = accountService.createStaff(new NewAccount(request.phone(),
        request.email(), request.password(), request.fullName()), Role.SUPPORT);
    audit.record(adminId, AuditAction.OPERATOR_CREATED, TARGET, account.id(), request.email());
    return userService.getAdminView(account.id());
  }

  private String text(String key, Object... arguments) {
    return messages.getMessage(key, arguments, RUSSIAN);
  }
}
