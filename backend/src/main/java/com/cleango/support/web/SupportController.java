package com.cleango.support.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.support.dto.CreateTicketRequest;
import com.cleango.support.dto.MessageRequest;
import com.cleango.support.dto.TicketSummary;
import com.cleango.support.dto.TicketView;
import com.cleango.support.service.SupportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Support tickets of the signed-in user. */
@Tag(name = "Поддержка: обращения")
@RestController
@RequestMapping("/api/support/tickets")
public class SupportController {

  private final SupportService supportService;

  public SupportController(SupportService supportService) {
    this.supportService = supportService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public TicketView create(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CreateTicketRequest request) {
    return supportService.create(user.id(), request);
  }

  @GetMapping
  public PageResponse<TicketSummary> list(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return supportService.listOwn(user.id(), page, size);
  }

  @GetMapping("/{id}")
  public TicketView get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
    return supportService.get(user.id(), id);
  }

  @PostMapping("/{id}/messages")
  public TicketView postMessage(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody MessageRequest request) {
    return supportService.postMessage(user.id(), id, request.text());
  }
}
