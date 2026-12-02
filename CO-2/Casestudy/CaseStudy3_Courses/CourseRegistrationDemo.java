import java.util.*;

interface Registerable { void register(String studentId); }
interface Assessable { double calculateGrade(List<Integer> marks); }
interface PrerequisiteCheckable { boolean prerequisitesMet(String studentId); }

abstract class Course {
    private final String code;
    private final String title;
    Course(String code, String title) {
        if (code == null || code.isBlank() || title == null || title.isBlank())
            throw new IllegalArgumentException("Course code and title required");
        this.code = code; this.title = title;
    }
    public String code() { return code; }
    public String title() { return title; }
}

final class RegularCourse extends Course implements Registerable, Assessable, PrerequisiteCheckable {
    RegularCourse(String c, String t) { super(c,t); }
    public void register(String id) { System.out.println(id + " registered for " + code()); }
    public double calculateGrade(List<Integer> marks) {
        return marks.stream().mapToInt(Integer::intValue).average().orElse(0);
    }
    public boolean prerequisitesMet(String id) { return true; }
}

final class LaboratoryCourse extends Course implements Registerable, PrerequisiteCheckable {
    LaboratoryCourse(String c, String t) { super(c,t); }
    public void register(String id) { System.out.println(id + " registered for lab " + code()); }
    public boolean prerequisitesMet(String id) { return id != null && !id.isBlank(); }
    public void scheduleLab(String room) { System.out.println("Lab room: " + room); }
}

final class ElectiveCourse extends Course implements Registerable, Assessable {
    ElectiveCourse(String c, String t) { super(c,t); }
    public void register(String id) { System.out.println(id + " selected elective " + code()); }
    public double calculateGrade(List<Integer> marks) {
        return marks.stream().mapToInt(Integer::intValue).average().orElse(0);
    }
}

final class ResearchCourse extends Course implements Registerable, PrerequisiteCheckable {
    ResearchCourse(String c, String t) { super(c,t); }
    public void register(String id) { System.out.println(id + " joined research " + code()); }
    public boolean prerequisitesMet(String id) { return id != null && id.startsWith("PG"); }
    public void assignSupervisor(String faculty) { System.out.println("Supervisor: " + faculty); }
}

/** Java 17 sealed hierarchy: only the listed course types may extend Course. */
sealed abstract class SealedCourse permits SealedRegularCourse, SealedLabCourse {
    private final String code;
    SealedCourse(String code) { this.code = code; }
    public String code() { return code; }
}
final class SealedRegularCourse extends SealedCourse { SealedRegularCourse(String c){super(c);} }
final class SealedLabCourse extends SealedCourse { SealedLabCourse(String c){super(c);} }

public class CourseRegistrationDemo {
    static void registerStudent(Registerable course, String studentId) {
        course.register(studentId);
    }
    static void checkPrerequisite(PrerequisiteCheckable course, String studentId) {
        System.out.println("Prerequisites met: " + course.prerequisitesMet(studentId));
    }
    public static void main(String[] args) {
        RegularCourse regular = new RegularCourse("CS201", "Object Oriented Programming");
        LaboratoryCourse lab = new LaboratoryCourse("CS202L", "Java Laboratory");
        ElectiveCourse elective = new ElectiveCourse("AI301", "Introduction to AI");
        ResearchCourse research = new ResearchCourse("RS401", "Research Project");

        registerStudent(regular, "ST101");
        registerStudent(lab, "ST102");
        registerStudent(elective, "ST103");
        registerStudent(research, "PG104");
        checkPrerequisite(research, "PG104");
        System.out.println("Regular grade: " + regular.calculateGrade(List.of(80, 90, 85)));
        lab.scheduleLab("Block B - Lab 2");
        research.assignSupervisor("Dr. Rao");
    }
}
