package com.example.hrms.controller.web;

import com.example.hrms.entity.Attendance;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IAttendanceService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceWebController {

    private final IAttendanceService attendanceService;
    private final EmployeeRepository employeeRepository;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal,
                       @RequestParam(required = false) Long employeeId,
                       @RequestParam(required = false) String statusFilter,
                       @RequestParam(required = false) LocalDate dateFrom,
                       @RequestParam(required = false) LocalDate dateTo,
                       Model model) {
        Long   currentId   = principal != null ? principal.getEmployeeId() : null;
        String currentRole = principal != null ? principal.getSystemRole() : null;
        boolean isIntern   = "INTERN".equals(currentRole);

        if (("EMPLOYEE".equals(currentRole) || "INTERN".equals(currentRole)) && currentId != null) {
            model.addAttribute("employees",
                    employeeRepository.findById(currentId).map(List::of).orElse(List.of()));
        } else if ("MANAGER".equals(currentRole) && currentId != null) {
            var me = employeeRepository.findById(currentId).orElse(null);
            Long deptId = (me != null && me.getDepartment() != null) ? me.getDepartment().getId() : null;
            model.addAttribute("employees", employeeRepository.findByDepartment_Id(deptId).stream()
                    .filter(e -> !e.getId().equals(currentId) && e.isActive()
                              && !"HR_ADMIN".equals(e.getSystemRole()))
                    .toList());
        } else {
            model.addAttribute("employees", employeeRepository.findAll().stream()
                    .filter(e -> (currentId == null || !e.getId().equals(currentId))
                              && !"HR_ADMIN".equals(e.getSystemRole()))
                    .toList());
        }

        Long targetId = (employeeId != null) ? employeeId
                : (principal != null ? principal.getEmployeeId() : null);

        if (targetId != null) {
            List<Attendance> records = attendanceService.getByEmployee(targetId).stream()
                    .filter(a -> statusFilter == null || statusFilter.isBlank()
                            || statusFilter.equalsIgnoreCase(a.getStatus()))
                    .filter(a -> dateFrom == null || !a.getWorkDate().isBefore(dateFrom))
                    .filter(a -> dateTo   == null || !a.getWorkDate().isAfter(dateTo))
                    .collect(Collectors.toList());
            model.addAttribute("records", records);
            attendanceService.getTodayAttendance(targetId)
                    .ifPresent(a -> model.addAttribute("todayRecord", a));
            model.addAttribute("selectedEmployeeId", targetId);
        } else {
            List<Attendance> records = attendanceService.getRecent().stream()
                    .filter(a -> statusFilter == null || statusFilter.isBlank()
                            || statusFilter.equalsIgnoreCase(a.getStatus()))
                    .filter(a -> dateFrom == null || !a.getWorkDate().isBefore(dateFrom))
                    .filter(a -> dateTo   == null || !a.getWorkDate().isAfter(dateTo))
                    .collect(Collectors.toList());
            model.addAttribute("records", records);
        }

        model.addAttribute("isIntern",     isIntern);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateFrom",     dateFrom);
        model.addAttribute("dateTo",       dateTo);
        return "attendance/list";
    }

    @PostMapping("/checkin")
    public String checkIn(@RequestParam Long employeeId, RedirectAttributes ra) {
        try {
            attendanceService.checkIn(employeeId, "NORMAL");
            ra.addFlashAttribute("infoMessage", "Giriş kaydedildi.");
            ra.addFlashAttribute("alertSuccess", true);
        } catch (Exception e) {
            ra.addFlashAttribute("infoMessage", "Giriş kaydedilemedi: " + e.getMessage());
            ra.addFlashAttribute("alertSuccess", false);
        }
        return "redirect:/attendance?employeeId=" + employeeId;
    }

    @PostMapping("/checkout")
    public String checkOut(@RequestParam Long employeeId, RedirectAttributes ra) {
        try {
            attendanceService.checkOut(employeeId);
            ra.addFlashAttribute("infoMessage", "Çıkış kaydedildi.");
            ra.addFlashAttribute("alertSuccess", true);
        } catch (Exception e) {
            ra.addFlashAttribute("infoMessage", "Çıkış kaydedilemedi: " + e.getMessage());
            ra.addFlashAttribute("alertSuccess", false);
        }
        return "redirect:/attendance?employeeId=" + employeeId;
    }
}
