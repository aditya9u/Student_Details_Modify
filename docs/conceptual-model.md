# Student Details Modify - Conceptual Model

## Scope

This model covers the student data that can be modified and the records that
reference a student. The `studentId` is the stable surrogate identifier. The
roll number is a unique, editable student attribute; dependent records refer to
`studentId`, so changing a roll number does not break their relationships.

Photographs are stored outside the database. `photographPath` holds a path or
object-storage URI, never image bytes.

## Class diagram

```mermaid
classDiagram
    class Student {
        +Long studentId
        +String rollNumber
        +String firstName
        +String lastName
        +String email
        +String photographPath
        +Decimal cgpa
        +Integer totalCredits
        +Integer graduationYear
        +Long placementId
    }

    class Domain {
        +Long domainId
        +String program
        +String batch
        +Integer capacity
        +String qualification
    }

    class Specialisation {
        +Long specialisationId
        +String code
        +String name
        +String description
        +Integer year
        +Integer creditsRequired
    }

    class Placement {
        +Long id
    }

    class StudentCourse {
        +Long id
        +Long courseId
        +Long gradeId
        +String comments
    }

    class CourseTA {
        +Long id
        +Long courseId
    }

    class HostelRoom {
        +Long id
        +String name
        +Integer floor
        +String roomNumber
    }

    class StudentBill {
        +Long id
        +Long billId
    }

    class Bill {
        +Long id
        +String description
        +Decimal amount
        +Date billDate
        +Date deadline
    }

    class StudentPayment {
        +Long id
        +Long billId
        +String description
        +Decimal amount
        +Date paymentDate
    }

    class Alumni {
        +Long id
        +String email
        +String contactNumber
    }

    class PlacementStudent {
        +Long id
        +Long placementId
        +String cvApplicationPath
        +String about
        +String acceptance
        +String comments
        +Date applicationDate
    }

    Domain "1" <-- "0..*" Student : belongs to
    Specialisation "0..1" <-- "0..*" Student : has
    Placement "0..1" <-- "0..*" Student : assigned to
    Student "1" <-- "0..*" StudentCourse : enrollments
    Student "1" <-- "0..*" CourseTA : assigned as TA
    Student "0..1" <-- "0..*" HostelRoom : room allocation
    Student "1" <-- "0..*" StudentBill : billed
    Student "1" <-- "0..*" StudentPayment : makes payments
    Bill "1" <-- "0..*" StudentBill : assigned to students
    Bill "1" <-- "0..*" StudentPayment : payment for bill
    Student "1" <-- "0..1" Alumni : alumni profile
    Student "1" <-- "0..*" PlacementStudent : placement applications
```

## Relationship and modification notes

- Each student belongs to one domain and may have one specialisation.
- Student course enrolments, TA assignments, bills, payments, and placement
  applications reference the stable `studentId`.
- A student's photograph is represented by `photographPath`; the database
  does not store a binary image.
- Update the student record's editable attributes in place. Do not change
  `studentId` when the roll number, domain, name, email, or photograph changes.
- Retain the foreign-key relationships in dependent records. Because those
  foreign keys target `studentId`, editing a student's roll number or domain
  does not require rewriting dependent rows.
- `StudentCourse.courseId`, `StudentCourse.gradeId`, `CourseTA.courseId`,
  `StudentBill.billId`, and `PlacementStudent.placementId` refer to existing
  course, grade, bill, and placement records outside this feature's scope.
