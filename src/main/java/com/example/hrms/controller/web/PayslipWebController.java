package com.example.hrms.controller.web;

import com.example.hrms.dto.CreatePayslipForm;
import com.example.hrms.dto.PayrollSuggestionResponse;
import com.example.hrms.entity.Payslip;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IPayslipService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Controller
@RequestMapping("/payslips")
@RequiredArgsConstructor
public class PayslipWebController {

    private final IPayslipService payslipService;
    private final EmployeeRepository employeeRepository;

@GetMapping
    public String index(@RequestParam(required = false) Long employeeId,
                        @AuthenticationPrincipal AuthenticatedUser principal,
                        Model model) {
        String role  = principal.getSystemRole();
        Long   empId = principal.getEmployeeId();

        if (!"HR_ADMIN".equals(role)) return "redirect:/payslips/my-payslips";

        model.addAttribute("payslips",      payslipService.getList(role, empId, employeeId));
        model.addAttribute("employees",
                employeeRepository.findAll().stream()
                        .filter(e -> e.isActive()
                                && !"INTERN".equals(e.getSystemRole())
                                && !"HR_ADMIN".equals(e.getSystemRole()))
                        .toList());
        model.addAttribute("selectedEmpId", employeeId);
        model.addAttribute("payday",        payslipService.getGlobalPayday());
        return "payslips/index";
    }

@GetMapping("/my-payslips")
    public String myPayslips(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        String role  = principal.getSystemRole();
        Long   empId = principal.getEmployeeId();

        if ("HR_ADMIN".equals(role)) return "redirect:/payslips";

        List<Payslip> payslips = payslipService.getList(role, empId, null);
        model.addAttribute("payslips", payslips);
        return "payslips/my-payslips";
    }

@GetMapping("/{id}")
    public String details(@PathVariable Long id,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          Model model,
                          RedirectAttributes ra) {
        try {
            Payslip payslip = payslipService.getSecureById(id, principal.getSystemRole(), principal.getEmployeeId());
            model.addAttribute("payslip", payslip);

            String[] trMonths = {"","Oca","Şub","Mar","Nis","May","Haz","Tem","Ağu","Eyl","Eki","Kas","Ara"};
            List<Map<String, Object>> historyData = payslipService
                    .getList("HR_ADMIN", null, payslip.getEmployee().getId())
                    .stream()
                    .sorted(Comparator.comparingInt(
                            (Payslip p) -> p.getPayPeriodYear() * 100 + p.getPayPeriodMonth()))
                    .map(p -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("label", trMonths[p.getPayPeriodMonth()] + " " + p.getPayPeriodYear());
                        m.put("net",   p.getNetSalary()    != null ? p.getNetSalary().doubleValue()    : 0.0);
                        m.put("basic", p.getBasicSalary()  != null ? p.getBasicSalary().doubleValue()  : 0.0);
                        m.put("bonus", p.getBonusAmount()  != null ? p.getBonusAmount().doubleValue()  : 0.0);
                        return m;
                    })
                    .toList();
            model.addAttribute("historyData", historyData);

            return "payslips/details";
        } catch (BusinessException | EntityNotFoundException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "HR_ADMIN".equals(principal.getSystemRole())
                    ? "redirect:/payslips" : "redirect:/payslips/my-payslips";
        }
    }

@GetMapping("/create")
    public String createForm(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/payslips";

        addCreateModel(model);
        model.addAttribute("form", new CreatePayslipForm());
        return "payslips/create";
    }

@PostMapping("/create")
    public String create(@Valid @ModelAttribute("form") CreatePayslipForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         Model model,
                         RedirectAttributes ra) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/payslips";

        if (binding.hasErrors()) {
            addCreateModel(model);
            return "payslips/create";
        }

        try {
            LocalDate today = LocalDate.now();
            form.setPayPeriodYear((short) today.getYear());
            form.setPayPeriodMonth((byte) today.getMonthValue());

            payslipService.createFromForm(form);
            ra.addFlashAttribute("successMsg", "Bordro başarıyla oluşturuldu.");
            return "redirect:/payslips";
        } catch (BusinessException ex) {
            model.addAttribute("errorMsg", ex.getMessage());
            addCreateModel(model);
            return "payslips/create";
        }
    }

@GetMapping("/suggestion")
    @ResponseBody
    public ResponseEntity<PayrollSuggestionResponse> suggestion(
            @RequestParam Long employeeId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (!"HR_ADMIN".equals(principal.getSystemRole()))
            return ResponseEntity.status(403).build();
        try {
            return ResponseEntity.ok(payslipService.getSuggestion(employeeId));
        } catch (EntityNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

private void addCreateModel(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("employees",
                employeeRepository.findAll().stream()
                        .filter(e -> e.isActive()
                                && !"INTERN".equals(e.getSystemRole())
                                && !"HR_ADMIN".equals(e.getSystemRole()))
                        .toList());
        model.addAttribute("currentPeriod",
                today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr"))));
        model.addAttribute("currentYear",  (short) today.getYear());
        model.addAttribute("currentMonth", (byte) today.getMonthValue());
        model.addAttribute("payday",       payslipService.getGlobalPayday());
    }
}
