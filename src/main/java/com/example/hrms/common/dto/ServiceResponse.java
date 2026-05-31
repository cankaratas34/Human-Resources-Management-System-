package com.example.hrms.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ServiceResponse<T> {

	private boolean successful;

	private String message;

	private T entity;

	private List<T> list;

	private PaginationMeta pagination;

	private UserSummaryDto user;

	public static <T> ServiceResponse<T> successEntity(T entity) {
		return ServiceResponse.<T>builder()
				.successful(true)
				.message("İşlem başarılı.")
				.entity(entity)
				.build();
	}

	public static <T> ServiceResponse<T> successList(List<T> list, PaginationMeta pagination) {
		return ServiceResponse.<T>builder()
				.successful(true)
				.message("Liste getirildi.")
				.list(list == null ? Collections.emptyList() : list)
				.pagination(pagination)
				.build();
	}

	public static <T> ServiceResponse<T> successList(List<T> list) {
		return successList(list, null);
	}

	public static <T> ServiceResponse<T> failure(String message) {
		return ServiceResponse.<T>builder()
				.successful(false)
				.message(message)
				.build();
	}

	public static <T> ServiceResponse<T> successMessage(String message) {
		return ServiceResponse.<T>builder()
				.successful(true)
				.message(message)
				.build();
	}
}
