package com.homework.entities;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homework.annotations.Save;

import java.util.Objects;

@Save("json")
public final class Supplier {

    private int id;
    private String name;
    private String address;
    private String phone;
    private String email;

    @JsonCreator
    public Supplier(@JsonProperty("id") int id,
                    @JsonProperty("name") String name,
                    @JsonProperty("address") String address,
                    @JsonProperty("phone") String phone,
                    @JsonProperty("email") String email) {
        setId(id);
        setName(name);
        setAddress(address);
        setPhone(phone);
        setEmail(email);
    }

    public Supplier(int id, String name) {
        this(id, name, null, null, null);
    }

    // getters and setters
    public int getId() {
        return id;
    }

    private void setId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Id must be a positive integer");
        }
        this.id = id;
    }

    public String getName() {
        return name;
    }

    private void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = name.trim();
    }

    public String getAddress() {
        return address != null ?  address : "";
    }

    public void setAddress(String address) {
        this.address = normalize(address);
    }

    public String getPhone() {
        return phone != null ?  phone : "";
    }

    public void setPhone(String phone) {
        phone = normalize(phone);

        if (phone != null) {
            boolean first = true;
            for (char c : phone.toCharArray()) {
                if (!Character.isDigit(c) && !(first && c == '+')) {
                    throw new IllegalArgumentException("Invalid phone number");
                }

                first = false;
            }
        }

        this.phone = phone;
    }

    public String getEmail() {
        return email != null ?  email : "";
    }

    public void setEmail(String email) {
        email = normalize(email);

        if (email != null) {
            // an e-mail must have single @ symbol and domain name part
            // must have at least one '.' and it can't be in the start or end of string
            int at = email.indexOf('@');
            if (at <= 0 || at != email.lastIndexOf('@')
                    || email.contains(" ")
                    || email.indexOf('.', at) <= at + 1
                    || email.endsWith(".")) {
                throw new IllegalArgumentException("Invalid email: " + email);
            }
        }
        this.email = email;
    }

    // private methods

    private static String normalize(String s) {
        if (s == null) {
            return null;
        }
        s = s.trim();
        return s.isEmpty() ? null : s;
    }


    // Inherited methods

    @Override
    public String toString() {
        return id + " " + name + " " + address + " " + phone + " " + email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Supplier other)) return false;
        return id == other.id;
    }

     @Override
     public int hashCode() {
        return Objects.hash(id);
     }

}
