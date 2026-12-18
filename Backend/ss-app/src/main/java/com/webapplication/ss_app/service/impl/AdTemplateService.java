package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.request.AdDescriptionTemplateRequest;
import com.webapplication.ss_app.dtos.response.AdDescriptionTemplateDto;
import com.webapplication.ss_app.entity.AdDescriptionTemplate;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdDescriptionTemplateRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdTemplateService {

	private final AdDescriptionTemplateRepository repository;

	@Transactional(readOnly = true)
	public List<AdDescriptionTemplateDto> listActive() {
		return repository.findByActiveTrueOrderBySortOrderAscIdAsc().stream().map(this::toDto).toList();
	}

	@Transactional(readOnly = true)
	public List<AdDescriptionTemplateDto> listAll() {
		return repository.findAllByOrderBySortOrderAscIdAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public AdDescriptionTemplateDto create(AdDescriptionTemplateRequest request) {
		AdDescriptionTemplate template = new AdDescriptionTemplate();
		apply(template, request);
		return toDto(repository.save(template));
	}

	@Transactional
	public AdDescriptionTemplateDto update(Long id, AdDescriptionTemplateRequest request) {
		AdDescriptionTemplate template = repository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Template not found: " + id));
		apply(template, request);
		return toDto(repository.save(template));
	}

	@Transactional
	public void delete(Long id) {
		if (!repository.existsById(id)) {
			throw new ResourceNotFoundException("Template not found: " + id);
		}
		repository.deleteById(id);
	}

	private void apply(AdDescriptionTemplate template, AdDescriptionTemplateRequest request) {
		template.setTitle(request.getTitle().trim());
		template.setSummary(request.getSummary().trim());
		template.setDescription(request.getDescription());
		if (request.getSortOrder() != null) {
			template.setSortOrder(request.getSortOrder());
		}
		if (request.getActive() != null) {
			template.setActive(request.getActive());
		}
	}

	private AdDescriptionTemplateDto toDto(AdDescriptionTemplate template) {
		return AdDescriptionTemplateDto.builder().id(template.getId()).title(template.getTitle())
				.summary(template.getSummary()).description(template.getDescription())
				.sortOrder(template.getSortOrder()).active(template.isActive()).build();
	}
}