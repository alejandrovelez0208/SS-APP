package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.request.LegalDocumentRequest;
import com.webapplication.ss_app.dtos.response.LegalDocumentDto;
import com.webapplication.ss_app.entity.LegalDocument;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.LegalDocumentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LegalDocumentService {

	private final LegalDocumentRepository repository;

	@Transactional(readOnly = true)
	public LegalDocumentDto getActive(String slug) {
		LegalDocument doc = repository.findBySlugAndActiveTrue(slug)
				.orElseThrow(() -> new ResourceNotFoundException("Legal document not found: " + slug));
		return toDto(doc);
	}

	@Transactional(readOnly = true)
	public List<LegalDocumentDto> listAll() {
		return repository.findAllByOrderBySlugAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public LegalDocumentDto upsert(String slug, LegalDocumentRequest request) {
		String normalized = slug == null ? "" : slug.trim().toLowerCase();
		if (normalized.isBlank()) {
			throw new IllegalArgumentException("Slug is required");
		}
		LegalDocument doc = repository.findById(normalized).orElseGet(() -> {
			LegalDocument created = new LegalDocument();
			created.setSlug(normalized);
			return created;
		});
		doc.setTitle(request.getTitle().trim());
		doc.setBody(request.getBody());
		doc.setVersion(request.getVersion().trim());
		if (request.getActive() != null) {
			doc.setActive(request.getActive());
		}
		return toDto(repository.save(doc));
	}

	@Transactional
	public void delete(String slug) {
		if (!repository.existsById(slug)) {
			throw new ResourceNotFoundException("Legal document not found: " + slug);
		}
		repository.deleteById(slug);
	}

	private LegalDocumentDto toDto(LegalDocument doc) {
		return LegalDocumentDto.builder().slug(doc.getSlug()).title(doc.getTitle()).body(doc.getBody())
				.version(doc.getVersion()).active(doc.isActive()).updatedAt(doc.getUpdatedAt()).build();
	}
}