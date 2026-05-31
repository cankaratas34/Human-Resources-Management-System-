package com.example.hrms.controller.web;

import com.example.hrms.dto.AppSettingDto;
import com.example.hrms.service.IAppSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings")
@RequiredArgsConstructor
public class AppSettingWebController {

    private final IAppSettingService appSettingService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("settings", appSettingService.findAll());
        return "settings/list";
    }

    @PostMapping("/save")
    public String save(@RequestParam String key,
                       @RequestParam String value,
                       @RequestParam(required = false) String description,
                       RedirectAttributes ra) {
        var dto = new AppSettingDto(key, value, description);
        appSettingService.update(key, dto);
        ra.addFlashAttribute("infoMessage", "Ayar güncellendi.");
        ra.addFlashAttribute("alertSuccess", true);
        return "redirect:/settings";
    }
}
