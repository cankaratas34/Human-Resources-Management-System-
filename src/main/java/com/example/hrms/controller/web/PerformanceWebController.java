package com.example.hrms.controller.web;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.PerformanceReviewDto;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.PerformanceReview;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IPerformanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/performance")
@RequiredArgsConstructor
public class PerformanceWebController {

    private final IPerformanceService performanceService;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal, Model model,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Integer yearFilter,
                       @RequestParam(required = false) String periodFilter) {
        String role  = principal != null ? principal.getSystemRole() : "EMPLOYEE";
        Long   empId = principal != null ? principal.getEmployeeId() : null;

        List<PerformanceReview> reviews = performanceService.getReviewList(role, empId).stream()
                .filter(r -> keyword == null || keyword.isBlank() || r.getEmployee() == null ||
                        (r.getEmployee().getFirstName() + " " + r.getEmployee().getLastName())
                                .toLowerCase().contains(keyword.toLowerCase()))
                .filter(r -> yearFilter == null || (int) r.getReviewYear() == yearFilter)
                .filter(r -> periodFilter == null || periodFilter.isBlank()
                        || periodFilter.equals(r.getReviewPeriod()))
                .toList();

        List<Employee> reviewableEmployees = performanceService.getReviewableEmployees(role, empId);
        boolean canCreate = "MANAGER".equals(role) || "HR_MANAGER".equals(role) || "HR_ADMIN".equals(role);

        model.addAttribute("reviews",             reviews);
        model.addAttribute("reviewableEmployees", reviewableEmployees);
        model.addAttribute("canCreate",           canCreate);
        model.addAttribute("currentEmployeeId",   empId);
        model.addAttribute("currentYear",         LocalDate.now().getYear());
        model.addAttribute("currentPeriod",       currentQuarter());
        model.addAttribute("keyword",             keyword);
        model.addAttribute("yearFilter",          yearFilter);
        model.addAttribute("periodFilter",        periodFilter);
        return "performance/list";
    }

    @PostMapping("/submit")
    public String submit(@AuthenticationPrincipal AuthenticatedUser principal,
                         @RequestParam Long          targetId,
                         @RequestParam String        reviewPeriod,
                         @RequestParam int           reviewYear,
                         @RequestParam BigDecimal    score,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes ra) {
        if (principal == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/performance";
        }

        PerformanceReviewDto dto = PerformanceReviewDto.builder()
                .employeeId(targetId)
                .reviewPeriod(reviewPeriod)
                .reviewYear(reviewYear)
                .score(score)
                .notes(notes)
                .build();

        ServiceResponse<PerformanceReviewDto> result =
                performanceService.createPerformanceReview(dto, principal.getSystemRole(), principal.getEmployeeId());

        ra.addFlashAttribute("infoMessage",  result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/performance";
    }

    private static String currentQuarter() {
        int m = LocalDate.now().getMonthValue();
        if (m <= 3) return "Q1";
        if (m <= 6) return "Q2";
        if (m <= 9) return "Q3";
        return "Q4";
    }
}
