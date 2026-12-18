package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.request.BoostOptionRequest;
import com.webapplication.ss_app.dtos.response.BoostOptionDto;
import com.webapplication.ss_app.entity.BoostOption;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.BoostOptionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BoostOptionService {

	private final BoostOptionRepository repository;

	@Transactional(readOnly = true)
	public List<BoostOptionDto> listAll() {
		return repository.findAllByOrderBySortOrderAscDaysAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public BoostOptionDto create(BoostOptionRequest request) {
		BoostOption option = new BoostOption();
		apply(option, request);
		return toDto(repository.save(option));
	}

	@Transactional
	public BoostOptionDto update(Long id, BoostOptionRequest request) {
		BoostOption option = repository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Boost option not found: " + id));
		apply(option, request);
		return toDto(repository.save(option));
	}

	@Transactional
	public void delete(Long id) {
		if (!repository.existsById(id)) {
			throw new ResourceNotFoundException("Boost option not found: " + id);
		}
		repository.deleteById(id);
	}

	private void apply(BoostOption option, BoostOptionRequest request) {
		option.setDays(request.getDays());
		option.setCredits(request.getCredits());
		option.setLabel(request.getLabel().trim());
		if (request.getSortOrder() != null) {
			option.setSortOrder(request.getSortOrder());
		}
		if (request.getActive() != null) {
			option.setActive(request.getActive());
		}
	}

	private BoostOptionDto toDto(BoostOption option) {
		return BoostOptionDto.builder().id(option.getId()).days(option.getDays()).credits(option.getCredits())
				.label(option.getLabel()).sortOrder(option.getSortOrder()).active(option.isActive()).build();
	}
}