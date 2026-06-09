import java.util.*;

public class EmployeeScheduler {

    // Constants
    static final String[] DAYS   = {
        "Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"
    };
    static final String[] SHIFTS = {"Morning","Afternoon","Evening"};
    static final int MAX_DAYS_PER_WEEK       = 5;
    static final int MIN_EMPLOYEES_PER_SHIFT = 2;

    // Employee class

    static class Employee {
        String            name;
        List<String>      preferences;    // Bonus: ranked (index 0 = top choice)
        Set<String>       daysWorked  = new HashSet<>();
        Map<String,String> schedule   = new LinkedHashMap<>();

        Employee(String name, List<String> preferences) {
            this.name        = name;
            this.preferences = preferences;
        }

        boolean canWork() {
            return daysWorked.size() < MAX_DAYS_PER_WEEK;
        }

        /** Lower index = higher preference; absent shift = lowest priority */
        int preferenceRank(String shift) {
            int idx = preferences.indexOf(shift);
            return (idx < 0) ? SHIFTS.length : idx;
        }
    }

    // Build empty schedule structure
  
    static Map<String, Map<String, List<String>>> buildEmptySchedule() {
        Map<String, Map<String, List<String>>> sched = new LinkedHashMap<>();
        for (String day : DAYS) {
            Map<String, List<String>> dayMap = new LinkedHashMap<>();
            for (String shift : SHIFTS) {
                dayMap.put(shift, new ArrayList<>());
            }
            sched.put(day, dayMap);
        }
        return sched;
    }

    // Core scheduling (shift-first pass)
   
    static void buildSchedule(List<Employee> employees,
                               Map<String, Map<String, List<String>>> schedule,
                               Random rng) {
        for (String day : DAYS) {
            for (String shift : SHIFTS) {
                List<String> slot = schedule.get(day).get(shift);

                // Preferred candidates for this shift
                List<Employee> preferred = new ArrayList<>();
                List<Employee> secondary = new ArrayList<>();

                for (Employee emp : employees) {
                    if (!emp.canWork() || emp.daysWorked.contains(day)) continue;
                    if (emp.preferenceRank(shift) == 0) {
                        preferred.add(emp);
                    } else {
                        secondary.add(emp);
                    }
                }

                // Shuffle each group for fairness; sort secondary by rank
                Collections.shuffle(preferred, rng);
                secondary.sort(Comparator.comparingInt(e -> e.preferenceRank(shift)));

                List<Employee> candidates = new ArrayList<>(preferred);
                candidates.addAll(secondary);

                // Assign up to MIN_EMPLOYEES_PER_SHIFT
                for (Employee emp : candidates) {
                    if (slot.size() >= MIN_EMPLOYEES_PER_SHIFT) break;
                    if (emp.daysWorked.contains(day) || !emp.canWork()) continue;

                    slot.add(emp.name);
                    emp.daysWorked.add(day);
                    emp.schedule.put(day, shift);
                }

                // ── Gap fill: random eligible employee
                while (slot.size() < MIN_EMPLOYEES_PER_SHIFT) {
                    List<Employee> leftovers = new ArrayList<>();
                    for (Employee emp : employees) {
                        if (emp.canWork() && !emp.daysWorked.contains(day)) {
                            leftovers.add(emp);
                        }
                    }
                    if (leftovers.isEmpty()) {
                        System.out.printf("  [WARNING] Understaffed: %s on %s (%d/%d)%n",
                            shift, day, slot.size(), MIN_EMPLOYEES_PER_SHIFT);
                        break;
                    }
                    Employee emp = leftovers.get(rng.nextInt(leftovers.size()));
                    slot.add(emp.name);
                    emp.daysWorked.add(day);
                    emp.schedule.put(day, shift);
                }
            }
        }
    }

    // Conflict resolution: remove duplicate day assignments
  
