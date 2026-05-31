package com.example.hrms.controller.web;

import com.example.hrms.repository.InternshipRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IInternshipService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Controller
@RequestMapping("/internships")
@RequiredArgsConstructor
public class InternshipWebController {

    private final IInternshipService internshipService;
    private final InternshipRepository internshipRepository;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String status,
                       Model model) {

        String role = principal != null ? principal.getSystemRole() : null;

        if ("INTERN".equals(role) && principal.getEmployeeId() != null) {
            var internships = internshipRepository.findByEmployeeId(principal.getEmployeeId());
            var myInternship = internships.isEmpty() ? null : internships.get(0);
            model.addAttribute("isIntern",     true);
            model.addAttribute("myInternship", myInternship);

            if (myInternship != null) {
                LocalDate today    = LocalDate.now();
                LocalDate start    = myInternship.getStartDate();
                LocalDate end      = myInternship.getEndDate();
                long totalDays     = Math.max(1, ChronoUnit.DAYS.between(start, end));
                long elapsedDays   = Math.min(totalDays, Math.max(0, ChronoUnit.DAYS.between(start, today)));
                long remainingDays = Math.max(0, ChronoUnit.DAYS.between(today, end));
                int  progressPct   = (int) Math.min(100, (elapsedDays * 100 / totalDays));

                model.addAttribute("totalDays",     totalDays);
                model.addAttribute("elapsedDays",   elapsedDays);
                model.addAttribute("remainingDays", remainingDays);
                model.addAttribute("progressPct",   progressPct);
            }
            return "internships/list";
        }

        var pageable = PageRequest.of(page, size, Sort.by("startDate").descending());
        model.addAttribute("isIntern", false);
        model.addAttribute("response", internshipService.findPage(pageable, keyword, status));
        model.addAttribute("keyword",  keyword != null ? keyword : "");
        model.addAttribute("status",   status  != null ? status  : "ALL");
        model.addAttribute("pageSize", size);
        return "internships/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        var internship = internshipRepository.findById(id).orElse(null);
        if (internship == null) return "redirect:/internships";

        LocalDate today        = LocalDate.now();
        LocalDate start        = internship.getStartDate();
        LocalDate end          = internship.getEndDate();
        long totalDays         = Math.max(1, ChronoUnit.DAYS.between(start, end));
        long elapsedDays       = Math.min(totalDays, Math.max(0, ChronoUnit.DAYS.between(start, today)));
        long remainingDays     = Math.max(0, ChronoUnit.DAYS.between(today, end));
        int  progressPct       = (int) Math.min(100, (elapsedDays * 100 / totalDays));

        model.addAttribute("internship",    internship);
        model.addAttribute("totalDays",     totalDays);
        model.addAttribute("elapsedDays",   elapsedDays);
        model.addAttribute("remainingDays", remainingDays);
        model.addAttribute("progressPct",   progressPct);
        return "internships/detail";
    }
}
