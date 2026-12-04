package com.webapplication.ss_app.service.interfaz;

import java.util.List;

public interface ProfileBlockService {

	void block(String email, Long profileId);

	void unblock(String email, Long profileId);

	List<Long> getBlockedProfileIds(String email);
}