    static void resolveConflicts(List<Employee> employees,
                                 Map<String, Map<String, List<String>>> schedule) {
        for (Employee emp : employees) {
            Set<String> seen = new HashSet<>();
            Iterator<Map.Entry<String,String>> it = emp.schedule.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String,String> entry = it.next();
                String day   = entry.getKey();
                String shift = entry.getValue();
                if (seen.contains(day)) {
                    System.out.printf("  [CONFLICT RESOLVED] %s: duplicate on %s removed.%n",
                        emp.name, day);
                    schedule.get(day).get(shift).remove(emp.name);
                    emp.daysWorked.remove(day);
                    it.remove();
                } else {
                    seen.add(day);
                }
            }
        }
    }

    // Output

    static void printSchedule(Map<String, Map<String, List<String>>> schedule) {
        String sep = "=".repeat(65);
        System.out.println("\n" + sep);
        System.out.println("         WEEKLY EMPLOYEE SCHEDULE");
        System.out.println(sep);
        for (String day : DAYS) {
            System.out.printf("%n  %s%n", day.toUpperCase());
            System.out.println("  " + "-".repeat(45));
            for (String shift : SHIFTS) {
                List<String> workers = schedule.get(day).get(shift);
                String names  = workers.isEmpty() ? "(unassigned)" : String.join(", ", workers);
                String count  = String.format("(%d staff)", workers.size());
                System.out.printf("    %-12s %-12s %s%n", shift, count, names);
            }
        }
        System.out.println("\n" + sep + "\n");
    }

    static void printEmployeeSummary(List<Employee> employees) {
        System.out.println("EMPLOYEE SUMMARY");
        System.out.println("-".repeat(60));
        for (Employee emp : employees) {
            String prefs = String.join(" > ", emp.preferences);
            System.out.printf("  %-20s %d days  |  Prefs: %s%n",
                emp.name, emp.daysWorked.size(), prefs);
            for (String day : DAYS) {
                if (emp.schedule.containsKey(day)) {
                    String shift = emp.schedule.get(day);
                    int rank     = emp.preferenceRank(shift);
                    String note  = (rank < SHIFTS.length)
                                   ? String.format("  [pref #%d]", rank + 1) : "";
                    System.out.printf("    %-12s -> %s%s%n", day, shift, note);
                }
            }
        }
        System.out.println();
    }


    // Main

    public static void main(String[] args) {
        Random rng = new Random(42);

        List<Employee> employees = new ArrayList<>(Arrays.asList(
            new Employee("Alice",  Arrays.asList("Morning",   "Afternoon", "Evening")),
            new Employee("Bob",    Arrays.asList("Evening",   "Morning",   "Afternoon")),
            new Employee("Carol",  Arrays.asList("Afternoon", "Morning",   "Evening")),
            new Employee("David",  Arrays.asList("Morning",   "Evening",   "Afternoon")),
            new Employee("Eve",    Arrays.asList("Evening",   "Afternoon", "Morning")),
            new Employee("Frank",  Arrays.asList("Afternoon", "Evening",   "Morning")),
            new Employee("Grace",  Arrays.asList("Morning",   "Afternoon", "Evening")),
            new Employee("Hank",   Arrays.asList("Evening",   "Morning",   "Afternoon")),
            new Employee("Iris",   Arrays.asList("Afternoon", "Evening",   "Morning")),
            new Employee("Jack",   Arrays.asList("Morning",   "Afternoon", "Evening")),
            new Employee("Karen",  Arrays.asList("Morning",   "Evening",   "Afternoon")),
            new Employee("Leo",    Arrays.asList("Evening",   "Afternoon", "Morning")),
            new Employee("Maya",   Arrays.asList("Afternoon", "Morning",   "Evening")),
            new Employee("Nate",   Arrays.asList("Morning",   "Afternoon", "Evening"))
        ));

        Map<String, Map<String, List<String>>> schedule = buildEmptySchedule();

        System.out.println("Building schedule...");
        buildSchedule(employees, schedule, rng);
        resolveConflicts(employees, schedule);

        printSchedule(schedule);
        printEmployeeSummary(employees);
    }
}
