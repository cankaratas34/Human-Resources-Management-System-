package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.security.AuthUtils;

final class ApiResponseSupport {

	private ApiResponseSupport() {
	}

	static void attachCurrentUser(ServiceResponse<?> response) {
		AuthUtils.currentUser().ifPresent(response::setUser);
	}
}
