package com.example.hrms.controller.web;

import com.example.hrms.service.INotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationWebController {

    private final INotificationService notificationService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       @RequestParam(required = false) Long employeeId,
                       @RequestParam(required = false) Boolean unreadOnly,
                       Model model) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        model.addAttribute("response",    notificationService.findPage(pageable, employeeId, unreadOnly));
        model.addAttribute("employeeId",  employeeId);
        model.addAttribute("unreadOnly",  unreadOnly != null && unreadOnly);
        model.addAttribute("pageSize",    size);
        return "notifications/list";
    }
}
