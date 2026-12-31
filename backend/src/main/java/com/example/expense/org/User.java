package com.example.expense.org;

import com.example.expense.common.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** A person who can sign in. Users are deactivated, never deleted. */
@Entity
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_username_key", columnNames = "username_key"))
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    /** Lower-cased username, which makes usernames unique ignoring case. Longer than the username
     * because lower-casing can add characters. */
    @Column(name = "username_key", nullable = false, length = 100)
    private String usernameKey;

    /** BCrypt hash. Never returned, logged or audited. */
    @Column(nullable = false, length = 72)
    private String passwordHash;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Set<Role> roles = EnumSet.noneOf(Role.class);

    @Column(length = 100)
    private String department;

    private Long managerId;

    @Column(nullable = false)
    private boolean active;

    @Version
    private long version;

    protected User() {
    }

    public User(String username, String passwordHash, Set<Role> roles, String department, Long managerId) {
        this.username = username;
        this.usernameKey = keyOf(username);
        this.passwordHash = passwordHash;
        this.roles.addAll(roles);
        this.department = department;
        this.managerId = managerId;
        this.active = true;
    }

    public static String keyOf(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    public void deactivate() {
        active = false;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Set<Role> getRoles() {
        return Set.copyOf(roles);
    }

    public String getDepartment() {
        return department;
    }

    public Long getManagerId() {
        return managerId;
    }

    public boolean isActive() {
        return active;
    }

    public long getVersion() {
        return version;
    }
}
