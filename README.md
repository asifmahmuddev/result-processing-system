# Result Processing System

A desktop application written in Java 8 and JavaFX for recording course marks and processing them into results. An admin manages the teacher accounts and the course catalog, teachers add courses from the catalog with their own mark schemes and enter marks into an editable grade sheet, and every total, grade, and CGPA updates as soon as a mark is entered. Each change is saved at once to a local SQLite database.

![The grade sheet of a course, with its quizzes, mid terms, final, lab, extra marks, grades, and CGPAs](docs/screenshots/grade-sheet.png)

## Features

- **Two roles** — an admin manages teacher accounts and the course catalog; teachers manage their own courses, students, and marks.
- **First-start setup** — a new, empty database asks for the admin account before anyone can log in.
- **Course catalog** — the courses teachers choose from, each with theory, a lab, or both, and their own credits.
- **Mark schemes** — every course is marked its own way: quizzes with the best ones averaged, mid terms and a final for its theory, a lab mark for its lab, and an optional extra-marks bonus.
- **Editable grade sheet** — marks are typed straight into a table with one column for each part of the mark scheme, and the quiz average, total, grade, grade point, and CGPA follow at once.
- **Special grades** — a teacher can give I, W, S, U, or P in place of the calculated grade, and a course taken again in a later semester turns the earlier attempt into R automatically.
- **CGPA across all courses** — a student is one record shared by every course, so the CGPA counts every result from every teacher.
- **Student results** — any student, found by ID or name, with every result semester by semester, the CGPA, credits used in the CGPA, and credits earned.
- **Course statistics and CSV export** — the average, highest, and lowest totals and a grade chart for a course, and its grade sheet saved as a CSV file.
- **Profiles** — name, date of birth, gender, and an optional email address and phone number, which everyone can change, along with their password and security question.
- **Password hashing** — passwords and security answers are stored only as salted PBKDF2 hashes.
- **Automatic saving** — every change is saved in a database transaction the moment it is made, so there is no Save command.
- **Robust input handling** — invalid IDs, names, dates, email addresses, phone numbers, passwords, credits, mark schemes, and marks are rejected with a message that says what is allowed.

## Grading Rules

A course has **theory**, a **lab**, or both, each with its own credits, and the course's credit is the two added together. Its **mark scheme** gives each part of the marks a maximum:

- **Quizzes** — for any course, with theory, a lab, or both. There are 0 to 10 quizzes, named Quiz I, Quiz II, and so on, each out of the same maximum, and the **quiz mark** is the average of the best ones: the best 1, the best 2, and so on up to all of them.
- **Mid terms and final** — for a course with theory, which needs a maximum above 0 for at least one of them. A mid term or the final with a maximum of 0 is left out.
- **Lab** — one mark for a course with a lab. A lab-only course is marked by its lab alone, or by its lab and quizzes.
- **Extra** — an optional bonus with its own maximum.

The maximums of the quiz mark, the mid terms, the final, and the lab add up to exactly 100, and the total never goes above 100. A grade is calculated once every quiz and every part except Extra has a mark, and the total is used exactly as calculated, so 89.99 is an A-.

For example, with the best 2 of 3 quizzes out of 10 counted, quiz marks of 6, 9, and 8 give a quiz mark of 8.5; with 15 of 20 and 17.5 of 20 in the mid terms and 41 of 50 in the final, the total is 82, a B.

| Total          | Grade | Grade point | Description |
|----------------|-------|-------------|-------------|
| 97 to 100      | A+    | 4.00        | Excellent   |
| 90 to below 97 | A     | 4.00        | Excellent   |
| 87 to below 90 | A-    | 3.70        | Very Good   |
| 83 to below 87 | B+    | 3.30        | Good        |
| 80 to below 83 | B     | 3.00        | Good        |
| 77 to below 80 | B-    | 2.70        | Good        |
| 73 to below 77 | C+    | 2.30        | Fair        |
| 70 to below 73 | C     | 2.00        | Fair        |
| 67 to below 70 | C-    | 1.70        | Fair        |
| 63 to below 67 | D+    | 1.30        | Passing     |
| 60 to below 63 | D     | 1.00        | Passing     |
| Below 60       | F     | 0.00        | Fail        |

The other grades are given by the teacher, except R, which the application gives by itself:

