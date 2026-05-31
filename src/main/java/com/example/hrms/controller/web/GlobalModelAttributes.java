package com.example.hrms.controller.web;

import com.example.hrms.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    @ModelAttribute("currentUserRole")
    public String currentUserRole(@AuthenticationPrincipal AuthenticatedUser principal) {
        return principal != null ? principal.getSystemRole() : null;
    }

    @ModelAttribute("activePage")
    public String activePage(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/employees"))     return "employees";
        if (uri.startsWith("/departments"))   return "departments";
        if (uri.startsWith("/roles"))         return "roles";
        if (uri.startsWith("/leaves"))        return "leaves";
        if (uri.startsWith("/attendance"))    return "attendance";
        if (uri.startsWith("/expenses"))      return "expenses";
        if (uri.startsWith("/performance"))   return "performance";
        if (uri.startsWith("/projects"))      return "projects";
        if (uri.startsWith("/shifts"))        return "shifts";
        if (uri.startsWith("/payslips"))      return "payslips";
        if (uri.startsWith("/internships"))   return "internships";
        return "dashboard";
    }
}
