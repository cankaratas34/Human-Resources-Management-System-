package com.example.hrms.controller.web;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Slf4j
@Controller
public class HelpController {

	@GetMapping("/yardim")
	public String help() {
		log.debug("Yardım sayfası görüntüleniyor.");
		return "yardim";
	}
}