| Grade | Description    | Given by        | Grade point | Used in the CGPA | Credit toward graduation |
|-------|----------------|-----------------|-------------|------------------|--------------------------|
| A+–D  | See above      | The total       | 4.00–1.00   | Yes              | Yes                      |
| F     | Fail           | The total       | 0.00        | Yes              | No                       |
| U     | Unsatisfactory | Teacher         | 0.00        | Yes              | No                       |
| I     | Incomplete     | Teacher         | —           | No               | No                       |
| W     | Withdrawn      | Teacher         | —           | No               | No                       |
| R     | Retaken        | The application | —           | No               | No                       |
| P     | Pass           | Teacher         | —           | No               | Yes                      |
| S     | Satisfactory   | Teacher         | —           | No               | Yes                      |

When a student takes the same course code again in a later semester, every earlier attempt becomes **R**, unless it is a **W**, which stays as it is. A student cannot take two sections of the same course in one semester.

The **CGPA** is Σ gp ÷ Σ gpacr, rounded half up to two decimal places. Here gpacr is the course credit when the grade is used in the CGPA and 0 when it is not, and gp is gpacr × the grade point. A student with no grade used in the CGPA has no CGPA, shown as a dash.

| Rule                      | Value                                                                                           |
|---------------------------|-------------------------------------------------------------------------------------------------|
| Course credit             | Theory and lab credits from 0.5 to 6.0 each, in steps of 0.5, with at most 6.0 together         |
| Quizzes                   | 0 to 10 for any course                                                                          |
| Suggested scheme          | 3 quizzes out of 10 with the best 2 averaged, mid terms out of 20 and 20, and a final out of 50 |
| Suggested scheme with lab | The same quizzes, mid terms out of 15 and 15, a final out of 40, and a lab out of 20            |
| Suggested lab-only scheme | A lab out of 100                                                                                |

These rules live in `src/com/result/config/AcademicConfig.java`, `src/com/result/model/MarkScheme.java`, `src/com/result/model/LetterGrade.java`, and `src/com/result/service/ResultCalculator.java`.

## Screens

Starting with a new, empty database opens **Set Up the Admin Account**:

![The admin account setup](docs/screenshots/admin-setup.png)

Otherwise, starting the application opens the login screen, where the admin and the teachers log in and anyone can reset a forgotten password:

![The login screen](docs/screenshots/login.png)

The admin manages the teacher accounts on one tab:

