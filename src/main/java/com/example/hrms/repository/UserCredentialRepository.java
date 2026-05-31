package com.example.hrms.repository;

import com.example.hrms.entity.UserCredential;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserCredentialRepository extends GenericRepository<UserCredential> {

	Optional<UserCredential> findByUsernameIgnoreCase(String username);
}
