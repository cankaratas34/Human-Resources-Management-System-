package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AppSettingDto;
import com.example.hrms.service.IAppSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class AppSettingApiController {

    private final IAppSettingService appSettingService;

    @GetMapping
    public ResponseEntity<List<AppSettingDto>> list() {
        return ResponseEntity.ok(appSettingService.findAll());
    }

    @PutMapping("/{key}")
    public ResponseEntity<ServiceResponse<AppSettingDto>> update(
            @PathVariable String key,
            @RequestBody AppSettingDto dto) {
        ServiceResponse<AppSettingDto> body = appSettingService.update(key, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
