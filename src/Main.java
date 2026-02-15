import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public class Main {
    private static final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8.name());
    private static final List<Employee> employees = new ArrayList<>();
    private static Path autosavePath = Paths.get("employees_autosave.csv");
    private static boolean employeesDirty = false;
    public static void main(String[] args) {
        System.out.println("Hello and welcome!");
        System.out.print("Load employees from CSV at startup? Enter path or press Enter to skip: ");
        String startPath = scanner.nextLine().trim();
        if (!startPath.isEmpty()) {
            try {
                loadEmployees(Paths.get(startPath));
                System.out.println("Loaded " + employees.size() + " employees.");
            } catch (IOException e) {
                System.out.println("Failed to load employees: " + e.getMessage());
            }
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (employeesDirty) {
                    saveEmployees(autosavePath);
                    System.out.println("\nEmployees autosaved to " + autosavePath.toAbsolutePath());
                }
            } catch (IOException e) {
                System.err.println("Failed to autosave employees: " + e.getMessage());
            }
        }));
        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    task1_compareFiles();
                    break;
                case "2":
                    task2_longestLine();
                    break;
                case "3":
                    task3_arrayFileCreator();
                    break;
                case "4":
                    task4_censorWords();
                    break;
                case "5":
                    task5_employeeSystem();
                    break;
                case "6":
                    running = false;
                    break;
                default:
                    System.out.println("Unknown choice. Please enter a number from the menu.");
            }
        }
        System.out.println("Exiting. Goodbye.");
    }
    private static void printMainMenu() {
        System.out.println();
        System.out.println("Main menu:");
        System.out.println("1) Compare two files (show differing lines)");
        System.out.println("2) Find longest line in a file");
        System.out.println("3) Create file from integer array (original, evens, odds, reversed)");
        System.out.println("4) Censor banned words in a file");
        System.out.println("5) Employee management system");
        System.out.println("6) Exit");
        System.out.print("Select an option: ");
    }
    private static void task1_compareFiles() {
        System.out.print("Enter path to first file: ");
        Path p1 = Paths.get(scanner.nextLine().trim());
        System.out.print("Enter path to second file: ");
        Path p2 = Paths.get(scanner.nextLine().trim());
        try {
            List<String> a = readAllLinesSafe(p1);
            List<String> b = readAllLinesSafe(p2);
            int max = Math.max(a.size(), b.size());
            boolean anyDiff = false;
            for (int i = 0; i < max; i++) {
                String la = i < a.size() ? a.get(i) : null;
                String lb = i < b.size() ? b.get(i) : null;
                if (!Objects.equals(la, lb)) {
                    anyDiff = true;
                    System.out.println("Line " + (i + 1) + ":");
                    System.out.println("  File1: " + (la == null ? "<no line>" : la));
                    System.out.println("  File2: " + (lb == null ? "<no line>" : lb));
                }
            }
            if (!anyDiff) System.out.println("Files are identical (by lines).");
        } catch (IOException e) {
            System.out.println("I/O error: " + e.getMessage());
        }
    }
    private static void task2_longestLine() {
        System.out.print("Enter path to file: ");
        Path p = Paths.get(scanner.nextLine().trim());
        try {
            List<String> lines = readAllLinesSafe(p);
            if (lines.isEmpty()) {
                System.out.println("File is empty.");
                return;
            }
            String longest = "";
            int longestLen = 0;
            for (String line : lines) {
                int len = line.codePointCount(0, line.length());
                if (len > longestLen) {
                    longestLen = len;
                    longest = line;
                }
            }
            System.out.println("Longest line (length=" + longestLen + "):");
            System.out.println(longest);
        } catch (IOException e) {
            System.out.println("I/O error: " + e.getMessage());
        }
    }
    private static void task3_arrayFileCreator() {
        System.out.print("Enter output file path to create: ");
        Path out = Paths.get(scanner.nextLine().trim());
        System.out.print("Enter integers (comma or space separated), e.g. 1,2,3 or 1 2 3: ");
        String arrInput = scanner.nextLine().trim();
        int[] arr;
        try {
            arr = parseIntArray(arrInput);
        } catch (NumberFormatException e) {
            System.out.println("Invalid integer input: " + e.getMessage());
            return;
        }
        String line1 = joinInts(arr);
        String line2 = joinInts(filterEven(arr));
        String line3 = joinInts(filterOdd(arr));
        String line4 = joinInts(reverse(arr));
        List<String> outLines = Arrays.asList(line1, line2, line3, line4);
        try {
            writeAllLinesSafe(out, outLines);
            System.out.println("Wrote file: " + out.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Failed to write file: " + e.getMessage());
        }
    }
    private static void task4_censorWords() {
        System.out.print("Enter source file path: ");
        Path src = Paths.get(scanner.nextLine().trim());
        System.out.print("Enter banned words (comma separated), e.g. bad,foo: ");
        String bannedInput = scanner.nextLine().trim();
        if (bannedInput.isEmpty()) {
            System.out.println("No banned words provided. Aborting.");
            return;
        }
        String[] bannedArr = Arrays.stream(bannedInput.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
        if (bannedArr.length == 0) {
            System.out.println("No banned words parsed. Aborting.");
            return;
        }
        try {
            List<String> lines = readAllLinesSafe(src);
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String bw : bannedArr) counts.put(bw, 0);

            List<String> outLines = new ArrayList<>(lines.size());
            for (String line : lines) {
                String mod = line;
                for (String bw : bannedArr) {
                    Pattern p = Pattern.compile(Pattern.quote(bw), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
                    Matcher m = p.matcher(mod);
                    StringBuffer sb = new StringBuffer();
                    int localCount = 0;
                    while (m.find()) {
                        localCount++;
                        String stars = repeat('*', m.group().codePointCount(0, m.group().length()));
                        m.appendReplacement(sb, Matcher.quoteReplacement(stars));
                    }
                    m.appendTail(sb);
                    mod = sb.toString();
                    counts.put(bw, counts.get(bw) + localCount);
                }
                outLines.add(mod);
            }

            Path target = makeCensoredPath(src);
            writeAllLinesSafe(target, outLines);
            System.out.println("Censored file written to: " + target.toAbsolutePath());
            System.out.println("Report (counts per banned word):");
            int total = 0;
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                System.out.println(e.getKey() + ": " + e.getValue());
                total += e.getValue();
            }
            System.out.println("Total replacements: " + total);

        } catch (IOException e) {
            System.out.println("I/O error: " + e.getMessage());
        }
    }
    private static void task5_employeeSystem() {
        boolean back = false;
        while (!back) {
            printEmployeeMenu();
            String cmd = scanner.nextLine().trim();
            switch (cmd) {
                case "1":
                    addEmployeeInteractive();
                    break;
                case "2":
                    editEmployeeInteractive();
                    break;
                case "3":
                    deleteEmployeeInteractive();
                    break;
                case "4":
                    findByLastNameInteractive();
                    break;
                case "5":
                    listAllInteractive();
                    break;
                case "6":
                    saveEmployeesInteractive();
                    break;
                case "7":
                    loadEmployeesInteractive();
                    break;
                case "0":
                    back = true;
                    break;
                default:
                    System.out.println("Unknown command.");
            }
        }
    }
    private static void printEmployeeMenu() {
        System.out.println();
        System.out.println("Employee menu:");
        System.out.println("1) Add employee");
        System.out.println("2) Edit employee (by id)");
        System.out.println("3) Delete employee (by id)");
        System.out.println("4) Search employees by last name (substring)");
        System.out.println("5) List all employees (optionally filter)");
        System.out.println("6) Save employees to CSV file");
        System.out.println("7) Load employees from CSV file (replace current list)");
        System.out.println("0) Back to main menu");
        System.out.print("Choose: ");
    }
    private static void addEmployeeInteractive() {
        System.out.print("First name: ");
        String fn = scanner.nextLine().trim();
        System.out.print("Last name: ");
        String ln = scanner.nextLine().trim();
        LocalDate bd = promptForDate("Birth date (YYYY-MM-DD): ");
        System.out.print("Position: ");
        String pos = scanner.nextLine().trim();
        System.out.print("Salary (number): ");
        double salary = promptForDouble(0.0);
        Employee e = new Employee(UUID.randomUUID().toString(), fn, ln, bd, pos, salary);
        employees.add(e);
        employeesDirty = true;
        System.out.println("Added employee with id: " + e.id);
    }
    private static void editEmployeeInteractive() {
        System.out.print("Enter employee id to edit: ");
        String id = scanner.nextLine().trim();
        Optional<Employee> opt = employees.stream().filter(x -> x.id.equals(id)).findFirst();
        if (!opt.isPresent()) {
            System.out.println("Employee not found.");
            return;
        }
        Employee e = opt.get();
        System.out.println("Leave blank to keep current value.");
        System.out.println("Current first name: " + e.firstName);
        System.out.print("New first name: ");
        String fn = scanner.nextLine().trim();
        if (!fn.isEmpty()) e.firstName = fn;
        System.out.println("Current last name: " + e.lastName);
        System.out.print("New last name: ");
        String ln = scanner.nextLine().trim();
        if (!ln.isEmpty()) e.lastName = ln;
        System.out.println("Current birth date: " + e.birthDate);
        LocalDate bd = promptForDateNullable("New birth date (YYYY-MM-DD) or blank: ");
        if (bd != null) e.birthDate = bd;
        System.out.println("Current position: " + e.position);
        System.out.print("New position: ");
        String pos = scanner.nextLine().trim();
        if (!pos.isEmpty()) e.position = pos;
        System.out.println("Current salary: " + e.salary);
        System.out.print("New salary or blank: ");
        String salS = scanner.nextLine().trim();
        if (!salS.isEmpty()) {
            try {
                e.salary = Double.parseDouble(salS);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid salary input; keeping old salary.");
            }
        }
        employeesDirty = true;
        System.out.println("Employee updated.");
    }
    private static void deleteEmployeeInteractive() {
        System.out.print("Enter employee id to delete: ");
        String id = scanner.nextLine().trim();
        boolean removed = employees.removeIf(x -> x.id.equals(id));
        if (removed) {
            employeesDirty = true;
            System.out.println("Employee removed.");
        } else System.out.println("Employee not found.");
    }
    private static void findByLastNameInteractive() {
        System.out.print("Enter substring of last name to search: ");
        String q = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
        List<Employee> found = new ArrayList<>();
        for (Employee e : employees) {
            if (e.lastName.toLowerCase(Locale.ROOT).contains(q)) found.add(e);
        }
        if (found.isEmpty()) System.out.println("No matches.");
        else found.forEach(Main::printEmployeeVerbose);
    }
    private static void listAllInteractive() {
        if (employees.isEmpty()) {
            System.out.println("No employees.");
            return;
        }
        System.out.print("Filter? (A=age range, I=initial letter, N=none): ");
        String f = scanner.nextLine().trim().toUpperCase(Locale.ROOT);
        List<Employee> list = new ArrayList<>(employees);
        if (f.equals("A")) {
            System.out.print("Min age (inclusive): ");
            int min = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Max age (inclusive): ");
            int max = Integer.parseInt(scanner.nextLine().trim());
            list.removeIf(e -> {
                int age = e.getAge();
                return age < min || age > max;
            });
        } else if (f.equals("I")) {
            System.out.print("Initial letter: ");
            String s = scanner.nextLine().trim();
            if (!s.isEmpty()) {
                char c = Character.toLowerCase(s.charAt(0));
                list.removeIf(e -> Character.toLowerCase(e.lastName.charAt(0)) != c);
            }
        }
        list.forEach(Main::printEmployeeVerbose);
    }
    private static void saveEmployeesInteractive() {
        System.out.print("Enter path to save employees CSV: ");
        Path p = Paths.get(scanner.nextLine().trim());
        try {
            saveEmployees(p);
            System.out.println("Saved employees to " + p.toAbsolutePath());
            employeesDirty = false;
        } catch (IOException e) {
            System.out.println("Failed to save: " + e.getMessage());
        }
    }
    private static void loadEmployeesInteractive() {
        System.out.print("Enter path to load employees CSV (this will replace current list): ");
        Path p = Paths.get(scanner.nextLine().trim());
        try {
            loadEmployees(p);
            employeesDirty = false;
            System.out.println("Loaded " + employees.size() + " employees.");
        } catch (IOException e) {
            System.out.println("Failed to load: " + e.getMessage());
        }
    }
    private static List<String> readAllLinesSafe(Path p) throws IOException {
        if (!Files.exists(p)) throw new IOException("File does not exist: " + p.toAbsolutePath());
        return Files.readAllLines(p, StandardCharsets.UTF_8);
    }
    private static void writeAllLinesSafe(Path p, List<String> lines) throws IOException {
        Path parent = p.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "tmp", ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8, StandardOpenOption.WRITE);
        try {
            Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
        }
    }
    private static int[] parseIntArray(String s) {
        if (s.trim().isEmpty()) return new int[0];
        String[] parts = s.split("[ ,;]+");
        int[] res = new int[parts.length];
        for (int i = 0; i < parts.length; i++) res[i] = Integer.parseInt(parts[i]);
        return res;
    }
    private static String joinInts(int[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(arr[i]);
        }
        return sb.toString();
    }
    private static int[] filterEven(int[] arr) {
        return Arrays.stream(arr).filter(x -> x % 2 == 0).toArray();
    }
    private static int[] filterOdd(int[] arr) {
        return Arrays.stream(arr).filter(x -> x % 2 != 0).toArray();
    }
    private static int[] reverse(int[] arr) {
        int[] r = new int[arr.length];
        for (int i = 0; i < arr.length; i++) r[i] = arr[arr.length - 1 - i];
        return r;
    }
    private static Path makeCensoredPath(Path src) {
        Path p = src.toAbsolutePath();
        String name = p.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String newName = (dot == -1) ? (name + "_censored") : (name.substring(0, dot) + "_censored" + name.substring(dot));
        return p.getParent() != null ? p.getParent().resolve(newName) : Paths.get(newName);
    }
    private static String repeat(char c, int times) {
        char[] arr = new char[times];
        Arrays.fill(arr, c);
        return new String(arr);
    }
    private static void saveEmployees(Path p) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("id,firstName,lastName,birthDate,position,salary");
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        for (Employee e : employees) {
            String line = String.join(",",
                    escapeCsv(e.id),
                    escapeCsv(e.firstName),
                    escapeCsv(e.lastName),
                    e.birthDate.format(fmt),
                    escapeCsv(e.position),
                    String.valueOf(e.salary)
            );
            lines.add(line);
        }
        writeAllLinesSafe(p, lines);
    }
    private static void loadEmployees(Path p) throws IOException {
        List<String> lines = readAllLinesSafe(p);
        employees.clear();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        for (int i = 0; i < lines.size(); i++) {
            if (i == 0 && lines.get(0).toLowerCase(Locale.ROOT).startsWith("id,")) continue; // skip header if present
            String line = lines.get(i);
            String[] parts = splitCsv(line);
            if (parts.length < 6) {
                System.out.println("Skipping malformed employee line " + (i + 1));
                continue;
            }
            try {
                String id = parts[0];
                String fn = parts[1];
                String ln = parts[2];
                LocalDate bd = LocalDate.parse(parts[3], fmt);
                String pos = parts[4];
                double sal = Double.parseDouble(parts[5]);
                employees.add(new Employee(id, fn, ln, bd, pos, sal));
            } catch (DateTimeParseException | NumberFormatException ex) {
                System.out.println("Skipping invalid data on line " + (i + 1) + ": " + ex.getMessage());
            }
        }
    }
    private static String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }
    private static String[] splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else cur.append(ch);
            } else {
                if (ch == ',') {
                    out.add(cur.toString());
                    cur.setLength(0);
                } else if (ch == '"') {
                    inQuotes = true;
                } else cur.append(ch);
            }
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }
    private static LocalDate promptForDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = scanner.nextLine().trim();
            try {
                return LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use YYYY-MM-DD.");
            }
        }
    }
    private static LocalDate promptForDateNullable(String prompt) {
        System.out.print(prompt);
        String s = scanner.nextLine().trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Keeping existing value.");
            return null;
        }
    }
    private static double promptForDouble(double min) {
        while (true) {
            String s = scanner.nextLine().trim();
            try {
                double v = Double.parseDouble(s);
                if (v < min) {
                    System.out.print("Value must be >= " + min + ". Try again: ");
                    continue;
                }
                return v;
            } catch (NumberFormatException e) {
                System.out.print("Invalid number. Try again: ");
            }
        }
    }
    private static void printEmployeeVerbose(Employee e) {
        System.out.println("id=" + e.id + ", " + e.firstName + " " + e.lastName + ", age=" + e.getAge() + ", position=" + e.position + ", salary=" + e.salary);
    }
    private static class Employee {
        String id;
        String firstName;
        String lastName;
        LocalDate birthDate;
        String position;
        double salary;
        Employee(String id, String firstName, String lastName, LocalDate birthDate, String position, double salary) {
            this.id = id;
            this.firstName = firstName;
            this.lastName = lastName;
            this.birthDate = birthDate;
            this.position = position;
            this.salary = salary;
        }
        int getAge() {
            return Period.between(birthDate, LocalDate.now()).getYears();
        }
    }
}