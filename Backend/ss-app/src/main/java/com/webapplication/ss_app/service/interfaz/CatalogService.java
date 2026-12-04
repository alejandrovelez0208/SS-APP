package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import org.springframework.data.domain.Page;

import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.request.CatalogCreateRequest;
import com.webapplication.ss_app.dtos.response.CatalogResponse;
import com.webapplication.ss_app.dtos.response.MessageResponse;

public interface CatalogService {

	CatalogResponse createCatalog(CatalogCreateRequest request);

	CatalogResponse updateStatus(Long id, Boolean active);

	List<CatalogResponse> getAllCatalogs(CatalogType type, Boolean active);

	Page<CatalogResponse> getCatalogsPage(CatalogType type, Boolean active, String search, int page, int size);

	MessageResponse deleteItem(Long id);
}
