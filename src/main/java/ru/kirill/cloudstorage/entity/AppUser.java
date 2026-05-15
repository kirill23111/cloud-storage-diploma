package ru.kirill.cloudstorage.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String login;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<StoredFile> files = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<AuthToken> tokens = new HashSet<>();

    public AppUser() {
    }

    public AppUser(Long id, String login, String passwordHash, Set<StoredFile> files, Set<AuthToken> tokens) {
        this.id = id;
        this.login = login;
        this.passwordHash = passwordHash;
        this.files = files == null ? new HashSet<>() : files;
        this.tokens = tokens == null ? new HashSet<>() : tokens;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Set<StoredFile> getFiles() {
        return files;
    }

    public void setFiles(Set<StoredFile> files) {
        this.files = files;
    }

    public Set<AuthToken> getTokens() {
        return tokens;
    }

    public void setTokens(Set<AuthToken> tokens) {
        this.tokens = tokens;
    }
}
