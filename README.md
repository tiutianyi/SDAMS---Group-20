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
- Forgotten passwords: the Manager resets administrators (Manage Administrators > Reset Password), and the
  Administrator resets students and staff (Manage Students / Manage Staff > Reset Password).
- When someone is added, the screen shows their login username and first password.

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
| Manage Administrators | Add, view, search, update, delete, reset password |
| Staff Report | View, search, filter by role and name |
| Revenue Report | Monthly and yearly revenue (real payments, after refunds), registrations and trend chart |

### Role 2 - Administrator (`academy.admin`)
| Page | Functions |
|---|---|
| Overview | People in each role, classes, payments this month and in total, recent payments with status |
| Manage Staff | Add, view, search, filter by role, update, delete and reset password for instructors and officers |
| Manage Students | Add, view, search, update, delete and reset password |
| Payment Records | Search, filter by student and status (Paid / Refunded / Refund / No Refund), view details and receipt pictures |

Deleting a student removes their login, bookings, attendance, ratings and enrolments, but **keeps their payment
records** so revenue stays correct (shown as "NAME (deleted)"). Their ID is never given to a new student.
An instructor with linked classes or ratings cannot be deleted until those records are reassigned or removed.

### Role 3 - Student (`academy.student`)
| Page | Functions |
|---|---|
| Overview | Upcoming classes, totals, recent payments |
| Book Classes | Search and filter sessions, pay and book (pay per session, receipt upload). **My Bookings** tab: view, reschedule / change class (same or lower price), cancel (non-refundable) |
| Manage Payment | Search and filter payments and refunds, view receipts |
| Instructor Rating | Rate instructors of classes you attended (once per session), view ratings |
| Monthly Statistics | Classes attended, late, absent, attendance rate and amount spent per month, with a chart |

If an instructor cancels a session, the students who booked it are refunded automatically.

### Role 4 - Instructor (`academy.instructor`)
| Page | Functions |
|---|---|
| Overview | Summary cards, today's classes, upcoming classes (next 30 days), latest ratings |
| Manage Class Schedule | Calendar / List view, search and filter, add, view, edit and delete classes (dropdowns for time, duration, style and venue), cancel / restore single sessions with a reason (students refunded), see **who booked** each session and their attendance |
| Issue Facility Problem | Report problems, view and search reports, edit while still Pending, archive |
| View Ratings | Search, filter by class, period and stars, rating breakdown |

### Role 5 - Facilities Officer (`academy.facilities`)
| Page | Functions |
|---|---|
| Overview | Equipment, low stock, damaged, pending / in-progress problems, "Needs Attention" list |
| Equipment Inventory | Add, view, search, update, delete (low stock and damaged items highlighted) |
| Facility Problems | View, search, filter by status and report type, update status |
| Equipment Stock Reports | View, search, filter by category / condition / location / low stock, summary by category, print, export CSV |

### Role 6 - Attendance Officer (`academy.attendance`)
| Page | Functions |
|---|---|
| Overview | Summary cards, today's classes, sessions still missing attendance, class list, recent attendance |
| Manage Students | **Add student** (auto ID, enrol in classes), update, view, search |
| Manage Attendance | Add, view, search, update - Present / Absent / Late. Only students who **booked** that session are listed |
| Attendance Records | View, search, filter by student / class / instructor / discipline / date / status |
| Attendance Report | View, search, filter by student / class / month, totals, below-75% warning, print, export CSV |

### Object-oriented design
- Every role window (`ManagerFrame`, `AdministratorFrame`, `StudentFrame` ...) inherits the shared layout from `AppFrame`.
- Role screens implement the `Page` interface; `AppFrame` uses the common interface to display and refresh different page objects.
- Student, instructor, staff and payment data are represented by model classes with private fields and public accessors.

## Adding another role
Create a new package, make a class that `extends AppFrame` and add your pages with `addPage(...)`.
Then add the role to `login/Role.java` (with its initial password), to `AuthService.findUser(...)`
and to `LoginFrame.openRoleWindow(...)`.

## Reset the data
Close the program and delete every `.txt` file in the `data` folder **except `equipment.txt`**
(and the `receipts` and `profile_pictures` folders). Sample data (including sample facility problems)
is created again on the next run.
Deleting `accounts.txt` resets every password back to the initial password.