![The teacher accounts on the admin's Teachers tab](docs/screenshots/admin-teachers.png)

And the course catalog, with each course's theory and lab credits, on the other:

![The course catalog](docs/screenshots/admin-catalog.png)

A teacher's grade sheet lists the teacher's courses, newest semester first, and the selected course's students below, with a column for each part of its mark scheme (see the picture at the top of this page). **Add Course...** picks a course from the catalog and sets its mark scheme, with only the parts the course has open:

![The course form with its mark scheme](docs/screenshots/course-form.png)

**Results → Student Results** finds any student by ID or name and shows every result, from all teachers. The first two CSE103 attempts show as R because the course was taken again:

![The results of one student](docs/screenshots/student-results.png)

**Results → Course Statistics** summarizes the selected course and charts its grades:

![The statistics of one course](docs/screenshots/course-statistics.png)

## Project Structure

```text
result-processing-system/
├── build/                      Compiler output (created by the build, not tracked)
├── data/                       Database results.db and exports/ (created by the application, not tracked)
│   └── results-sample.db       Sample database to copy to results.db
├── dist/                       The application jar, with the SQLite driver in lib/ (created by the build, not tracked)
├── docs/screenshots/           Screenshots used in this file
├── lib/                        SQLite JDBC driver, JUnit, and Hamcrest (downloaded by the build, not tracked)
├── nbproject/
│   ├── project.properties      Folders, version, and library downloads, shared by build.xml and NetBeans
│   └── project.xml             NetBeans free-form project that runs build.xml for Build, Run, Debug, and Test
├── src/com/result/             Application source code
│   ├── config/                 All settings in one place (academic limits, accounts, display, storage, security, input rules)
│   ├── exception/              Validation and storage exceptions
│   ├── model/                  Accounts, profiles, the catalog, courses and their credits, mark schemes, marks, grades, and results
│   ├── report/                 Course statistics and CSV export
│   ├── repository/             The SQLite database and one repository per kind of record
│   ├── security/               Salted PBKDF2 hashing for passwords and security answers
│   ├── service/                Account, catalog, course, and result rules — no JavaFX
│   ├── ui/                     JavaFX screens: FXML layouts, their controllers, and the style sheet
│   ├── util/                   Display formats, CSV lines, and functional interfaces for work that can break an input rule
│   └── ResultApplication.java  Entry point; opens the database and shows the admin setup or the login screen
├── test/com/result/            All JUnit 4 tests, mirroring the src/com/result/ packages, with shared test helpers in support/
│   └── AllTests.java           Suite that runs every test class
├── .gitattributes              Line-ending and binary-file rules for Git
├── .gitignore                  Build output, libraries, runtime data, NetBeans local files, and OS files
├── build.xml                   Ant build: downloads the libraries, then compiles, packages, runs, debugs, and tests
├── LICENSE                     Apache License 2.0
└── README.md                   This file
```

Dependencies flow in one direction: `model` holds the grading rules and knows nothing of storage or screens, `repository` reads and writes the SQLite tables with prepared statements, `service` carries out every operation through the repositories and runs each change in a transaction, `report` builds statistics and exports on top of the results, and `ui` shows the screens and calls the services rather than the database. `ResultApplication` connects them all.

Each screen is an FXML layout in `src/com/result/ui/` with a controller of the same name. The `Navigator` loads the layouts and creates the controllers with the services they need, so no screen reaches for shared static state. The admin's home and the teacher's grade sheet share the Log Out, Exit, Account, and About menu items, the signed-in line, and the status bar through `HomeController`.

## Requirements

| Component              | Version       |
|------------------------|---------------|
| Java (JDK) with JavaFX | 8 (1.8.0_271) |
| Apache NetBeans        | 12.1          |
| SQLite JDBC driver     | 3.32.3.2      |
| JUnit                  | 4.13.1        |
| Hamcrest               | 2.2           |

Oracle JDK 8 includes JavaFX; most OpenJDK 8 builds do not. The libraries are not part of the repository: the build downloads them into `lib/`, as described under [Build](#build). JUnit and Hamcrest are needed only for the tests.

## Build

This is a NetBeans free-form project: the Build, Clean and Build, Run, Debug, and Test commands run the targets in `build.xml`, the same targets that Ant runs on the command line.

1. Make sure NetBeans runs on JDK 8. If it picks another JDK, set `netbeans_jdkhome` in `etc/netbeans.conf` of the NetBeans folder to the JDK 8 folder, such as `C:\Program Files\Java\jdk1.8.0_271`.
2. Choose **File → Open Project** and select the project folder.
3. Choose **Run → Clean and Build Project**.

The first build downloads each library from Maven Central before it is needed and checks its SHA-1 checksum; later builds reuse the files. The versions, addresses, and checksums are in `nbproject/project.properties`. A file that does not match stops the build with a message; delete it and build again.

| File                       | Needed for      | SHA-1                                      |
|----------------------------|-----------------|--------------------------------------------|
| `sqlite-jdbc-3.32.3.2.jar` | The application | `ee9912c1bdec16fe5978b0abd9f4063ce9eedf8b` |
| `junit-4.13.1.jar`         | The tests       | `cdd00374f1fee76b11e2a9d127405aa3f6be5b6a` |
| `hamcrest-2.2.jar`         | The tests       | `1820c0968dba3a11a1b30669bb1f01978a91dedc` |

On JDK 8, NetBeans 12.1 offers to install the nb-javac plugin for its Java editor. Without it the editor has no code completion or error marks, but every project command runs `build.xml`, so building, running, debugging, and testing work either way.

Build, Run, and Test recompile only the source files that changed. After changing a setting in `src/com/result/config/`, choose **Clean and Build** (or run `ant clean jar`), because Java copies text and number constants into every class that uses them when it compiles.

Without NetBeans, download the driver and compile with the JDK 8 `javac` from the project root. The checksum shown must match the one above. On Linux or macOS:

```sh
mkdir -p lib build/classes
curl -fsSL -o lib/sqlite-jdbc-3.32.3.2.jar https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.32.3.2/sqlite-jdbc-3.32.3.2.jar
shasum -a 1 lib/sqlite-jdbc-3.32.3.2.jar
javac -encoding UTF-8 -cp "lib/*" -d build/classes $(find src -name "*.java")
```

On Windows, in PowerShell:

```powershell
mkdir -Force lib, build/classes
curl.exe -fsSL -o lib/sqlite-jdbc-3.32.3.2.jar https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.32.3.2/sqlite-jdbc-3.32.3.2.jar
Get-FileHash lib/sqlite-jdbc-3.32.3.2.jar -Algorithm SHA1
javac -encoding UTF-8 -cp "lib/*" -d build/classes (Get-ChildItem src -Recurse -Filter *.java).FullName
```

## Making the Jar

**Run → Clean and Build Project** runs the `clean` and `jar` targets of `build.xml`. The same build runs on the command line with the Ant in `extide/ant/bin` of the NetBeans folder: run `ant clean jar` in the project root with `JAVA_HOME` set to the JDK 8 folder. Both write the `dist/` folder:

| File                           | Contents                                                                                         |
|--------------------------------|--------------------------------------------------------------------------------------------------|
| `result-processing-system.jar` | The application; its manifest names the main class, the version, and the SQLite driver in `lib/` |
| `lib/sqlite-jdbc-3.32.3.2.jar` | The SQLite driver                                                                                |

Without NetBeans or Ant, compile with `javac` as shown under [Build](#build), then copy the FXML layouts and the style sheet next to the classes, write a manifest with the main class, the driver, and the title, version, and vendor that the Ant build also writes, and package the jar. On Linux or macOS:

```sh
mkdir -p dist/lib
cp src/com/result/ui/*.fxml src/com/result/ui/*.css build/classes/com/result/ui/
printf '%s\n' 'Main-Class: com.result.ResultApplication' 'Class-Path: lib/sqlite-jdbc-3.32.3.2.jar' 'Implementation-Title: Result Processing System' 'Implementation-Version: 1.2' 'Implementation-Vendor: Asif Mahmud' > build/manifest.txt
jar cfm dist/result-processing-system.jar build/manifest.txt -C build/classes .
cp lib/sqlite-jdbc-3.32.3.2.jar dist/lib/
```

On Windows, in PowerShell:

```powershell
mkdir -Force dist/lib
Copy-Item src/com/result/ui/*.fxml, src/com/result/ui/*.css build/classes/com/result/ui
Set-Content build/manifest.txt "Main-Class: com.result.ResultApplication", "Class-Path: lib/sqlite-jdbc-3.32.3.2.jar", "Implementation-Title: Result Processing System", "Implementation-Version: 1.2", "Implementation-Vendor: Asif Mahmud"
jar cfm dist/result-processing-system.jar build/manifest.txt -C build/classes .
Copy-Item lib/sqlite-jdbc-3.32.3.2.jar dist/lib
```

To use the application on another computer, copy `result-processing-system.jar` with the `lib` folder beside it. That computer needs Java 8 with JavaFX, such as the Oracle Java 8 runtime. Run the jar from the folder that holds it:

```sh
java -jar result-processing-system.jar
```

The application keeps its database in a `data` folder inside the folder it runs from, as described under [Save Data](#save-data).

## How to Use

In NetBeans, choose **Run → Run Project**, or **Debug → Debug Project** to run it in the debugger. On the command line, run `ant run` in the project root, or run the jar that NetBeans or Ant built:

```sh
java -jar dist/result-processing-system.jar
```

Or run the classes compiled with `javac`; `src` is on the class path for the FXML layouts and the style sheet. On Linux or macOS:

```sh
java -cp "build/classes:src:lib/*" com.result.ResultApplication
```

On Windows, in PowerShell:

```powershell
java -cp "build/classes;src;lib/*" com.result.ResultApplication
```

### Logging In

| Role    | Log in with                            | Password                                     |
|---------|----------------------------------------|----------------------------------------------|
| Admin   | The user ID chosen during setup        | The password chosen during setup             |
| Teacher | The user ID the admin gave the teacher | The password the admin set, until it changes |

When the database has no admin, the application opens **Set Up the Admin Account** instead of the login screen and asks for the admin's user ID, profile, password, and security question. There is one admin account. If you forget your password, choose **Forgot password?** on the login screen, answer your security question, and choose a new one; the admin can also reset a teacher's password and security question. User IDs, student IDs, course codes, and security answers are not case-sensitive.

### Admin

- **Teachers tab** — **Add Teacher...**, **Edit Profile...**, **Reset Password...**, **Reset Security Question...**, and **Delete Teacher**. A teacher with courses is deleted only after you choose another teacher to take them over, with all their marks.
- **Course Catalog tab** — fill in a code and title, tick **Theory**, **Lab**, or both with their credits, and choose **Add**. Selecting a course fills the fields: **Update** saves a new title and credits, **Remove** takes it out of the catalog, and **Clear** empties the fields. A course section keeps the title and credits it was added with, so catalog changes apply only to sections added later.

### Teachers

1. **Add a course** — choose **Add Course...**, pick a course from the catalog, and enter the section, term, and year; the term and year of today are suggested. The mark scheme starts as the suggested one for the course's parts: the quizzes are open for every course, the mid terms and final only for theory, and the lab only for a lab. A line below shows whether the maximums add up to 100.
2. **Change a course** — **Edit Course...** or a double-click changes the section, semester, or mark scheme. A change that would leave a mark above its new maximum, or remove a quiz or part that has marks, is refused. **Delete Course** deletes a course with its marks.
3. **Add students** — enter a student ID and name, then choose **Add Student**. For a student who is already in another course, the ID alone is enough.
4. **Enter marks** — double-click a mark, type it, and press Enter; leave it blank to remove the mark. A student's name can be corrected the same way.
5. **Give a special grade** — double-click the Special Grade cell and choose I, W, S, U, or P. Choose the dash to return to the calculated grade.

### Menus

| Window      | Menu    | Item                          | Action                                                       |
|-------------|---------|-------------------------------|--------------------------------------------------------------|
| Both        | File    | Log Out, Exit                 | Return to the login screen, or close the application         |
| Both        | Results | Student Results...            | Find a student by ID or name and show all of the results     |
| Both        | Account | My Profile...                 | Change your own profile                                      |
| Both        | Account | Change Password...            | Change your password                                         |
| Both        | Account | Change Security Question...   | Change your security question and answer                     |
| Both        | Help    | About                         | Show the version, 1.2, and the license                       |
| Grade sheet | File    | Export Grade Sheet as CSV...  | Save the selected course's grade sheet as a CSV file         |
| Grade sheet | Course  | Add Course..., Edit Course... | Add a course from the catalog, or change the selected course |
| Grade sheet | Course  | Delete Course                 | Delete the selected course and its marks                     |
| Grade sheet | Results | Course Statistics...          | Show the statistics and grade chart of the selected course   |

The **Course Statistics**, **Export CSV**, and **Student Results** buttons above the students do the same as these menu items.

### Sample Data

The sample database `data/results-sample.db` covers every case the application handles. Load it as described under [Save Data](#save-data) to log in with these accounts. These are sample credentials for local demonstration only; for real use, start without the sample data and set up your own admin account.

| User ID  | Name       | Role                | Gender | Password    | Security question                       | Answer   | Courses |
|----------|------------|---------------------|--------|-------------|-----------------------------------------|----------|---------|
| `admin`  | Neil Lane  | Admin               | Male   | `admin123`  | In which city were you born?            | Bath     | —       |
| `rhale`  | Ruth Hale  | Professor           | Female | `rhale123`  | In which city were you born?            | York     | 7       |
| `pkerr`  | Paul Kerr  | Associate Professor | Male   | `pkerr123`  | What was the name of your first school? | Hillside | 5       |
| `apratt` | Anne Pratt | Assistant Professor | Female | `apratt123` | What is your childhood name?            | Annie    | 5       |
| `mdunn`  | Mark Dunn  | Senior Lecturer     | Male   | `mdunn123`  | What is your favourite food?            | Pie      | 2       |
| `jshaw`  | Jill Shaw  | Lecturer            | Female | `jshaw123`  | What is your favourite colour?          | Green    | None    |

The catalog has sixteen courses:

| Code     | Title                                      | Theory | Lab | Credits |
|----------|--------------------------------------------|--------|-----|---------|
| `ENG101` | Basic English                              | 3.0    | —   | 3.0     |
| `ENG102` | Composition and Communication Skills       | 3.0    | —   | 3.0     |
| `CHE109` | Engineering Chemistry-I                    | 3.0    | 1.0 | 4.0     |
| `PHY109` | Engineering Physics-I                      | 3.0    | 1.0 | 4.0     |
| `PHY209` | Engineering Physics-II                     | 3.0    | —   | 3.0     |
| `MAT101` | Differential & Integral Calculus           | 3.0    | —   | 3.0     |
| `MAT102` | Differential Equations & Special Functions | 3.0    | —   | 3.0     |
| `STA102` | Statistics and Probability                 | 3.0    | —   | 3.0     |
| `CSE103` | Structured Programming                     | 3.0    | 1.5 | 4.5     |
| `CSE110` | Object Oriented Programming                | 3.0    | 1.5 | 4.5     |
| `CSE200` | Computer-Aided Engineering Drawing         | —      | 1.0 | 1.0     |
| `CSE207` | Data Structures                            | 3.0    | 1.0 | 4.0     |
| `CSE209` | Electrical Circuits                        | 3.0    | 1.0 | 4.0     |
| `CSE302` | Database Systems                           | 3.0    | 1.5 | 4.5     |
| `CSE326` | Algorithms                                 | 3.0    | 1.5 | 4.5     |
| `CSE360` | Computer Architecture                      | 3.0    | —   | 3.0     |

Fourteen students take nineteen course sections from Spring 2019 to Summer 2020:

- **Every grade** — A+ to D, each at its lowest total, an F at 59.5, and P, S, U, I, W, and R.
- **Every kind of course** — theory only, lab only, and theory with a lab of 1 or 1.5 credits; credits of 1.0, 3.0, 4.0, and 4.5; two sections in one semester; a course with no students; and two catalog courses never offered.
- **Every mark scheme** — no quizzes, one quiz, all quizzes averaged, and the best one of two, two of three, four of five, and three of six; quizzes out of 5, 10, and 20; two mid terms, one, or none; a lab-only course marked by its lab alone and another with quizzes; and extra marks, including a total held at 100.
- **Every stage of the marks** — a perfect 100, complete marks with and without extra marks, marks still being entered, and a student with none yet.
- **Every special case** — a course taken three times, a W that stays after a retake, a W and an I given over existing marks, and an I without marks.
- **Every kind of account** — every position, both genders, every mix of email address and phone number, and a teacher with no courses.

| Student ID | Name     | CGPA | Shows                                                                     |
|------------|----------|------|---------------------------------------------------------------------------|
| `100001`   | Tom Hart | 3.88 | A perfect 100, extra marks, and P and S credits                           |
| `100002`   | Amy Webb | 4.00 | A total held at 100, and quiz marks still being entered                   |
| `100003`   | Joe Pike | 2.75 | A course taken three times; the first two attempts became R               |
| `100004`   | Liz Moss | 3.37 | A W that stays after a retake, and extra marks in a theory-and-lab course |
| `100005`   | Dan Cook | 0.98 | A U and an F, both counted as 0 in the CGPA                               |
| `100006`   | Sue Lamb | 2.37 | An F at 59.5, just below a D                                              |
| `100007`   | Ian Holt | 3.13 | An I without marks, and a W given after complete marks                    |
| `100008`   | Eve Long | 2.69 | Results in all three terms, including a lab-only course                   |
| `100009`   | Ray Bird | 2.24 | An I with part of the marks, and quizzes in a lab-only course             |
| `100010`   | Pam Wood | 2.20 | Section 2 of a course taught alongside section 1                          |
| `100011`   | Ken Nash | 1.70 | An F retaken a year later under a different mark scheme                   |
| `100012`   | Meg Snow | 1.45 | Low passing grades, including a D+ at exactly 63                          |
| `100013`   | Ron Gray | —    | Only P and S: credits earned, but no CGPA                                 |
| `100014`   | Kay Wade | —    | No marks yet                                                              |

### Input Rules

| Field                  | Accepts                                                                                                                           |
|------------------------|-----------------------------------------------------------------------------------------------------------------------------------|
| User ID                | 3 to 20 letters, digits, dots, hyphens, and underscores, starting with a letter or digit                                          |
| Name                   | 2 to 40 letters, spaces, dots, apostrophes, and hyphens, starting with a letter                                                   |
| Date of birth          | A real date written as dd-MM-yyyy, such as `05-03-1980`, giving an age of 18 to 100 years                                         |
| Email                  | Blank, or an address such as `name@example.com` of up to 60 characters                                                            |
| Phone                  | Blank, or 7 to 20 digits, spaces, and hyphens, which may start with `+`                                                           |
| Password               | 8 to 30 characters with at least one letter and one digit, and no spaces                                                          |
| Security answer        | 1 to 40 characters                                                                                                                |
| Student ID             | 3 to 20 letters, digits, and hyphens, starting with a letter or digit                                                             |
| Course code            | 2 to 10 letters and digits, starting with a letter, such as `CSE103`; saved in capitals                                           |
| Course title           | 2 to 60 characters                                                                                                                |
| Theory and lab credits | 0.5 to 6.0 in steps of 0.5 for each part that is on, with at most 6.0 together                                                    |
| Section                | 1 to 99                                                                                                                           |
| Year                   | 2000 to one year after the current year                                                                                           |
| Quizzes                | 0 to 10, with the best 1 up to all of them averaged                                                                               |
| Maximums               | Whole numbers from 0 to 100; all but Extra add up to 100, theory needs a mid term or the final above 0, and a lab its lab above 0 |
| Mark                   | Blank, or 0 to the maximum of its quiz or part, with at most 2 decimal places                                                     |

## Save Data

Everything is stored in `data/results.db`, an SQLite database inside the folder you run the application from. NetBeans and the commands above both run it from the project root. When the file does not exist, the application creates it, empty, on start: no accounts, no catalog, and no courses. A database made by a different version of the application is refused with a message rather than changed.

| Table            | Holds                                                                  |
|------------------|------------------------------------------------------------------------|
| `account`        | The admin and the teachers, with their profiles                        |
| `catalog_course` | The course catalog, with theory and lab credits                        |
| `course`         | Each course section, with its credits and mark scheme                  |
| `student`        | Every student, shared by all courses                                   |
| `enrollment`     | Each student's place in a course, with the marks and any special grade |
| `quiz_mark`      | One row for each quiz mark                                             |

Each change is saved in a transaction as soon as it is made: either all of it is saved or, if something fails, none of it is. Deleting a course deletes its students' marks with it, and a student who is no longer in any course is deleted too. Foreign keys keep every course tied to a teacher, every enrollment to a course and a student, and every quiz mark to an enrollment.

Passwords and security answers are never stored. Each one is kept only as a random salt and a PBKDF2 hash (HMAC-SHA256, 10,000 iterations).

Exported grade sheets are saved wherever you choose; the save dialog starts in `data/exports`. Each file is UTF-8 CSV with a column for each part of the course's mark scheme, named after the course, such as `CSE103_section-1_Fall-2019.csv`. Git ignores the database and the exports.

To start with the sample data described under [Sample Data](#sample-data), close the application and copy `data/results-sample.db` to `data/results.db` from the project root. This replaces any data you have entered. On Linux or macOS:

```sh
cp data/results-sample.db data/results.db
```

On Windows, in PowerShell:

```powershell
Copy-Item data/results-sample.db data/results.db
```

In NetBeans, copy `results-sample.db` in the **Files** window, paste it into `data`, and rename the copy to `results.db`. Copy it again at any time to reset the sample data, or delete `data/results.db` to start again with an empty database.

## Running the Tests

In NetBeans, choose **Run → Test Project**, or right-click a test class, such as `test/com/result/AllTests.java`, and choose **Test File**. With the Ant that comes with NetBeans, run `ant test` in the project root, or `ant test-single -Dtest.class=com.result.AllTests` for one class. Both download JUnit and Hamcrest the first time.

From the command line without Ant, build the application first (see [Build](#build)), then download the two test libraries into `lib`, compile the tests into `build/test/classes`, and run the suite. On Linux or macOS:

```sh
mkdir -p lib build/test/classes
curl -fsSL -o lib/junit-4.13.1.jar https://repo1.maven.org/maven2/junit/junit/4.13.1/junit-4.13.1.jar
curl -fsSL -o lib/hamcrest-2.2.jar https://repo1.maven.org/maven2/org/hamcrest/hamcrest/2.2/hamcrest-2.2.jar
javac -encoding UTF-8 -cp "build/classes:lib/*" -d build/test/classes $(find test -name "*.java")
java -cp "build/classes:build/test/classes:lib/*" org.junit.runner.JUnitCore com.result.AllTests
```

On Windows, in PowerShell:

```powershell
mkdir -Force lib, build/test/classes
curl.exe -fsSL -o lib/junit-4.13.1.jar https://repo1.maven.org/maven2/junit/junit/4.13.1/junit-4.13.1.jar
curl.exe -fsSL -o lib/hamcrest-2.2.jar https://repo1.maven.org/maven2/org/hamcrest/hamcrest/2.2/hamcrest-2.2.jar
javac -encoding UTF-8 -cp "build/classes;lib/*" -d build/test/classes (Get-ChildItem test -Recurse -Filter *.java).FullName
java -cp "build/classes;build/test/classes;lib/*" org.junit.runner.JUnitCore com.result.AllTests
```

The libraries only need to be downloaded once. The tests use an in-memory database or a temporary copy of the sample data, so they never change anything in `data/`.

## Java Concepts

The code is meant to be read as well as run. These are the places where each concept is used.

| Concept                      | Where                                                                                                                                              |
|------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------|
| Encapsulation                | `Account`, `Marks`, and `Enrollment` change only by returning new copies; only `AccountService` can create a `PasswordRecovery`                    |
| Inheritance and polymorphism | Every view controller extends `FxmlController`, and the two home views extend `HomeController`; every repository extends `JdbcRepository`          |
| Abstraction                  | Abstract `FxmlController`, `HomeController`, and `JdbcRepository`; interfaces `RowMapper`, `CheckedSupplier`, and `CheckedRunnable`                |
| Immutability                 | `Account`, `Profile`, `Course`, `CourseCredits`, `MarkScheme`, `MarkItem`, `Marks`, `Enrollment`, and `HashedSecret` have only final fields        |
| Enums with behavior          | `LetterGrade` turns totals into grades and knows how each counts; `ValidationRule` holds a regular expression; `Term.of(Month)`                    |
| Lambda expressions           | Mark columns built for each mark scheme in `GradeSheetController`; row mappers in the repositories                                                 |
| Method references            | Static `LetterGrade::fromScore`, bound `attempt::isRetakenBy`, unbound `Course::getSemester`, constructor `Totals::new`                            |
| Functional interfaces        | Custom `RowMapper`, `CheckedSupplier`, and `CheckedRunnable`; built-in `Function`, `Predicate`, and `Consumer`                                     |
| Streams and collectors       | The best quizzes with `sorted` and `limit` in `MarkScheme`, `groupingBy` in `CourseStatistics`, and a custom collector in `CgpaSummary`            |
| Comparators                  | `Course.NEWEST_FIRST` built with `comparing`, `reversed`, and `thenComparing`; `Semester` implements `Comparable`                                  |
| `Optional`                   | `findById()` in the repositories, `MarkScheme.getQuizMark()`, `CourseAttempt.getAssignedGrade()`, and `CgpaSummary.getCgpa()`                      |
| `BigDecimal`                 | Exact marks, quiz averages, credits, and CGPA, rounded half up with the rounding mode set in `AcademicConfig`                                      |
| Date and Time API            | A strict `DateTimeFormatter` for dates of birth, `Period` for ages, and `Term.of(Month)` with `LocalDate.now()` for a new course                   |
| Asynchronous tasks           | `CompletableFuture.runAsync()` in `ResultApplication` warms up `HashedSecret` hashing in the background at startup                                 |
| Generics                     | `JdbcRepository.query()`, `RowMapper<T>`, `CheckedSupplier<T>`, `Navigator.LoadedView<C>`, and `TableColumns.textValue()`                          |
| Exceptions                   | Checked `ValidationException` for broken rules, unchecked `DataAccessException`, multi-catch, and try-with-resources                               |
| JDBC                         | `PreparedStatement` for every query, commit and rollback, `ON DELETE CASCADE` foreign keys, a schema version, and `IN` subqueries for grade sheets |
| JavaFX                       | FXML layouts with a controller factory, editable `TableView` cells, nested columns built at run time, `TabPane`, and dialogs                       |

## License

Licensed under the [Apache License 2.0](LICENSE).
