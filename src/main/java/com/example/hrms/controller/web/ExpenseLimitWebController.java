package com.example.hrms.controller.web;

import com.example.hrms.service.IExpenseCategoryLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/expense-limits")
@RequiredArgsConstructor
public class ExpenseLimitWebController {

    private final IExpenseCategoryLimitService expenseCategoryLimitService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       @RequestParam(required = false) String role,
                       Model model) {
        var pageable = PageRequest.of(page, size, Sort.by("role", "category").ascending());
        model.addAttribute("response", expenseCategoryLimitService.findPage(pageable, role));
        model.addAttribute("role",     role != null ? role : "");
        model.addAttribute("pageSize", size);
        return "expense-limits/list";
    }
}
