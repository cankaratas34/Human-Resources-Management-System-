package com.example.hrms.controller.web;

import com.example.hrms.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
public class LoginController {

	private final EmployeeRepository employeeRepository;

	@GetMapping("/login")
	public String login() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
			return "redirect:/home";
		}
		log.debug("Giriş sayfası görüntüleniyor.");
		return "login";
	}

	@PostMapping("/forgot-password")
	public String forgotPassword(@RequestParam String email, RedirectAttributes ra) {
		boolean found = employeeRepository.existsByEmailIgnoreCase(email.trim());
		if (found) {
			ra.addFlashAttribute("forgotMessage",
					"Sistemde kayıtlı telefon numaranıza geçici yeni şifreniz gönderildi.");
		} else {
			ra.addFlashAttribute("forgotError",
					"Bu e-posta adresi sistemde kayıtlı değil.");
		}
		return "redirect:/login";
	}
}
