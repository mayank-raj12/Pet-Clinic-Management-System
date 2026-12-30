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
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs a small local web server (built into the JDK) that serves the HTML/CSS/JS page
 * in the "web" folder, manages per-user login/signup accounts with isolated ClinicManager
 * workspaces, and requires the logged-in user's password before deleting records/history.
 * Start it with:  java PetClinicWeb   then open http://localhost:8080
 */
public class PetClinicWeb {
    private static final int PORT = 8080;
    private static final String SESSION_COOKIE = "PETCLINIC_SESSION";
    private static final SecureRandom TOKEN_RANDOM = new SecureRandom();

    // Shared doctor directory for dropdown rendering on the page
    private static final ClinicManager doctorDirectory = new ClinicManager();

    // In-memory accounts (keyed by lowercase userId) and active session tokens
    private static final ConcurrentHashMap<String, UserAccount> accounts = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, UserAccount> sessions = new ConcurrentHashMap<>();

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
        for (Doctor d : doctorDirectory.getDoctors()) {
            String label = d.getDoctorId() + " - " + d.getName();
            sb.append("<option value=\"").append(d.getDoctorId()).append("\">")
              .append(label.replace("&", "&amp;").replace("<", "&lt;"))
              .append("</option>");
        }
        return sb.toString();
    }

    // -------------------------------------------------------------------- Auth
    private static String getSessionToken(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies == null) return null;
        for (String header : cookies) {
            for (String part : header.split(";")) {
                String[] kv = part.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals(SESSION_COOKIE)) {
                    return kv[1].trim();
                }
            }
        }
        return null;
    }

    private static UserAccount getCurrentAccount(HttpExchange exchange) {
        String token = getSessionToken(exchange);
        return token == null ? null : sessions.get(token);
    }

    private static String createSession(UserAccount account) {
        byte[] bytes = new byte[32];
        TOKEN_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, account);
        return token;
    }

    private static void setSessionCookie(HttpExchange exchange, String token) {
        exchange.getResponseHeaders().add("Set-Cookie",
                SESSION_COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private static void clearSessionCookie(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Set-Cookie",
                SESSION_COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0");
    }

    private static String accountPayload(UserAccount account) {
        return account.getUserId() + "|" + account.getDisplayName();
    }

    private static void requirePassword(UserAccount account, Map<String, String> p) throws SecurityException {
        String password = text(p, "password");
        if (password.isEmpty()) {
            throw new SecurityException("Enter your account password to confirm deletion.");
        }
        if (!account.verifyPassword(password)) {
            throw new SecurityException("Incorrect password. Nothing was deleted.");
        }
    }

    // -------------------------------------------------------------------- API
    private static void handleApi(HttpExchange exchange) throws IOException {
        String action = exchange.getRequestURI().getPath().substring("/api/".length());
        try {
            if (action.equals("doctors")) {
                StringBuilder sb = new StringBuilder();
                for (Doctor d : doctorDirectory.getDoctors()) {
                    sb.append(d.getDoctorId()).append("|").append(d.getName()).append("\n");
                }
                send(exchange, 200, "text/plain", sb.toString());
                return;
            }

            if (action.equals("me")) {
                UserAccount account = getCurrentAccount(exchange);
                if (account == null) {
                    send(exchange, 401, "text/plain", "Not logged in.");
                    return;
                }
                send(exchange, 200, "text/plain", accountPayload(account));
                return;
            }

            if (!exchange.getRequestMethod().equals("POST")) {
                send(exchange, 405, "text/plain", "Use POST for this action.");
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> params = parse(body);

            if (action.equals("signup")) {
                String userId = UserAccount.validateUserId(text(params, "userId"));
                String key = userId.toLowerCase();
                String password = text(params, "password");
                String confirm = text(params, "confirmPassword");
                if (!password.equals(confirm)) {
                    send(exchange, 400, "text/plain", "Passwords do not match.");
                    return;
                }
                UserAccount newAccount = new UserAccount(userId, text(params, "displayName"), password);
                UserAccount existing = accounts.putIfAbsent(key, newAccount);
                if (existing != null) {
                    send(exchange, 400, "text/plain", "User ID '" + userId + "' is already taken. Please log in or choose another ID.");
                    return;
                }
                String token = createSession(newAccount);
                setSessionCookie(exchange, token);
                send(exchange, 200, "text/plain", accountPayload(newAccount));
                return;
            }

            if (action.equals("login")) {
                String userId = text(params, "userId").trim();
                String password = text(params, "password");
                if (userId.isEmpty() || password.isEmpty()) {
                    send(exchange, 400, "text/plain", "Enter both User ID and password.");
                    return;
                }
                UserAccount account = accounts.get(userId.toLowerCase());
                if (account == null || !account.verifyPassword(password)) {
                    send(exchange, 401, "text/plain", "Invalid User ID or password.");
                    return;
                }
                String token = createSession(account);
                setSessionCookie(exchange, token);
                send(exchange, 200, "text/plain", accountPayload(account));
                return;
            }

            if (action.equals("logout")) {
                String token = getSessionToken(exchange);
                if (token != null) sessions.remove(token);
                clearSessionCookie(exchange);
                send(exchange, 200, "text/plain", "Logged out.");
                return;
            }

            UserAccount account = getCurrentAccount(exchange);
            if (account == null) {
                send(exchange, 401, "text/plain", "Session expired. Please log in again.");
                return;
            }

            synchronized (account) {
                String reply = process(account, action, params);
                send(exchange, 200, "text/plain", reply);
            }
        } catch (SecurityException e) {
            send(exchange, 403, "text/plain", e.getMessage());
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

    /** Takes the form data, calls the logged-in user's ClinicManager and returns text for the page. */
    private static String process(UserAccount account, String action, Map<String, String> p)
            throws InvalidInputException, PetNotFoundException {
        ClinicManager clinic = account.getClinic();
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
            case "viewTreatments": {
                if (clinic.getTreatments().isEmpty()) return "No treatments recorded yet.";
                for (Treatment t : clinic.getTreatments()) sb.append(t).append("\n");
                return sb.toString().trim();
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
            case "updateDisplayName": {
                String newName = text(p, "displayName").trim();
                if (newName.isEmpty()) {
                    throw new InvalidInputException("Display name cannot be empty.");
                }
                account.setDisplayName(newName);
                return accountPayload(account);
            }

            // --------------------------------- password-protected deletions
            case "deleteOwner": {
                requirePassword(account, p);
                Owner o = clinic.deleteOwner(number(p, "ownerId", "Owner ID"));
                return "Deleted owner " + o.getName() + " (ID " + o.getOwnerId() + ") and associated records.";
            }
            case "deletePet": {
                requirePassword(account, p);
                Pet pet = clinic.deletePet(number(p, "petId", "Pet ID"));
                return "Deleted pet " + pet.getName() + " (ID " + pet.getPetId() + ") and associated appointments.";
            }
            case "deleteAppointment": {
                requirePassword(account, p);
                Appointment a = clinic.deleteAppointment(number(p, "appointmentId", "Appointment ID"));
                return "Deleted appointment ID " + a.getAppointmentId() + " (" + a.getPet().getName() + ").";
            }
            case "deleteTreatment": {
                requirePassword(account, p);
                Treatment t = clinic.deleteTreatment(number(p, "treatmentId", "Treatment ID"));
                return "Deleted treatment ID " + t.getTreatmentId() + " (Appointment #"
                        + t.getAppointment().getAppointmentId() + ").";
            }
            case "clearOwners": {
                requirePassword(account, p);
                int count = clinic.clearOwners();
                return "Cleared owners history (" + count + " owner(s) and related records deleted).";
            }
            case "clearPets": {
                requirePassword(account, p);
                int count = clinic.clearPets();
                return "Cleared pets history (" + count + " pet(s) and related appointments/treatments deleted).";
            }
            case "clearAppointments": {
                requirePassword(account, p);
                int count = clinic.clearAppointments();
                return "Cleared appointments history (" + count + " appointment(s) and related treatments deleted).";
            }
            case "clearTreatments": {
                requirePassword(account, p);
                int count = clinic.clearTreatments();
                return "Cleared treatments history (" + count + " treatment(s) deleted).";
            }
            case "clearBilling": {
                requirePassword(account, p);
                int count = clinic.clearBilling();
                return "Cleared billing history (" + count + " treatment/billed record(s) deleted).";
            }
            case "clearAll": {
                requirePassword(account, p);
                clinic.clearAll();
                return "Cleared all clinic history (owners, pets, appointments, treatments, and billing).";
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
