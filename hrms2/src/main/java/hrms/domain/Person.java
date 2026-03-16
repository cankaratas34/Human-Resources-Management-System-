package hrms.domain;

import java.time.LocalDate;

/**
 * Person.java  —  Abstract Base Class
 * package: hrms.domain
 *
 * Week 2: Inheritance
 * Holds personal data shared by all people in the system.
 * Employee extends this class.
 */
public abstract class Person {

    private final Long      id;
    private       String    firstName;
    private       String    lastName;
    private       String    nationalId;
    private       String    email;
    private       String    phone;
    private       String    gender;
    private       LocalDate birthDate;
    private       String    bloodType;
    private       String    address;

    // Protected constructor — only subclasses can call
    protected Person(Long id, String firstName, String lastName,
                     String nationalId, String email, String phone,
                     String gender, LocalDate birthDate,
                     String bloodType, String address) {
        this.id         = id;
        this.firstName  = firstName;
        this.lastName   = lastName;
        this.nationalId = nationalId;
        this.email      = email;
        this.phone      = phone;
        this.gender     = gender;
        this.birthDate  = birthDate;
        this.bloodType  = bloodType;
        this.address    = address;
    }

    // Abstract method — every subclass must implement
    public abstract String getInfo();

    // Utility
    public String getFullName() { return firstName + " " + lastName; }

    // Getters & Setters
    public Long      getId()                    { return id; }
    public String    getFirstName()             { return firstName; }
    public void      setFirstName(String v)     { this.firstName = v; }
    public String    getLastName()              { return lastName; }
    public void      setLastName(String v)      { this.lastName = v; }
    public String    getNationalId()            { return nationalId; }
    public String    getEmail()                 { return email; }
    public void      setEmail(String v)         { this.email = v; }
    public String    getPhone()                 { return phone; }
    public void      setPhone(String v)         { this.phone = v; }
    public String    getGender()                { return gender; }
    public void      setGender(String v)        { this.gender = v; }
    public LocalDate getBirthDate()             { return birthDate; }
    public void      setBirthDate(LocalDate v)  { this.birthDate = v; }
    public String    getBloodType()             { return bloodType; }
    public void      setBloodType(String v)     { this.bloodType = v; }
    public String    getAddress()               { return address; }
    public void      setAddress(String v)       { this.address = v; }

    @Override
    public String toString() {
        return getFullName() + " <" + email + ">";
    }
}
