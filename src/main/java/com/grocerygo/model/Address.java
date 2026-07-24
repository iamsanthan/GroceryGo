package com.grocerygo.model;

public final class Address {
    private final String street, city, state, zip, country;
    public Address(String street, String city, String state, String zip, String country) {
        this.street = street; this.city = city; this.state = state; this.zip = zip; this.country = country;
    }
    public String getStreet()  { return street; }
    public String getCity()    { return city; }
    public String getState()   { return state; }
    public String getZip()     { return zip; }
    public String getCountry() { return country; }
    public String oneLine() { return street + ", " + city + ", " + state + " " + zip; }
}
