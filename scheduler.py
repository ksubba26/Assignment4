"""
Employee Schedule Manager
MSCS-632 Assignment 4 – Python Implementation
Demonstrates: conditionals, loops, branching, data structures, random assignment
Bonus: Priority-ranked shift preferences
"""

import random

# Constants
DAYS    = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"]
SHIFTS  = ["Morning", "Afternoon", "Evening"]
MAX_DAYS_PER_WEEK       = 5
MIN_EMPLOYEES_PER_SHIFT = 2
# Employee class
class Employee:
    def __init__(self, name: str, preferences: list):
        self.name        = name
        self.preferences = preferences   # Bonus: ranked shift preferences
        self.days_worked: set  = set()
        self.schedule:    dict = {}      # day -> shift

    def can_work(self) -> bool:
        return len(self.days_worked) < MAX_DAYS_PER_WEEK

    def preference_rank(self, shift: str) -> int:
        try:
            return self.preferences.index(shift)
        except ValueError:
            return len(SHIFTS)

def build_empty_schedule() -> dict:
    return {day: {shift: [] for shift in SHIFTS} for day in DAYS}
# Scheduling
def build_schedule(employees: list, schedule: dict) -> None:
    """
    Main scheduling algorithm.
    - Iterates over every (day, shift) slot.
    - Fills to MIN_EMPLOYEES_PER_SHIFT using preference-ranked assignment.
    - Employees who prefer that shift are tried first (Bonus).
    - Falls back to any available employee respecting the 5-day limit.
    - Conflict resolution: if a preferred shift is full on day D, the employee
      is offered their next-best shift on the same day, or next available day.
    """
    # Pre-sort employees per shift by preference rank (lower = prefers more)
    # This is used during the fill phase.
    for day in DAYS:
        for shift in SHIFTS:
            # Collect employees who prefer this shift (Bonus: ranked order)
            preferred = sorted(
                [e for e in employees if e.can_work() and day not in e.days_worked
                 and e.preference_rank(shift) == 0],
                key=lambda e: random.random()   # random tie-break within same rank
            )
            # Also collect second/third preference employees as fallback
            secondary = sorted(
                [e for e in employees if e.can_work() and day not in e.days_worked
                 and e.preference_rank(shift) > 0],
                key=lambda e: (e.preference_rank(shift), random.random())
            )

            candidates = preferred + secondary

            assigned_count = len(schedule[day][shift])
            for emp in candidates:
                if assigned_count >= MIN_EMPLOYEES_PER_SHIFT:
                    break
                if day in emp.days_worked:
                    continue
                if not emp.can_work():
                    continue

                #If employee is already assigned to a different shift today,
                if day in emp.days_worked:
                    #Conflict-preferred shift is occupied, try next available day
                    _resolve_conflict(emp, shift, day, schedule, employees)
                    continue

                # Assign
                schedule[day][shift].append(emp.name)
                emp.days_worked.add(day)
                emp.schedule[day] = shift
                assigned_count += 1

            # Final gap fill with any available employee
            while len(schedule[day][shift]) < MIN_EMPLOYEES_PER_SHIFT:
                leftovers = [
                    e for e in employees
                    if e.can_work() and day not in e.days_worked
                ]
                if not leftovers:
                    print(f"  [WARNING] Understaffed: {shift} on {day} "
                          f"({len(schedule[day][shift])}/{MIN_EMPLOYEES_PER_SHIFT})")
                    break
                emp = random.choice(leftovers)
                schedule[day][shift].append(emp.name)
                emp.days_worked.add(day)
                emp.schedule[day] = shift

def _resolve_conflict(emp: "Employee", needed_shift: str, conflict_day: str,
                      schedule: dict, all_employees: list) -> None:
    """
    Called when an employee cannot be assigned to their preferred shift on
    conflict_day because they already have a shift that day.
    Attempt to place them on the needed_shift on the next available day.
    """
    day_index = DAYS.index(conflict_day)
    for future_day in DAYS[day_index + 1:]:
        if future_day not in emp.days_worked and emp.can_work():
            schedule[future_day][needed_shift].append(emp.name)
            emp.days_worked.add(future_day)
            emp.schedule[future_day] = needed_shift
            return   #resolved

#Safety check: no employee on two shifts/day

def resolve_conflicts(employees: list, schedule: dict) -> None:
    for emp in employees:
        seen = set()
        for day in list(emp.schedule.keys()):
            if day in seen:
                shift = emp.schedule.pop(day)
                emp.days_worked.discard(day)
                if emp.name in schedule[day][shift]:
                    schedule[day][shift].remove(emp.name)
                print(f"  [CONFLICT RESOLVED] Removed duplicate for {emp.name} on {day}.")
            else:
                seen.add(day)

# Output

def print_schedule(schedule: dict) -> None:
    sep = "=" * 65
    print(f"\n{sep}")
    print("         WEEKLY EMPLOYEE SCHEDULE")
    print(sep)
    for day in DAYS:
        print(f"\n  {day.upper()}")
        print("  " + "-" * 45)
        for shift in SHIFTS:
            workers = schedule[day][shift]
            names   = ", ".join(workers) if workers else "(unassigned)"
            count   = f"({len(workers)} staff)"
            print(f"    {shift:<12} {count:<12} {names}")
    print(f"\n{sep}\n")

def print_employee_summary(employees: list) -> None:
    print("EMPLOYEE SUMMARY")
    print("-" * 55)
    for emp in employees:
        prefs = " > ".join(emp.preferences)
        print(f"  {emp.name:<20} {len(emp.days_worked)} days  |  Prefs: {prefs}")
        for day in DAYS:
            if day in emp.schedule:
                rank = emp.preference_rank(emp.schedule[day])
                pref_note = f"  [pref #{rank+1}]" if rank < len(SHIFTS) else ""
                print(f"    {day:<12} -> {emp.schedule[day]}{pref_note}")
    print()

# Main

def main():
    random.seed(42)

    employees = [
        Employee("Alice",   ["Morning",   "Afternoon", "Evening"]),
        Employee("Bob",     ["Evening",   "Morning",   "Afternoon"]),
        Employee("Carol",   ["Afternoon", "Morning",   "Evening"]),
        Employee("David",   ["Morning",   "Evening",   "Afternoon"]),
        Employee("Eve",     ["Evening",   "Afternoon", "Morning"]),
        Employee("Frank",   ["Afternoon", "Evening",   "Morning"]),
        Employee("Grace",   ["Morning",   "Afternoon", "Evening"]),
        Employee("Hank",    ["Evening",   "Morning",   "Afternoon"]),
        Employee("Iris",    ["Afternoon", "Evening",   "Morning"]),
        Employee("Jack",    ["Morning",   "Afternoon", "Evening"]),
        Employee("Karen",   ["Morning",   "Evening",   "Afternoon"]),
        Employee("Leo",     ["Evening",   "Afternoon", "Morning"]),
        Employee("Maya",    ["Afternoon", "Morning",   "Evening"]),
        Employee("Nate",    ["Morning",   "Afternoon", "Evening"]),
    ]

    schedule = build_empty_schedule()

    print("Building schedule...")
    build_schedule(employees, schedule)
    resolve_conflicts(employees, schedule)

    print_schedule(schedule)
    print_employee_summary(employees)

if __name__ == "__main__":
    main()
