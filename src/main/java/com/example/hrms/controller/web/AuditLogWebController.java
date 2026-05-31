package com.example.hrms.controller.web;

import com.example.hrms.service.IAuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditLogWebController {

    private final IAuditLogService auditLogService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       @RequestParam(required = false) String actionType,
                       @RequestParam(required = false) String tableName,
                       Model model) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        model.addAttribute("response",    auditLogService.findPage(pageable, actionType, tableName));
        model.addAttribute("actionType",  actionType  != null ? actionType  : "");
        model.addAttribute("tableName",   tableName   != null ? tableName   : "");
        model.addAttribute("pageSize",    size);
        return "audit-logs/list";
    }
}
