package com.webapplication.ss_app.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.request.AppOptionRequest;
import com.webapplication.ss_app.dtos.response.AppOptionDto;
import com.webapplication.ss_app.entity.AppOption;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AppOptionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AppOptionService {

	private final AppOptionRepository repository;

	@Transactional(readOnly = true)
	public Map<String, List<AppOptionDto>> getGroupedActive() {
		Map<String, List<AppOptionDto>> groups = new LinkedHashMap<>();
		for (AppOption option : repository.findByActiveTrueOrderByGroupCodeAscSortOrderAscLabelAsc()) {
			groups.computeIfAbsent(option.getGroupCode(), key -> new java.util.ArrayList<>()).add(toDto(option));
		}
		return groups;
	}

	@Transactional(readOnly = true)
	public List<AppOptionDto> listAll() {
		return repository.findAllByOrderByGroupCodeAscSortOrderAscLabelAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public AppOptionDto create(AppOptionRequest request) {
		AppOption option = new AppOption();
		apply(option, request);
		return toDto(repository.save(option));
	}

	@Transactional
	public AppOptionDto update(Long id, AppOptionRequest request) {
		AppOption option = repository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Option not found: " + id));
		apply(option, request);
		return toDto(repository.save(option));
	}

	@Transactional
	public void delete(Long id) {
		if (!repository.existsById(id)) {
			throw new ResourceNotFoundException("Option not found: " + id);
		}
		repository.deleteById(id);
	}

	private void apply(AppOption option, AppOptionRequest request) {
		option.setGroupCode(request.getGroupCode().trim().toUpperCase());
		option.setOptionValue(request.getOptionValue().trim());
		option.setLabel(request.getLabel().trim());
		option.setDescription(blankToNull(request.getDescription()));
		option.setImageUrl(blankToNull(request.getImageUrl()));
		option.setIcon(blankToNull(request.getIcon()));
		if (request.getSortOrder() != null) {
			option.setSortOrder(request.getSortOrder());
		}
		if (request.getActive() != null) {
			option.setActive(request.getActive());
		}
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private AppOptionDto toDto(AppOption option) {
		return AppOptionDto.builder().id(option.getId()).groupCode(option.getGroupCode())
				.optionValue(option.getOptionValue()).label(option.getLabel()).description(option.getDescription())
				.imageUrl(option.getImageUrl()).icon(option.getIcon()).sortOrder(option.getSortOrder())
				.active(option.isActive()).build();
	}
}