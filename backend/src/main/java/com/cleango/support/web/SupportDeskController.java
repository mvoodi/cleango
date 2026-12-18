package com.cleango.support.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.support.domain.TicketStatus;
import com.cleango.support.dto.AddParticipantRequest;
import com.cleango.support.dto.EscalateRequest;
import com.cleango.support.dto.OpenDialogRequest;
import com.cleango.support.dto.OperatorMessageRequest;
import com.cleango.support.dto.TicketStatusRequest;
import com.cleango.support.dto.TicketSummary;
import com.cleango.support.dto.TicketView;
import com.cleango.support.service.SupportDeskService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The support operator's desk. */
@Tag(name = "Поддержка: рабочее место оператора")
@RestController
@RequestMapping("/api/support/desk")
@PreAuthorize("hasAnyRole('SUPPORT', 'ADMIN')")
public class SupportDeskController {

  private final SupportDeskService desk;

  public SupportDeskController(SupportDeskService desk) {
    this.desk = desk;
  }

  @GetMapping("/tickets")
  public PageResponse<TicketSummary> queue(
      @RequestParam(required = false) Set<TicketStatus> status,
      @RequestParam(defaultValue = "false") boolean escalated,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return desk.queue(status, escalated, page, size);
  }

  @GetMapping("/tickets/{id}")
  public TicketView get(@PathVariable long id) {
    return desk.get(id);
  }

  @PostMapping("/tickets/{id}/take")
  public TicketView take(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return desk.take(user.id(), id);
  }

  @PostMapping("/tickets/{id}/messages")
  public TicketView postMessage(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody OperatorMessageRequest request) {
    return desk.postMessage(user.id(), id, request.text(), request.internal());
  }

  @PostMapping("/tickets/{id}/participants")
  public TicketView addParticipant(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody AddParticipantRequest request) {
    return desk.addParticipant(user.id(), id, request.side());
  }

  @PostMapping("/tickets/{id}/status")
  public TicketView changeStatus(@PathVariable long id,
      @Valid @RequestBody TicketStatusRequest request) {
    return desk.changeStatus(id, request.status());
  }

  @PostMapping("/tickets/{id}/escalate")
  public TicketView escalate(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody EscalateRequest request) {
    return desk.escalate(user.id(), id, request.note());
  }

  @PostMapping("/dialogs")
  @ResponseStatus(HttpStatus.CREATED)
  public TicketView openDialog(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody OpenDialogRequest request) {
    return desk.openDialog(user.id(), request);
  }
}
