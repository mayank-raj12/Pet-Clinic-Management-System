# Pet Clinic Management System (Core Java, console)

## Compile and run
    javac *.java
    java Main

(Core Java only, no external libraries. Tested on Java 21 only; confirm it compiles on your lab's JDK version.)

## Optional window (Swing) interface
    javac *.java
    java PetClinicGUI

Same logic as the console menu, with tabs for owners, pets, appointments and billing.

## Optional browser (HTML/CSS) interface
    javac *.java
    java PetClinicWeb

Then open http://localhost:8080 in a browser. Run it from inside the PetClinic folder.
The page (in the web folder) only collects input and shows output; all processing is done by the Java classes.

## Files
| File | Purpose |
|---|---|
| Main.java | Menu-driven console UI, input handling |
| PetClinicGUI.java | Optional Swing window using the same ClinicManager |
| PetClinicWeb.java + web/ | Optional browser interface: Java server plus index.html, style.css, script.js |
| ClinicManager.java | ArrayLists + all business logic (booking, billing, search) |
| Pet.java | Abstract base class (abstraction, encapsulation) |
| Dog.java, Cat.java, Bird.java | Subclasses: inheritance + method overriding |
| Owner.java, Doctor.java, Appointment.java, Treatment.java | Entity classes |
| PetType.java, Status.java | Enumerations |
| InvalidInputException.java, PetNotFoundException.java | Custom exceptions |

## Concepts used
Encapsulation (private fields, validated setters), Abstraction (abstract Pet),
Inheritance (Dog/Cat/Bird extend Pet), Method Overriding (getConsultationFee, getSpecialCare),
Method Overloading (ClinicManager.calculateBill x3), Polymorphism (ArrayList<Pet>),
Enumerations (PetType, Status), ArrayList, Exception Handling (custom + NumberFormat handling).

## Fee rules
Base fee: Dog Rs.500, Cat Rs.400, Bird Rs.300. Senior surcharge Rs.100 if age > 8.
Total bill = base fee + surcharge + recorded treatment cost.

## Tested cases (all passed)
| Input | Result |
|---|---|
| Phone "98765" | Rejected: must be 10 digits |
| Pet age -2 | Rejected: age must be 0-40 |
| Text where a number is expected | Error shown, menu continues |
| Unknown pet / appointment ID | PetNotFoundException / error message |
| Same doctor, same date and time twice | Rejected as double booking |
| Date "15-01-2027" | Rejected: use yyyy-MM-dd |
| Past date | Rejected |
| Cancel an already completed appointment | Rejected |
| Bill for cancelled appointment | Rejected |
| Dog age 10, treatment Rs.800 | Total Rs.1400 (500 + 100 + 800) |
