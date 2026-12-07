package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import org.springframework.data.domain.Page;

import com.webapplication.ss_app.dtos.enums.TransferStatus;
import com.webapplication.ss_app.dtos.response.ProfileTransferDto;

public interface ProfileTransferService {

	ProfileTransferDto request(String email, Long profileId, String reason);

	List<ProfileTransferDto> getIncoming(String email);

	List<ProfileTransferDto> getOutgoing(String email);

	ProfileTransferDto decide(String email, Long id, boolean approved, String note);

	ProfileTransferDto escalate(String email, Long id, String reason);

	Page<ProfileTransferDto> listForAdmin(TransferStatus status, int page, int size);

	ProfileTransferDto adminDecide(Long id, boolean approved, String note, String actor);
}
