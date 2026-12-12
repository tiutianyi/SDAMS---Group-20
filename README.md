# Self Defence Academy Management System (Java Swing)

**IronShield Self Defence Academy** - the academy name and logo (a strong man with a shield on his chest) are set in
`src/academy/common/Brand.java` (change them there to rebrand every window).

Desktop app built with Java Swing. No extra libraries or database needed: data is saved as
text files in the `data` folder, which is created with sample data the first time you run it.

## How to run

**Eclipse:** File > Import > General > *Existing Projects into Workspace* > choose this folder >
Finish. Then open `src/academy/Main.java` and click **Run**.

**IntelliJ / NetBeans / VS Code:** open the folder as a Java project, mark `src` as the source folder,
and run `academy.Main`.

Needs Java 11 or newer.

## Login

The program starts with a login screen. The role is worked out from the username, and each user
only sees the window of their own role.

| Role | Username | Initial password |
|---|---|---|
| Manager | `manager` | `Manager@123` |
| Administrator | username (e.g. `jordan.lee`) or ID (e.g. `ADM001`) | `Admin@123` |
| Instructor | instructor ID (e.g. `I001`) | `Instructor@123` |
| Student | student ID (e.g. `S001`) | `Student@123` |
| Attendance Officer | `O001` | `Officer@123` |
| Facilities Officer | `F001` | `Facility@123` |

- New users added by the Manager, Administrator or Attendance Officer can log in straight away with their role's initial password.
- Users are asked to change the initial password after logging in (**Change Password** on the login screen).
  New passwords need at least 8 characters with a letter and a number.
- Changed passwords are saved only as salted PBKDF2 hashes in `data/accounts.txt`.
- After 5 wrong passwords the account is locked for 60 seconds. Deleted users can no longer log in.
- The Manager can reset an administrator's password (Manage Administrators > Reset Password).

## My Profile

Every role has **Profile** in the sidebar (or click your picture in the top-right corner):
upload or remove a profile picture (JPG / PNG / GIF / BMP, max 5 MB, cropped to a square),
see your account details and change your password. Pictures are saved in `data/profile_pictures/`.

## Folders (one package per role)

```text
src/academy/
├── Main.java            start here: loads data and shows the login screen
├── login/               login screen, passwords and role-based access
├── admin/               Role 2 - Administrator
├── common/              shared design: colours, buttons, tables, window layout
├── model/               Student, ClassInfo, AttendanceRecord, Booking, Payment, Rating ...
├── data/                DataStore (load/save .txt files) and sample data
├── manager/             Role 1 - Manager
├── facilities/          Role 5 - Facilities Officer
├── attendance/          Role 6 - Attendance Officer
├── student/             Role 3 - Student
└── instructor/          Role 4 - Instructor
```

### Role 1 - Manager (`academy.manager`)
| Page | Functions |
|---|---|
| Overview | Summary cards and administrator list |
| Manage Administrators | Add, view, search, update and delete |
| Staff Report | View, search, filter by role and name |
| Revenue Report | Monthly and yearly revenue, registrations and trend chart |

### Role 2 - Administrator (`academy.admin`)
| Page | Functions |
|---|---|
| Overview | Dashboard totals for staff, students, classes and revenue; recent payments |
| Manage Staff | Add, view, search, update and delete instructors, facilities officers and attendance officers |
| Manage Students | Add, view, search, update and delete students |
| Payment Records | View and search payment records, filter by student, and see the filtered total |

Deleting a student also removes their linked bookings, attendance, payments, ratings and class enrolments.
An instructor with linked classes or ratings cannot be deleted until those records are reassigned or removed.

### Object-oriented design
- `AdministratorFrame` inherits the shared window layout from `AppFrame`.
- Role screens implement the `Page` interface; `AppFrame` uses the common interface to display and refresh different page objects.
- Student, instructor, staff and payment data are represented by model classes with private fields and public accessors.

### Role 3 - Student (`academy.student`)
| Page | Functions |
|---|---|
| Overview | Upcoming classes, totals, recent payments |
| Book Classes | Book, View, Search, Reschedule, Cancel |
| Manage Payment | Add, Search, View (receipt) |
| Instructor Rating | Add, View |

### Role 4 - Instructor (`academy.instructor`)
| Page | Functions |
|---|---|
| Overview | Summary cards, my classes, total students, upcoming sessions, average rating |
| Manage Class Schedule | View recurring class schedules in Calendar / List view, Search classes, Filter by style and status, Add, View, Edit and Delete classes, manage individual session cancellations |
| Issue Facility Problem | Report facility problems, View and Search submitted reports, Edit report details |
| View Instructor Rating | View, Search |

### Role 5 - Facilities Officer ('academy.facilities')
| Page | Functions |
|---|---|
| Overview | Equipment Items, totals, facility problems, recent equipment |
| Equipment Inventory | Add, view, search, update, delete |
| Facility Problems | View, search, update |
| Equipment Stock Report | View, search |

### Role 6 - Attendance Officer (`academy.attendance`)
| Page | Functions |
|---|---|
| Overview | Summary cards, class list, recent attendance |
| Manage Students | **Add student** (auto ID, enrol in classes), View, Search |
| Manage Attendance | Add, View, Search, Update - Present / Absent / Late |
| Attendance Records | View, Search, Filter by Student / Class / Instructor / Discipline / Date |
| Attendance Report | View, Search, Total Classes Attended / Absent / Late, Filter by Student / Class, Print |

## Adding another role
Create a new package, make a class that `extends AppFrame` and add your pages with `addPage(...)`.
Then add the role to `login/Role.java` (with its initial password), to `AuthService.findUser(...)`
and to `LoginFrame.openRoleWindow(...)`.

## Reset the data
Close the program and delete every `.txt` file in the `data` folder **except `equipment.txt`**
(and the `receipts` and `profile_pictures` folders). Sample data is created again on the next run.
Deleting `accounts.txt` resets every password back to the initial password.