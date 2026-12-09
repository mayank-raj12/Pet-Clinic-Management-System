import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Basic Swing interface for the Pet Clinic Management System.
 * Each tab asks for input, passes it to ClinicManager for processing,
 * and shows the result (or an error message) in the output area.
 */
public class PetClinicGUI extends JFrame {

    /** A piece of work run when a button is clicked. */
    private interface Task {
        void run() throws InvalidInputException, PetNotFoundException;
    }

    private final ClinicManager clinic = new ClinicManager();
    private final JTextArea output = new JTextArea(14, 70);

    public PetClinicGUI() {
        super("Pet Clinic Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Owners", ownerTab());
        tabs.addTab("Pets", petTab());
        tabs.addTab("Appointments", appointmentTab());
        tabs.addTab("Treatment & Billing", billingTab());

        JButton clear = new JButton("Clear output");
        clear.addActionListener(e -> output.setText(""));
        JPanel outputPanel = new JPanel(new BorderLayout());
        outputPanel.setBorder(BorderFactory.createTitledBorder("Output"));
        outputPanel.add(new JScrollPane(output), BorderLayout.CENTER);
        outputPanel.add(clear, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.NORTH);
        add(outputPanel, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------- helpers
    private void print(String text) {
        output.append(text + "\n");
        output.setCaretPosition(output.getDocument().getLength());
    }

    /** Runs a task and shows any validation error in the output area. */
    private void run(Task task) {
        try {
            task.run();
        } catch (InvalidInputException | PetNotFoundException e) {
            print("ERROR: " + e.getMessage());
        }
    }

    private int readInt(JTextField field, String label) throws InvalidInputException {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(label + " must be a whole number.");
        }
    }

    private double readDouble(JTextField field, String label) throws InvalidInputException {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(label + " must be a number.");
        }
    }

    private JTextField field() {
        return new JTextField(20);
    }

    private JButton button(String text, Task task) {
        JButton b = new JButton(text);
        b.addActionListener(e -> run(task));
        return b;
    }

