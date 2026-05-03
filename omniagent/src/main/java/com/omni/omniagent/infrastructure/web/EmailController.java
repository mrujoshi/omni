package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.application.dto.CategoryGroup;
import com.omni.omniagent.application.service.CategorizedDeleteService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emails")
@RequiredArgsConstructor
public class EmailController {

  private final CategorizedDeleteService categorizedDeleteService;

  /** Get emails grouped by category for a specific sender. */
  @GetMapping("/categorized")
  public List<CategoryGroup> getCategorizedEmails(@RequestParam String sender) {
    return categorizedDeleteService.getCategorizedEmails(sender);
  }

  /** Batch delete emails by their IDs. */
  @PostMapping("/batch-delete")
  public void batchDelete(@RequestBody List<String> ids) {
    categorizedDeleteService.deleteEmails(ids);
  }
}
