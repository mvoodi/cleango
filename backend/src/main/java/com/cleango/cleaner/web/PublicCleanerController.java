package com.cleango.cleaner.web;

import com.cleango.cleaner.dto.PublicCleanerResponse;
import com.cleango.cleaner.service.CleanerDirectoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Independent cleaners shown to clients when they choose a performer. */
@Tag(name = "Клинер")
@RestController
@RequestMapping("/api/cleaners/public")
public class PublicCleanerController {

  private final CleanerDirectoryService directoryService;

  public PublicCleanerController(CleanerDirectoryService directoryService) {
    this.directoryService = directoryService;
  }

  @GetMapping
  public List<PublicCleanerResponse> list(
      @RequestParam(required = false) String district,
      @RequestParam(required = false) Long serviceTypeId) {
    return directoryService.list(district, serviceTypeId);
  }

  @GetMapping("/{id}")
  public PublicCleanerResponse get(@PathVariable long id) {
    return directoryService.get(id);
  }
}