    private JPanel form(String[] labels, JComponent[] fields) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 5, 3, 5);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            p.add(new JLabel(labels[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            p.add(fields[i], c);
        }
        return p;
    }

    private JPanel section(String title, String[] labels, JComponent[] fields, JButton... buttons) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(form(labels, fields), BorderLayout.CENTER);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton b : buttons) {
            row.add(b);
        }
        p.add(row, BorderLayout.SOUTH);
        return p;
    }

    private JPanel stack(JPanel... sections) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (JPanel s : sections) {
            p.add(s);
        }
        return p;
    }

    // ---------------------------------------------------------------- tabs
    private JPanel ownerTab() {
        JTextField name = field();
        JTextField phone = field();
        JTextField address = field();

        return stack(section("Register owner",
                new String[]{"Owner name", "Phone (10 digits)", "Address"},
                new JComponent[]{name, phone, address},
                button("Register Owner", () -> {
                    Owner o = clinic.registerOwner(name.getText(), phone.getText(), address.getText());
                    print("Owner registered. Owner ID = " + o.getOwnerId());
                    name.setText("");
                    phone.setText("");
                    address.setText("");
                }),
                button("View All Owners", () -> {
                    if (clinic.getOwners().isEmpty()) {
                        print("No owners registered yet.");
                        return;
                    }
                    for (Owner o : clinic.getOwners()) {
                        print(o.toString());
                    }
                })));
    }

    private JPanel petTab() {
        JTextField ownerId = field();
        JComboBox<PetType> type = new JComboBox<>(PetType.values());
        JTextField name = field();
        JTextField age = field();
        JTextField query = field();

        JPanel register = section("Register pet",
                new String[]{"Owner ID", "Pet type", "Pet name", "Pet age (years)"},
                new JComponent[]{ownerId, type, name, age},
                button("Register Pet", () -> {
                    Pet p = clinic.registerPet(readInt(ownerId, "Owner ID"),
                            (PetType) type.getSelectedItem(), name.getText(), readDouble(age, "Pet age"));
                    print("Pet registered. Pet ID = " + p.getPetId());
                    print("Care note: " + p.getSpecialCare());
                    name.setText("");
                    age.setText("");
                }),
                button("View All Pets", () -> {
                    if (clinic.getPets().isEmpty()) {
                        print("No pets registered yet.");
                        return;
                    }
                    for (Pet p : clinic.getPets()) {
                        print(p.toString());
                    }
                }));

        JPanel search = section("Search pet",
                new String[]{"Pet ID or name"},
                new JComponent[]{query},
                button("Search", () -> {
                    String q = query.getText().trim();
                    if (q.isEmpty()) {
                        throw new InvalidInputException("Enter a pet ID or name to search.");
                    }
                    if (q.matches("\\d{1,9}")) {
                        Pet p = clinic.findPet(Integer.parseInt(q));
                        print(p.toString());
                        print("Vaccinations: " + (p.getVaccinations().isEmpty() ? "None" : p.getVaccinations()));
                    } else {
                        ArrayList<Pet> found = clinic.searchPetsByName(q);
                        if (found.isEmpty()) {
                            throw new PetNotFoundException("No pet matches that name.");
                        }
                        for (Pet p : found) {
                            print(p.toString());
                        }
                    }
                }));

        return stack(register, search);
    }

    private JPanel appointmentTab() {
        JTextField petId = field();
        JComboBox<String> doctor = new JComboBox<>();
        for (Doctor d : clinic.getDoctors()) {
            doctor.addItem(d.getDoctorId() + " - " + d.getName());
        }
        JTextField date = field();
        date.setText(LocalDate.now().plusDays(1).toString());
        JTextField time = field();
        time.setText("10:00");

        JTextField appointmentId = field();
        JComboBox<Status> status = new JComboBox<>(new Status[]{Status.COMPLETED, Status.CANCELLED});

        JPanel book = section("Book appointment",
                new String[]{"Pet ID", "Doctor", "Date (yyyy-MM-dd)", "Time (HH:mm, 24-hour)"},
                new JComponent[]{petId, doctor, date, time},
                button("Book Appointment", () -> {
                    int doctorId = Integer.parseInt(((String) doctor.getSelectedItem()).split(" - ")[0]);
                    Appointment a = clinic.bookAppointment(readInt(petId, "Pet ID"), doctorId,
                            date.getText(), time.getText());
                    print("Appointment booked. Appointment ID = " + a.getAppointmentId());
                }));

        JPanel update = section("Update appointment",
                new String[]{"Appointment ID", "Mark as"},
                new JComponent[]{appointmentId, status},
                button("Update Status", () -> {
                    clinic.changeAppointmentStatus(readInt(appointmentId, "Appointment ID"),
                            (Status) status.getSelectedItem());
                    print("Appointment updated successfully.");
                }),
                button("View Appointment History", () -> {
                    if (clinic.getAppointments().isEmpty()) {
                        print("No appointments yet.");
                        return;
                    }
                    for (Appointment a : clinic.getAppointments()) {
                        print(a.toString());
                    }
                }));

        return stack(book, update);
    }

    private JPanel billingTab() {
        JTextField appointmentId = field();
        JTextField diagnosis = field();
        JTextField medicines = field();
        JTextField cost = field();
        JTextField vaccinePetId = field();
        JTextField vaccine = field();
        JTextField ownerId = field();

        JPanel treatment = section("Treatment and bill (by appointment ID)",
                new String[]{"Appointment ID", "Diagnosis", "Medicines (optional)", "Treatment cost (Rs.)"},
                new JComponent[]{appointmentId, diagnosis, medicines, cost},
                button("Record Treatment", () -> {
                    Treatment t = clinic.recordTreatment(readInt(appointmentId, "Appointment ID"),
                            diagnosis.getText(), medicines.getText(), readDouble(cost, "Treatment cost"));
                    print("Treatment recorded: " + t);
                }),
                button("Calculate Bill", () -> {
                    int id = readInt(appointmentId, "Appointment ID");
                    Appointment a = clinic.findAppointment(id);
                    Pet pet = a.getPet();
                    Treatment t = clinic.findTreatmentFor(id);
                    double total = clinic.calculateBill(id);
                    print("----------- BILL -----------");
                    print("Pet             : " + pet.getName() + " (" + pet.getType() + ", age " + pet.getAge() + ")");
                    print("Owner           : " + pet.getOwner().getName());
                    print(String.format("Base fee        : Rs.%.2f", pet.getConsultationFee()));
                    if (pet.getAge() > Pet.SENIOR_AGE) {
                        print(String.format("Senior surcharge: Rs.%.2f", Pet.SENIOR_SURCHARGE));
                    }
                    print(String.format("Treatment cost  : Rs.%.2f", t == null ? 0.0 : t.getCost()));
                    print(String.format("TOTAL           : Rs.%.2f", total));
                    print("----------------------------");
                }));

        JPanel vaccination = section("Vaccination record",
                new String[]{"Pet ID", "Vaccine name"},
                new JComponent[]{vaccinePetId, vaccine},
                button("Add Vaccination", () -> {
                    clinic.addVaccination(readInt(vaccinePetId, "Pet ID"), vaccine.getText());
                    print("Vaccination record added.");
                    vaccine.setText("");
                }));

        JPanel summary = section("Owner billing summary",
                new String[]{"Owner ID"},
                new JComponent[]{ownerId},
                button("Show Total Billed", () -> {
                    int id = readInt(ownerId, "Owner ID");
                    double total = clinic.ownerBillingTotal(id);
                    print(String.format("Total billed to %s (completed visits): Rs.%.2f",
                            clinic.findOwner(id).getName(), total));
                }));

        return stack(treatment, vaccination, summary);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PetClinicGUI().setVisible(true));
    }
}
