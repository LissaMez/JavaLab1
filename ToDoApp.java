import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.io.*;

public class ToDoApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final String SAVE_FILE = "tasks.csv";

    private final List<Task> tasks = new ArrayList<>();
    private int nextId = 1;

    public static void main(String[] args) {
        ToDoApp app = new ToDoApp();
        app.loadFromFile();
        app.run();
    }

    private void run() {
        while (true) {
            printMenu();
            String choice = prompt("Выберите пункт меню");
            switch (choice) {
                case "1": createTask(); break;
                case "2": editTask(); break;
                case "3": deleteTask(); break;
                case "4": listTasks(false); break;
                case "5": listTasks(true); break;
                case "6": changePriority(); break;
                case "7": searchTasks(); break;
                case "8": saveToFile(); break;
                case "9": loadFromFile(); break;
                case "0":
                    System.out.println("Выход. Сохранить перед выходом? (y/n)");
                    String ans = scanner.nextLine().trim().toLowerCase();
                    if (ans.equals("y") || ans.equals("yes") || ans.equals("д")) {
                        saveToFile();
                    }
                    return;
                default:
                    System.out.println("Неверный пункт меню. Попробуйте снова.");
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("===== ToDo List =====");
        System.out.println("1. Создать задачу");
        System.out.println("2. Редактировать задачу");
        System.out.println("3. Удалить задачу");
        System.out.println("4. Показать все задачи (по id)");
        System.out.println("5. Показать все задачи (сортировать по дате)");
        System.out.println("6. Поменять приоритет задачи");
        System.out.println("7. Поиск задач (по атрибутам)");
        System.out.println("8. Сохранить в файл (tasks.csv)");
        System.out.println("9. Загрузить из файла (tasks.csv)");
        System.out.println("0. Выход");
    }

    private void createTask() {
        System.out.println("--- Создание задачи ---");
        String title = prompt("Заголовок");
        String desc = prompt("Описание или Enter");
        LocalDate due = promptForDate("Срок выполнения (YYYY-MM-DD) или Enter");
        Priority pr = promptForPriority("Приоритет (LOW, MEDIUM, HIGH)", Priority.MEDIUM);
        Status st = promptForStatus("Статус (TODO, IN_PROGRESS, DONE)", Status.TODO);

        Task t = new Task(nextId++, title, desc, due, pr, st);
        tasks.add(t);
        System.out.println("Задача создана: " + t.getId() + " - " + t.getTitle());
    }

    private void editTask() {
        System.out.println("--- Редактирование задачи ---");
        int id = promptForInt("Введите id задачи");
        Task t = findById(id);
        if (t == null) {
            System.out.println("Задача с таким id не найдена");
            return;
        }
        System.out.println("Текущие данные: ");
        printTask(t);
        String newTitle = promptOptional("Новый заголовок (Enter чтобы не менять)");
        if (!newTitle.isEmpty()) t.setTitle(newTitle);
        String newDesc = promptOptional("Новое описание (Enter чтобы не менять)");
        if (!newDesc.isEmpty()) t.setDescription(newDesc);
        LocalDate newDue = promptForDateOptional("Новый срок (YYYY-MM-DD) или Enter чтобы не менять/удалить");
        if (newDue != null) t.setDueDate(newDue);
        else {
            String clr = promptOptional("Если хотите удалить срок введите 'clear', иначе Enter");
            if (clr.equalsIgnoreCase("clear")) t.setDueDate(null);
        }
        String prStr = promptOptional("Новый приоритет (LOW, MEDIUM, HIGH) или Enter");
        if (!prStr.isEmpty()) {
            try { t.setPriority(Priority.valueOf(prStr.toUpperCase())); }
            catch (IllegalArgumentException e) { System.out.println("Неверный приоритет — пропускаем изменение"); }
        }
        String stStr = promptOptional("Новый статус (TODO, IN_PROGRESS, DONE) или Enter");
        if (!stStr.isEmpty()) {
            try { t.setStatus(Status.valueOf(stStr.toUpperCase())); }
            catch (IllegalArgumentException e) { System.out.println("Неверный статус — пропускаем изменение"); }
        }
        System.out.println("Задача обновлена");
    }

    private void deleteTask() {
        System.out.println("--- Удаление задачи ---");
        int id = promptForInt("Введите id задачи для удаления");
        Task t = findById(id);
        if (t == null) { System.out.println("Не найдено"); return; }
        System.out.println("Вы уверены, что хотите удалить задачу? (y/n)");
        System.out.println(" "); printTask(t);
        String confirm = scanner.nextLine().trim().toLowerCase();
        if (confirm.equals("y") || confirm.equals("yes") || confirm.equals("д")) {
            tasks.remove(t);
            System.out.println("Задача удалена");
        } else {
            System.out.println("Отмена");
        }
    }

    private void listTasks(boolean sortByDate) {
        System.out.println("--- Список задач ---");
        List<Task> copy = new ArrayList<>(tasks);
        if (sortByDate) {
            copy.sort(Comparator.comparing((Task x) -> x.getDueDate(), Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Task::getPriority).thenComparing(Task::getId));
        } else {
            copy.sort(Comparator.comparingInt(Task::getId));
        }
        if (copy.isEmpty()) { System.out.println("Задач нет."); return; }
        for (Task t : copy) printTaskCompact(t);
    }

    private void changePriority() {
        System.out.println("--- Смена приоритета ---");
        int id = promptForInt("Введите id задачи");
        Task t = findById(id);
        if (t == null) { System.out.println("Задача не найдена"); return; }
        System.out.println("Текущий приоритет: " + t.getPriority());
        Priority pr = promptForPriority("Новый приоритет (LOW, MEDIUM, HIGH)", t.getPriority());
        t.setPriority(pr);
        System.out.println("Приоритет обновлён.");
    }

    private void searchTasks() {
        System.out.println("--- Поиск задач ---");
        System.out.println("Выберите критерий:");
        System.out.println("1. По заголовку/описанию");
        System.out.println("2. По приоритету");
        System.out.println("3. По статусу");
        System.out.println("4. По диапазону дат");
        System.out.println("5. Комбинированный поиск");
        String choice = prompt("Выберите критерий");
        List<Task> result = new ArrayList<>(tasks);

        switch (choice) {
            case "1":
                String kw = prompt("Ключевое слово");
                String low = kw.toLowerCase();
                result.removeIf(t -> !(t.getTitle().toLowerCase().contains(low) || t.getDescription().toLowerCase().contains(low)));
                break;
            case "2":
                Priority p = promptForPriority("Приоритет (LOW, MEDIUM, HIGH)", null);
                result.removeIf(t -> t.getPriority() != p);
                break;
            case "3":
                Status st = promptForStatus("Статус (TODO, IN_PROGRESS, DONE)", null);
                result.removeIf(t -> t.getStatus() != st);
                break;
            case "4":
                LocalDate from = promptForDate("Дата от (YYYY-MM-DD) или Enter");
                LocalDate to = promptForDate("Дата до (YYYY-MM-DD) или Enter");
                result.removeIf(t -> {
                    if (t.getDueDate() == null) return true; 
                    if (from != null && t.getDueDate().isBefore(from)) return true;
                    if (to != null && t.getDueDate().isAfter(to)) return true;
                    return false;
                });
                break;
            case "5":
                String keyword = promptOptional("Ключевое слово в заголовке/описании (Enter чтобы пропустить)");
                String prS = promptOptional("Приоритет (LOW, MEDIUM, HIGH) (Enter чтобы пропустить)");
                String stS = promptOptional("Статус (TODO, IN_PROGRESS, DONE) (Enter чтобы пропустить)");
                LocalDate fromD = promptForDateOptional("Дата от (YYYY-MM-DD) или Enter");
                LocalDate toD = promptForDateOptional("Дата до (YYYY-MM-DD) или Enter");
                result.removeIf(t -> {
                    if (!keyword.isEmpty()) {
                        String lowk = keyword.toLowerCase();
                        if (!(t.getTitle().toLowerCase().contains(lowk) || t.getDescription().toLowerCase().contains(lowk))) return true;
                    }
                    if (!prS.isEmpty()) {
                        try { if (t.getPriority() != Priority.valueOf(prS.toUpperCase())) return true; }
                        catch (IllegalArgumentException e) { return true; }
                    }
                    if (!stS.isEmpty()) {
                        try { if (t.getStatus() != Status.valueOf(stS.toUpperCase())) return true; }
                        catch (IllegalArgumentException e) { return true; }
                    }
                    if (fromD != null) {
                        if (t.getDueDate() == null || t.getDueDate().isBefore(fromD)) return true;
                    }
                    if (toD != null) {
                        if (t.getDueDate() == null || t.getDueDate().isAfter(toD)) return true;
                    }
                    return false;
                });
                break;
            default:
                System.out.println("Неверный критерий");
                return;
        }

        if (result.isEmpty()) System.out.println("Ничего не найдено");
        else for (Task t : result) printTaskCompact(t);
    }

    private void saveToFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(SAVE_FILE))) {
            pw.println("id;title;description;due;priority;status");
            for (Task t : tasks) {
                String due = (t.getDueDate() == null) ? "" : t.getDueDate().format(DATE_FMT);
                pw.printf(Locale.ROOT, "%d;%s;%s;%s;%s;%s\n",
                        t.getId(), escape(t.getTitle()), escape(t.getDescription()), due, t.getPriority(), t.getStatus());
            }
            System.out.println("Сохранено в " + SAVE_FILE + ".");
        } catch (IOException e) {
            System.out.println("Ошибка сохранения: " + e.getMessage());
        }
    }

    private void loadFromFile() {
        File f = new File(SAVE_FILE);
        if (!f.exists()) {
            System.out.println("Файл не найден");
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String header = br.readLine();
            tasks.clear();
            nextId = 1;
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = splitCsvLine(line);
                if (parts.length < 6) continue;
                int id = Integer.parseInt(parts[0]);
                String title = unescape(parts[1]);
                String desc = unescape(parts[2]);
                LocalDate due = parts[3].isEmpty() ? null : LocalDate.parse(parts[3], DATE_FMT);
                Priority pr = Priority.valueOf(parts[4]);
                Status st = Status.valueOf(parts[5]);
                tasks.add(new Task(id, title, desc, due, pr, st));
                if (id >= nextId) nextId = id + 1;
            }
            System.out.println("Загружено " + tasks.size() + " задач");
        } catch (Exception e) {
            System.out.println("Ошибка загрузки: " + e.getMessage());
        }
    }

    private static String[] splitCsvLine(String line) {
        List<String> res = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean escape = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escape) {
                cur.append(c);
                escape = false;
            } else if (c == '\\') {
                escape = true;
            } else if (c == ';') {
                res.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        res.add(cur.toString());
        return res.toArray(new String[0]);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace(";", "\\;").replace("\n", "\\n");
    }

    private static String unescape(String s) {
        if (s == null) return "";
        return s.replace("\\n", "\n").replace("\\;", ";").replace("\\\\", "\\");
    }

    private String prompt(String msg) { System.out.print(msg + ": "); return scanner.nextLine().trim(); }
    private String promptOptional(String msg) { System.out.print(msg + ": "); return scanner.nextLine().trim(); }
    private int promptForInt(String msg) {
        while (true) {
            try { return Integer.parseInt(prompt(msg)); }
            catch (NumberFormatException e) { System.out.println("Введите число"); }
        }
    }
    private LocalDate promptForDate(String msg) {
        while (true) {
            String s = promptOptional(msg);
            if (s.isEmpty()) return null;
            try { return LocalDate.parse(s, DATE_FMT); }
            catch (DateTimeParseException e) { System.out.println("Неверный формат даты"); }
        }
    }
    private LocalDate promptForDateOptional(String msg) {
        String s = promptOptional(msg);
        if (s.isEmpty()) return null;
        try { return LocalDate.parse(s, DATE_FMT); }
        catch (DateTimeParseException e) { return null; }
    }

    private Priority promptForPriority(String msg, Priority def) {
        while (true) {
            String s = promptOptional(msg);
            if (s.isEmpty() && def != null) return def;
            if (s.isEmpty() && def == null) {
                System.out.println("Нужно ввести приоритет");
                continue;
            }
            try { return Priority.valueOf(s.toUpperCase()); }
            catch (Exception e) { System.out.println("LOW, MEDIUM, HIGH"); }
        }
    }

    private Status promptForStatus(String msg, Status def) {
        while (true) {
            String s = promptOptional(msg);
            if (s.isEmpty() && def != null) return def;
            if (s.isEmpty() && def == null) {
                System.out.println("Нужно ввести статус");
                continue;
            }
            try { return Status.valueOf(s.toUpperCase()); }
            catch (Exception e) { System.out.println("TODO, IN_PROGRESS, DONE"); }
        }
    }

    private Task findById(int id) { for (Task t : tasks) if (t.getId() == id) return t; return null; }

    private void printTask(Task t) {
        System.out.println("ID: " + t.getId());
        System.out.println("Заголовок: " + t.getTitle());
        System.out.println("Описание: " + t.getDescription());
        System.out.println("Срок: " + (t.getDueDate() == null ? "(не указан)" : t.getDueDate()));
        System.out.println("Приоритет: " + t.getPriority());
        System.out.println("Статус: " + t.getStatus());
    }

    private void printTaskCompact(Task t) {
        String due = (t.getDueDate() == null) ? "----" : t.getDueDate().toString();
        System.out.printf("%3d | %-20s | %-10s | %-11s | %s\n", t.getId(), shorten(t.getTitle(), 20), t.getPriority(), due, t.getStatus());
    }

    private static String shorten(String s, int len) {
        if (s == null) return "";
        return s.length() <= len ? s : s.substring(0, len - 3) + "...";
    }

    private static class Task {
        private final int id;
        private String title;
        private String description;
        private LocalDate dueDate;
        private Priority priority;
        private Status status;

        public Task(int id, String title, String description, LocalDate dueDate, Priority priority, Status status) {
            this.id = id;
            this.title = title == null ? "" : title;
            this.description = description == null ? "" : description;
            this.dueDate = dueDate;
            this.priority = priority == null ? Priority.MEDIUM : priority;
            this.status = status == null ? Status.TODO : status;
        }

        public int getId() { return id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public Status getStatus() { return status; }
        public void setStatus(Status status) { this.status = status; }
    }

    private enum Priority { LOW, MEDIUM, HIGH }
    private enum Status { TODO, IN_PROGRESS, DONE }
}