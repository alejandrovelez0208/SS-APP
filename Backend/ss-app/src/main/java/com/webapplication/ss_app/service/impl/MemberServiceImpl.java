package com.webapplication.ss_app.service.impl;

import java.io.IOException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.MemberProfileDto;
import com.webapplication.ss_app.entity.MemberPreference;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.MemberPreferenceRepository;
import com.webapplication.ss_app.service.interfaz.MemberService;
import com.webapplication.ss_app.util.ImageRules;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

	private final MemberPreferenceRepository memberPreferenceRepository;

	private final R2Service r2Service;

	@Override
	@Transactional(readOnly = true)
	public MemberProfileDto getMyProfile(String email) {
		return toDto(findPreference(email));
	}

	@Override
	@Transactional
	public MemberProfileDto uploadAvatar(String email, MultipartFile file) {
		ImageRules.validate(file);

		MemberPreference preference = findPreference(email);

		String storageKey;
		try {
			storageKey = r2Service.uploadFile(file);
		} catch (IOException exception) {
			throw new BusinessRuleException("Could not upload the avatar");
		}

		preference.setAvatarUrl("/api/images/" + storageKey);
		return toDto(memberPreferenceRepository.save(preference));
	}

	private MemberPreference findPreference(String email) {
		return memberPreferenceRepository.findByUser_Email(email)
				.orElseThrow(() -> new ResourceNotFoundException("Member profile not found for " + email));
	}

	private MemberProfileDto toDto(MemberPreference preference) {
		return MemberProfileDto.builder()
				.email(preference.getUser().getEmail())
				.userName(preference.getUser().getAccount().getUserName())
				.identity(preference.getIdentity())
				.preference(preference.getPreference())
				.avatarUrl(preference.getAvatarUrl())
				.build();
	}
}
