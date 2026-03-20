package com.datacenterbooking.repository;

import com.datacenterbooking.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * ClientRepository - JPA Data Access Object for Client entity
 * Provides database query methods for CRUD operations on Clients
 * Spring-Data-JPA automatically implements standard CRUD methods
 */
@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    /**
     * Find a client by their email address
     * Emails are unique, so this returns at most one client
     * Used for client lookup without knowing their ID
     * 
     * @param email the email address to search for
     * @return Optional containing the client if found, empty otherwise
     */
    Optional<Client> findByEmail(String email);

    /**
     * Check if a client exists with the given email
     * More efficient than findByEmail when just checking existence
     * 
     * @param email the email to check
     * @return true if a client with this email exists, false otherwise
     */
    boolean existsByEmail(String email);

}
