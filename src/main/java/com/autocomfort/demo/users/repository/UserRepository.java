package com.autocomfort.demo.users.repository;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import com.autocomfort.demo.users.domain.User;

public interface UserRepository {

    Optional<User> findByLogin(String login);

    /** ФИО по id; отсутствующих id в ответе нет. */
    Map<Long, String> fullNames(Collection<Long> ids);
}
