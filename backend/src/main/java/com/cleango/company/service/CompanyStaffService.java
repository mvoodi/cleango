package com.cleango.company.service;

import com.cleango.cleaner.dto.StaffMember;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.company.domain.Company;
import com.cleango.company.domain.CompanyInvitation;
import com.cleango.company.domain.CompanyInvitationRepository;
import com.cleango.company.domain.CompanyRepository;
import com.cleango.company.domain.InvitationStatus;
import com.cleango.company.dto.InvitationResponse;
import com.cleango.company.event.CompanyInvitationCreatedEvent;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff of a company: invitations by phone or e-mail and removal of cleaners. */
@Service
public class CompanyStaffService {

  private final CompanyRepository companies;
  private final CompanyInvitationRepository invitations;
  private final CompanyService companyService;
  private final CleanerService cleanerService;
  private final UserService userService;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public CompanyStaffService(CompanyRepository companies,
      CompanyInvitationRepository invitations, CompanyService companyService,
      CleanerService cleanerService, UserService userService, ApplicationEventPublisher events,
      Clock clock) {
    this.companies = companies;
    this.invitations = invitations;
    this.companyService = companyService;
    this.cleanerService = cleanerService;
    this.userService = userService;
    this.events = events;
    this.clock = clock;
  }

  /** Invites a registered user found by phone or e-mail; the user must accept. */
  @Transactional
  public InvitationResponse invite(long adminUserId, String login) {
    long companyId = companyService.requireOperationalCompanyOf(adminUserId);
    UserSummary user = userService.findByLogin(login)
        .orElseThrow(() -> ApiException.notFound("company.inviteeNotFound"));
    if (user.id() == adminUserId) {
      throw ApiException.badRequest("company.cannotInviteSelf");
    }
    if (companies.findByOwnerId(user.id())
        .filter(company -> company.getVerificationStatus() == VerificationStatus.APPROVED)
        .isPresent()) {
      throw ApiException.conflict("company.inviteeIsCompany");
    }
    boolean alreadyInCompany = cleanerService.findWorkInfo(user.id())
        .map(info -> info.companyId() != null)
        .orElse(false);
    if (alreadyInCompany) {
      throw ApiException.conflict("company.alreadyInCompany");
    }
    if (invitations.existsByCompanyIdAndUserIdAndStatus(
        companyId, user.id(), InvitationStatus.PENDING)) {
      throw ApiException.conflict("company.alreadyInvited");
    }
    CompanyInvitation invitation = invitations.save(new CompanyInvitation(companyId, user.id()));
    String companyName = companyName(companyId);
    events.publishEvent(
        new CompanyInvitationCreatedEvent(invitation.getId(), user.id(), companyName));
    return toResponse(invitation, companyName, user.fullName());
  }

  /** Lists invitations sent by the company. */
  @Transactional(readOnly = true)
  public List<InvitationResponse> listCompanyInvitations(long adminUserId) {
    long companyId = companyService.requireOperationalCompanyOf(adminUserId);
    List<CompanyInvitation> sent = invitations.findByCompanyIdOrderByCreatedAtDesc(companyId);
    Map<Long, UserSummary> users = userService.getSummaries(
        sent.stream().map(CompanyInvitation::getUserId).toList());
    String companyName = companyName(companyId);
    return sent.stream()
        .map(item -> toResponse(item, companyName, users.get(item.getUserId()).fullName()))
        .toList();
  }

  /** Lists invitations waiting for the user's answer. */
  @Transactional(readOnly = true)
  public List<InvitationResponse> listPendingForUser(long userId) {
    String userName = userService.getSummary(userId).fullName();
    return invitations.findByUserIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING)
        .stream()
        .map(item -> toResponse(item, companyName(item.getCompanyId()), userName))
        .toList();
  }

  /** The user accepts an invitation and becomes a cleaner of the company. */
  @Transactional
  public InvitationResponse accept(long userId, long invitationId) {
    CompanyInvitation invitation = findPendingOf(userId, invitationId);
    companies.findById(invitation.getCompanyId())
        .filter(Company::isOperational)
        .orElseThrow(() -> ApiException.conflict("company.notOperational"));
    cleanerService.joinCompany(userId, invitation.getCompanyId());
    invitation.accept(clock.instant());
    return toResponse(invitation, companyName(invitation.getCompanyId()),
        userService.getSummary(userId).fullName());
  }

  /** The user declines an invitation. */
  @Transactional
  public InvitationResponse decline(long userId, long invitationId) {
    CompanyInvitation invitation = findPendingOf(userId, invitationId);
    invitation.decline(clock.instant());
    return toResponse(invitation, companyName(invitation.getCompanyId()),
        userService.getSummary(userId).fullName());
  }

  /** Lists the company's cleaners. */
  @Transactional(readOnly = true)
  public List<StaffMember> listStaff(long adminUserId) {
    return cleanerService.listStaff(companyService.requireOperationalCompanyOf(adminUserId));
  }

  /** Removes a cleaner from the company's staff. */
  @Transactional
  public void removeStaff(long adminUserId, long cleanerId) {
    cleanerService.leaveCompany(cleanerId,
        companyService.requireOperationalCompanyOf(adminUserId));
  }

  private CompanyInvitation findPendingOf(long userId, long invitationId) {
    return invitations.findById(invitationId)
        .filter(invitation -> invitation.getUserId().equals(userId))
        .filter(CompanyInvitation::isPending)
        .orElseThrow(() -> ApiException.notFound("company.invitationNotFound"));
  }

  private String companyName(long companyId) {
    return companies.findById(companyId).map(Company::getName).orElse("");
  }

  private InvitationResponse toResponse(CompanyInvitation invitation, String companyName,
      String userName) {
    return new InvitationResponse(invitation.getId(), invitation.getCompanyId(), companyName,
        invitation.getUserId(), userName, invitation.getStatus(), invitation.getCreatedAt());
  }
}
