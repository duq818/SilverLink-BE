package com.aicc.silverlink.global.util;

import com.aicc.silverlink.domain.user.entity.Role;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegistrationHelper {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public void validateLoginIdAvailable(String loginId) {
        if (userRepository.existsByLoginId(loginId)) {
            throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
        }
    }

    public User createAndSaveUser(String loginId, String rawPassword, String name,
                                  String phone, String email, Role role) {
        validateLoginIdAvailable(loginId);
        String encodedPassword = passwordEncoder.encode(rawPassword);
        User user = User.createLocal(loginId, encodedPassword, name, phone, email, role, null);
        return userRepository.save(user);
    }
}
