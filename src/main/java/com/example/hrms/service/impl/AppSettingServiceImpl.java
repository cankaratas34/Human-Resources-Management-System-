package com.example.hrms.service.impl;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AppSettingDto;
import com.example.hrms.entity.AppSetting;
import com.example.hrms.repository.AppSettingRepository;
import com.example.hrms.service.IAppSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppSettingServiceImpl implements IAppSettingService {

    private final AppSettingRepository appSettingRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AppSettingDto> findAll() {
        return appSettingRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ServiceResponse<AppSettingDto> update(String key, AppSettingDto dto) {
        return appSettingRepository.findById(key).map(s -> {
            s.setValue(dto.getValue());
            s.setDescription(dto.getDescription());
            return ServiceResponse.successEntity(toDto(appSettingRepository.save(s)));
        }).orElseGet(() -> ServiceResponse.failure("Ayar bulunamadı: " + key));
    }

    private AppSettingDto toDto(AppSetting s) {
        return AppSettingDto.builder()
                .key(s.getKey())
                .value(s.getValue())
                .description(s.getDescription())
                .build();
    }
}
