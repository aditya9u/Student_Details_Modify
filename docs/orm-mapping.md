# Student Details Modify - Logical ORM Mapping

## Mapping strategy

Use one relational table per class, with generated `BIGINT` surrogate primary
keys. In the conceptual model, `Student.studentId` is the permanent identity;
the unique `rollNumber` is a mutable business key. All dependent records
reference `studentId`, never the roll number.

The backend uses Spring Data JPA for the student editor while the supplied SQL
scripts remain authoritative for schema creation and demo data. The student,
domain, specialisation, and placement mappings are implemented as JPA entities;
the other ERP tables remain SQL foreign-key targets and are not rewritten by
this feature.

| Class | Table | Key and column mapping | Relationship mapping |
|---|---|---|---|
| `Student` | `students` | `id` -> `student_id` PK; `rollNumber` -> `roll_number` UK; `email` -> `email` UK; `googleSubject` -> `google_subject` UK; `photographPath` -> `photograph_path`; remaining scalar fields use snake_case columns | Required `ManyToOne` to `Domain`; optional `ManyToOne` to `Specialisation` and `Placement` |
| `Domain` | `domains` | `id` -> `domain_id` PK; program, batch, capacity, qualification are scalar columns | Referenced by students; student owns the foreign key |
| `Specialisation` | `specialisations` | `id` -> `specialisation_id` PK; code -> `code` UK; year -> `study_year` | Referenced by students; student owns the foreign key |
| `Placement` | `placements` | `id` -> `id` PK | Referenced by students; student owns the optional foreign key |
| `StudentCourse` | `student_courses` | `id` PK; `studentId`, `courseId`, `gradeId` are FKs | Required `ManyToOne` to `Student`; course and grade point to existing ERP tables |
| `CourseTA` | `course_ta` | `id` PK; `studentId` and `courseId` are FKs | Required `ManyToOne` to `Student`; course points to the existing ERP table |
| `HostelRoom` | `hostel` | `id` PK; nullable `studentId` FK | Optional `ManyToOne` to `Student` |
| `StudentBill` | `student_bills` | `id` PK; `studentId` and `billId` are FKs | Required `ManyToOne` to `Student` and `Bill` |
| `Bill` | `bills` | `id` PK; description, amount, bill date, and deadline are scalar columns | Referenced by student bills and payments |
| `StudentPayment` | `student_payment` | `id` PK; `studentId` and `billId` are FKs | Required `ManyToOne` to `Student` and `Bill` |
| `Alumni` | `alumni` | `id` PK; `studentId` FK and UK | One-to-one with `Student`; the alumni row owns the foreign key |
| `PlacementStudent` | `placement_student` | `id` PK; `studentId` and `placementId` are FKs; CV is a path, not binary data | Required `ManyToOne` to `Student` and the existing placement table |

`courses`, `grades`, and `placements` are included in the SQL as minimal foreign
key targets because their complete schemas belong to other ERP features.
When integrating this design with the full ERP, reuse those canonical tables
instead of creating duplicates.

## Persistence rules

- Map relationships as foreign keys; do not duplicate roll numbers in child
  tables.
- Use lazy `ManyToOne` relationships for referenced records. Do not cascade
  student updates or deletes into courses, domains, bills, placements, or
  other records owned outside the student.
- A detail edit updates the student row. A domain change replaces its
  `domain_id`; specialisation and placement changes replace their foreign keys;
  a photograph change replaces `photograph_path`. Child records remain
  attached through their unchanged `student_id`.
- The verified Google OIDC `sub` is stored in `google_subject` after the
  allowlisted Normal User signs in for the first time. This immutable identifier
  keeps account ownership stable when the editable contact email changes.
- Store image locations as `VARCHAR` paths or object-storage URIs. Never map
  an image to a BLOB column.
- Unique constraints protect student roll numbers and email addresses,
  specialisation codes, one alumni profile per student, and duplicate
  student/course or student/placement assignments.
- The H2 database is in-memory and is initialized in the order
  `create_student_details.sql`, `alter_student_details.sql`,
  `insert_student_details.sql`. It is suitable for development and resets
  after application shutdown.

## SQL script order

1. `backend/src/main/resources/db/create_student_details.sql` creates the
   tables and primary keys.
2. `backend/src/main/resources/db/alter_student_details.sql` adds foreign keys,
   unique/check constraints, and lookup indexes.
3. `backend/src/main/resources/db/insert_student_details.sql` inserts example
   domain options, specialisations, and a clearly labelled demo student.
   Domain capacities and qualifications are left unset because the project
   brief does not specify their values.
