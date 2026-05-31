package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AppSettingDto;

import java.util.List;

public interface IAppSettingService {
    List<AppSettingDto> findAll();
    ServiceResponse<AppSettingDto> update(String key, AppSettingDto dto);
}
