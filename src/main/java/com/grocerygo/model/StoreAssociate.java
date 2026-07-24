package com.grocerygo.model;

public class StoreAssociate extends User {
    private Store assignedStore;
    public StoreAssociate(String id, String name, String email, String passwordHash, Store store) {
        super(id, name, email, passwordHash);
        this.assignedStore = store;
    }
    public Store getAssignedStore() { return assignedStore; }
    public void setAssignedStore(Store s) { this.assignedStore = s; }
}
