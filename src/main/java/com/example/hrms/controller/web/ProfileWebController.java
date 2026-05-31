package com.example.hrms.controller.web;

import com.example.hrms.entity.Employee;
import com.example.hrms.entity.UserCredential;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.UserCredentialRepository;
import com.example.hrms.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Slf4j
@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileWebController {

    private final EmployeeRepository employeeRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public String profile(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        Employee employee = employeeRepository
                .findByUser_UsernameIgnoreCase(principal.getUsername())
                .orElse(null);
        model.addAttribute("employee", employee);
        model.addAttribute("activePage", "profile");
        return "profile/index";
    }

    @PostMapping("/change-password")
    public String changePassword(@AuthenticationPrincipal AuthenticatedUser principal,
                                  @RequestParam String currentPassword,
                                  @RequestParam String newPassword,
                                  @RequestParam String confirmPassword,
                                  RedirectAttributes ra) {
        if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("profileError", "Yeni şifreler eşleşmiyor.");
            return "redirect:/profile";
        }
        if (newPassword.length() < 6) {
            ra.addFlashAttribute("profileError", "Yeni şifre en az 6 karakter olmalıdır.");
            return "redirect:/profile";
        }

        Optional<UserCredential> userOpt = userCredentialRepository
                .findByUsernameIgnoreCase(principal.getUsername());
        if (userOpt.isEmpty()) {
            ra.addFlashAttribute("profileError", "Kullanıcı bulunamadı.");
            return "redirect:/profile";
        }

        UserCredential user = userOpt.get();
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            ra.addFlashAttribute("profileError", "Mevcut şifre hatalı.");
            return "redirect:/profile";
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userCredentialRepository.save(user);
        log.info("Kullanıcı {} şifresini güncelledi.", principal.getUsername());
        ra.addFlashAttribute("profileSuccess", "Şifreniz başarıyla güncellendi.");
        return "redirect:/profile";
    }
}
