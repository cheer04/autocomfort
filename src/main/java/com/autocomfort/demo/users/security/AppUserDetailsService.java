package com.autocomfort.demo.users.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.autocomfort.demo.users.repository.UserRepository;

/** Spring Security вызывает его при входе: «дай пользователя по логину». */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        return userRepository.findByLogin(login)
                .map(AppUserDetails::from)
                .orElseThrow(() -> new UsernameNotFoundException("Нет пользователя " + login));
    }
}
