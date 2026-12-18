package com.autocomfort.demo.users.service;

import java.util.Collection;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.autocomfort.demo.users.repository.UserRepository;

/** То, что другим модулям нужно знать о сотрудниках: их ФИО для документов и журнала. */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Map<Long, String> fullNames(Collection<Long> ids) {
        return userRepository.fullNames(ids);
    }

    public String fullName(Long id) {
        return userRepository.fullNames(java.util.List.of(id)).getOrDefault(id, "—");
    }
}
