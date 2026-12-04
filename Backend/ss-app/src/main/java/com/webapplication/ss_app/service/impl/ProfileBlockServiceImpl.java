package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileBlock;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileBlockRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ProfileBlockService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileBlockServiceImpl implements ProfileBlockService {

	private final ProfileBlockRepository blockRepository;

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	@Override
	@Transactional
	public void block(String email, Long profileId) {
		if (blockRepository.findByUser_EmailAndProfile_Id(email, profileId).isPresent()) {
			return;
		}

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		Profile profile = profileRepository.findById(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

		ProfileBlock block = new ProfileBlock();
		block.setUser(user);
		block.setProfile(profile);
		blockRepository.save(block);
	}

	@Override
	@Transactional
	public void unblock(String email, Long profileId) {
		blockRepository.deleteByUser_EmailAndProfile_Id(email, profileId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Long> getBlockedProfileIds(String email) {
		return blockRepository.findByUser_EmailOrderByCreatedAtDesc(email).stream()
				.map(block -> block.getProfile().getId())
				.toList();
	}
}
