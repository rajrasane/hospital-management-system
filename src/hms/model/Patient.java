package hms.model;

public final class Patient {
    public final int id, age;
    public final String name, gender, phone, address;

    public Patient(int id, String name, int age, String gender, String phone, String address) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.phone = phone;
        this.address = address;
    }

    @Override public String toString() { return id + " - " + name; }
}
