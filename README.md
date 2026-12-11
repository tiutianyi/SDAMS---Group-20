# Self Defence Academy Management System (Java Swing)

Desktop app built with Java Swing. No extra libraries or database needed: data is saved as
text files in the `data` folder, which is created with sample data the first time you run it.

## How to run

**Eclipse:** File > Import > General > *Existing Projects into Workspace* > choose this folder >
Finish. Then open `src/academy/Main.java` and click **Run**.

**IntelliJ / NetBeans / VS Code:** open the folder as a Java project, mark `src` as the source folder,
and run `academy.Main`.

Needs Java 11 or newer.

## Folders (one package per role)

```
src/academy/
├── Main.java            role selection window (start here)
├── common/              shared design: colours, buttons, tables, window layout
├── model/               Student, ClassInfo, AttendanceRecord, Booking, Payment, Rating ...
├── data/                DataStore (load/save .txt files) and sample data
├── attendance/          Role 6 - Attendance Officer
└── student/             Role 3 - Student
```

### Role 6 - Attendance Officer (`academy.attendance`)
| Page | Functions |
|---|---|
| Overview | Summary cards, class list, recent attendance |
| Manage Students | **Add student** (auto ID, enrol in classes), View, Search |
| Manage Attendance | Add, View, Search, Update - Present / Absent / Late |
| Attendance Records | View, Search, Filter by Student / Class / Instructor / Discipline / Date |
| Attendance Report | View, Search, Total Classes Attended / Absent / Late, Filter by Student / Class, Print |

### Role 3 - Student (`academy.student`)
| Page | Functions |
|---|---|
| Overview | Upcoming classes, totals, recent payments |
| Book Classes | Book, View, Search, Reschedule, Cancel |
| Manage Payment | Add, Search, View (receipt) |
| Instructor Rating | Add, View |

### Role 4 - Instructor (academy.instructor)
| Page | Functions |
|---|---|
| Overview | Summary cards, my classes, total students, upcoming sessions, average rating |
| Manage Class Schedule | View recurring class schedules in Calendar / List view, Search classes, Filter by style and status, Add, View, Edit and Delete classes, manage individual session cancellations |
| Issue Facility Problem | Report facility problems, View and Search submitted reports, Edit report details |
| View instructor rating | View, Search |

### Role 5 - Facilities Officer ('academy.facilities')
| Page | Functions |
|---|---|
| Overview | Equipment Items, totals, facility problems, recent equipment |
| Equipment Inventory | Add, view, search, update, delete |
| Facility Problems | View, search, update |
| Equipment Stock Report | View, search |

## Adding another role
Create a new package (e.g. `academy.instructor`), make a class that `extends AppFrame`,
add your pages with `addPage(...)`, and add a button for it in `Main.showLauncher()`.

## Reset the data
Close the program and delete the `data` folder. Sample data is created again on the next run.
