package com.grocerygo.model;

public abstract class User {
    protected final String id;
    protected String name;
    protected String email;
    protected String passwordHash;

    protected User(String id, String name, String email, String passwordHash) {
        this.id = id; this.name = name; this.email = email; this.passwordHash = passwordHash;
    }
    public String getId()                   { return id; }
    public String getName()                 { return name; }
    public String getEmail()                { return email; }
    public String getPasswordHash()         { return passwordHash; }
    public void setName(String name)        { this.name = name; }
    public void setEmail(String email)      { this.email = email; }
    public void setPasswordHash(String h)   { this.passwordHash = h; }
}
