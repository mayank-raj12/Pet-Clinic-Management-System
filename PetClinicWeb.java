import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Runs a small local web server (built into the JDK) that serves the HTML/CSS page
 * in the "web" folder and passes the form data to ClinicManager for processing.
 * Start it with:  java PetClinicWeb   then open http://localhost:8080
 */
public class PetClinicWeb {
    private static final int PORT = 8080;
    private static final ClinicManager clinic = new ClinicManager();

    public static void main(String[] args) throws IOException {
        Path webDir = findWebDir();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);
        server.createContext("/api/", PetClinicWeb::handleApi);
        server.createContext("/", exchange -> serveFile(exchange, webDir));
        server.start();
        System.out.println("Pet Clinic is running. Open http://localhost:" + PORT + " in your browser.");
        System.out.println("Press Ctrl+C in this terminal to stop it.");
    }

    private static Path findWebDir() {
        Path[] candidates = {Paths.get("web"), Paths.get("PetClinic", "web")};
        for (Path p : candidates) {
            if (Files.isDirectory(p)) {
                return p.toAbsolutePath().normalize();
            }
        }
        System.out.println("Could not find the 'web' folder. Run this program from inside the PetClinic folder.");
        System.exit(1);
        return null;
    }

    // ------------------------------------------------------------ static files
    private static void serveFile(HttpExchange exchange, Path webDir) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        Path file = webDir.resolve(path.substring(1)).normalize();
        if (!file.startsWith(webDir) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain", "Page not found.");
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html"
                : name.endsWith(".css") ? "text/css"
                : name.endsWith(".js") ? "application/javascript"
                : "application/octet-stream";
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (name.equals("index.html")) {
            content = content.replace("<!--DOCTOR_OPTIONS-->", doctorOptions());
        }
        send(exchange, 200, type, content);
    }

    /** Builds the <option> tags for the doctor dropdown from the clinic's doctor list. */
    private static String doctorOptions() {
        StringBuilder sb = new StringBuilder();
        for (Doctor d : clinic.getDoctors()) {
            String label = d.getDoctorId() + " - " + d.getName();
            sb.append("<option value=\"").append(d.getDoctorId()).append("\">")
              .append(label.replace("&", "&amp;").replace("<", "&lt;"))
              .append("</option>");
        }
        return sb.toString();
    }

    // -------------------------------------------------------------------- API
    private static void handleApi(HttpExchange exchange) throws IOException {
        String action = exchange.getRequestURI().getPath().substring("/api/".length());
        try {
            if (action.equals("doctors")) {
                StringBuilder sb = new StringBuilder();
                for (Doctor d : clinic.getDoctors()) {
                    sb.append(d.getDoctorId()).append("|").append(d.getName()).append("\n");
                }
                send(exchange, 200, "text/plain", sb.toString());
                return;
            }
            if (!exchange.getRequestMethod().equals("POST")) {
                send(exchange, 405, "text/plain", "Use POST for this action.");
                return;
            }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            send(exchange, 200, "text/plain", process(action, parse(body)));
        } catch (InvalidInputException | PetNotFoundException e) {
            send(exchange, 400, "text/plain", e.getMessage());
        }
    }

    private static Map<String, String> parse(String body) {
        Map<String, String> params = new HashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) continue;
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            params.put(key, value);
        }
        return params;
    }

    private static String text(Map<String, String> p, String key) {
        return p.getOrDefault(key, "");
    }

    private static int number(Map<String, String> p, String key, String label) throws InvalidInputException {
        try {
            return Integer.parseInt(text(p, key).trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(label + " must be a whole number.");
        }
    }

    private static double decimal(Map<String, String> p, String key, String label) throws InvalidInputException {
        try {
            return Double.parseDouble(text(p, key).trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(label + " must be a number.");
        }
    }

    /** Takes the form data, calls ClinicManager and returns the text to show on the page. */
    private static String process(String action, Map<String, String> p)
            throws InvalidInputException, PetNotFoundException {
        StringBuilder sb = new StringBuilder();
        switch (action) {
            case "registerOwner": {
                Owner o = clinic.registerOwner(text(p, "name"), text(p, "phone"), text(p, "address"));
                return "Owner registered. Owner ID = " + o.getOwnerId();
            }
            case "viewOwners": {
                if (clinic.getOwners().isEmpty()) return "No owners registered yet.";
                for (Owner o : clinic.getOwners()) sb.append(o).append("\n");
                return sb.toString().trim();
            }
            case "registerPet": {
                PetType type;
                try {
                    type = PetType.valueOf(text(p, "type").trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                    throw new InvalidInputException("Choose a valid pet type.");
                }
                Pet pet = clinic.registerPet(number(p, "ownerId", "Owner ID"), type,
                        text(p, "name"), decimal(p, "age", "Pet age"));
                return "Pet registered. Pet ID = " + pet.getPetId() + "\nCare note: " + pet.getSpecialCare();
            }
            case "viewPets": {
                if (clinic.getPets().isEmpty()) return "No pets registered yet.";
                for (Pet pet : clinic.getPets()) sb.append(pet).append("\n");
                return sb.toString().trim();
            }
            case "searchPet": {
                String q = text(p, "q").trim();
                if (q.isEmpty()) throw new InvalidInputException("Enter a pet ID or name to search.");
                if (q.matches("\\d{1,9}")) {
                    Pet pet = clinic.findPet(Integer.parseInt(q));
                    return pet + "\nVaccinations: "
                            + (pet.getVaccinations().isEmpty() ? "None" : pet.getVaccinations());
                }
                ArrayList<Pet> found = clinic.searchPetsByName(q);
                if (found.isEmpty()) throw new PetNotFoundException("No pet matches that name.");
                for (Pet pet : found) sb.append(pet).append("\n");
                return sb.toString().trim();
            }
            case "bookAppointment": {
                Appointment a = clinic.bookAppointment(number(p, "petId", "Pet ID"),
                        number(p, "doctorId", "Doctor"), text(p, "date"), text(p, "time"));
                return "Appointment booked. Appointment ID = " + a.getAppointmentId();
            }
            case "updateAppointment": {
                Status status;
                try {
                    status = Status.valueOf(text(p, "status").trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                    throw new InvalidInputException("Choose a valid status.");
                }
                if (status == Status.SCHEDULED) throw new InvalidInputException("Choose COMPLETED or CANCELLED.");
                clinic.changeAppointmentStatus(number(p, "appointmentId", "Appointment ID"), status);
                return "Appointment updated successfully.";
            }
            case "viewAppointments": {
                if (clinic.getAppointments().isEmpty()) return "No appointments yet.";
                for (Appointment a : clinic.getAppointments()) sb.append(a).append("\n");
                return sb.toString().trim();
            }
            case "recordTreatment": {
                Treatment t = clinic.recordTreatment(number(p, "appointmentId", "Appointment ID"),
                        text(p, "diagnosis"), text(p, "medicines"), decimal(p, "cost", "Treatment cost"));
                return "Treatment recorded: " + t;
            }
            case "calculateBill": {
                int id = number(p, "appointmentId", "Appointment ID");
                Appointment a = clinic.findAppointment(id);
                Pet pet = a.getPet();
                Treatment t = clinic.findTreatmentFor(id);
                double total = clinic.calculateBill(id);
                sb.append("----------- BILL -----------\n");
                sb.append("Pet             : ").append(pet.getName()).append(" (").append(pet.getType())
                        .append(", age ").append(pet.getAge()).append(")\n");
                sb.append("Owner           : ").append(pet.getOwner().getName()).append("\n");
                sb.append(String.format("Base fee        : Rs.%.2f%n", pet.getConsultationFee()));
                if (pet.getAge() > Pet.SENIOR_AGE) {
                    sb.append(String.format("Senior surcharge: Rs.%.2f%n", Pet.SENIOR_SURCHARGE));
                }
                sb.append(String.format("Treatment cost  : Rs.%.2f%n", t == null ? 0.0 : t.getCost()));
                sb.append(String.format("TOTAL           : Rs.%.2f%n", total));
                sb.append("----------------------------");
                return sb.toString();
            }
            case "addVaccination": {
                clinic.addVaccination(number(p, "petId", "Pet ID"), text(p, "vaccine"));
                return "Vaccination record added.";
            }
            case "ownerTotal": {
                int id = number(p, "ownerId", "Owner ID");
                double total = clinic.ownerBillingTotal(id);
                return String.format("Total billed to %s (completed visits): Rs.%.2f",
                        clinic.findOwner(id).getName(), total);
            }
            default:
                throw new InvalidInputException("Unknown action: " + action);
        }
    }

    private static void send(HttpExchange exchange, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
