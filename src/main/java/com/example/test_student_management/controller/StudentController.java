package com.example.test_student_management.controller;

import com.example.test_student_management.model.Student;
import com.example.test_student_management.repository.AuditLogRepository;
import com.example.test_student_management.repository.StudentRepository;
import com.example.test_student_management.util.Session;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;

public class StudentController {
    private static final int PAGE_SIZE = 10;

    @FXML private TextField searchField;
    @FXML private TextField idField;
    @FXML private TextField studentNumberField;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField courseField;
    @FXML private TextField yearLevelField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TableView<Student> studentTable;
    @FXML private TableColumn<Student, Integer> idColumn;
    @FXML private TableColumn<Student, String> studentNumberColumn;
    @FXML private TableColumn<Student, String> firstNameColumn;
    @FXML private TableColumn<Student, String> lastNameColumn;
    @FXML private TableColumn<Student, String> courseColumn;
    @FXML private TableColumn<Student, Integer> yearLevelColumn;
    @FXML private TableColumn<Student, String> emailColumn;
    @FXML private TableColumn<Student, String> phoneColumn;
    @FXML private Pagination studentPagination;

    private final StudentRepository repository = new StudentRepository();
    private final AuditLogRepository auditRepository = new AuditLogRepository();
    private final ObservableList<Student> students = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        studentNumberColumn.setCellValueFactory(new PropertyValueFactory<>("studentNumber"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        courseColumn.setCellValueFactory(new PropertyValueFactory<>("course"));
        yearLevelColumn.setCellValueFactory(new PropertyValueFactory<>("yearLevel"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));

        FilteredList<Student> filteredData = new FilteredList<>(students, p -> true);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(student -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String f = newValue.toLowerCase();
                return student.getFirstName().toLowerCase().contains(f)
                    || student.getLastName().toLowerCase().contains(f)
                    || student.getStudentNumber().toLowerCase().contains(f);
            });
        });

        SortedList<Student> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(studentTable.comparatorProperty());
        studentTable.setItems(sortedData);

        studentTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, selected) -> populateForm(selected));
        studentPagination.setPageFactory(this::createPage);
        studentPagination.currentPageIndexProperty().addListener((obs, oldIndex, newIndex) -> {
            try { loadPage(newIndex.intValue()); }
            catch (SQLException e) { showError("Database error", e.getMessage()); }
        });
        refreshPagination();
    }

    @FXML
    private void handleAdd(ActionEvent event) {
        if (!validateForm(true)) return;
        try {
            Student student = buildStudent(false);
            repository.insert(student);
            String target = student.getFirstName() + " " + student.getLastName()
                    + " (" + student.getStudentNumber() + ")";
            auditRepository.logAsync(Session.getCurrentUsername(), "ADD", target);
            clearForm();
            refreshPagination();
        } catch (Exception e) {
            showError("Unable to add student", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate(ActionEvent event) {
        if (!validateForm(false)) return;
        try {
            Student student = buildStudent(true);
            repository.update(student);
            String target = student.getFirstName() + " " + student.getLastName()
                    + " (" + student.getStudentNumber() + ")";
            auditRepository.logAsync(Session.getCurrentUsername(), "UPDATE", target);
            clearForm();
            refreshPagination();
        } catch (Exception e) {
            showError("Unable to update student", e.getMessage());
        }
    }

    @FXML
    private void handleDelete(ActionEvent event) {
        Student selected = studentTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showError("No selection", "Choose a student to delete."); return; }
        try {
            String target = selected.getFirstName() + " " + selected.getLastName()
                    + " (" + selected.getStudentNumber() + ")";
            repository.delete(selected.getId());
            auditRepository.logAsync(Session.getCurrentUsername(), "DELETE", target);
            clearForm();
            refreshPagination();
        } catch (Exception e) {
            showError("Unable to delete student", e.getMessage());
        }
    }

    @FXML
    private void handleClear(ActionEvent event) { clearForm(); }

    @FXML
    private void handleViewLogs(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/example/test_student_management/audit-log-view.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setTitle("System Activity Log");
            stage.setScene(scene);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(studentTable.getScene().getWindow());
            stage.setMinWidth(750);
            stage.setMinHeight(500);
            stage.show();
        } catch (Exception e) {
            showError("Cannot open logs", e.getMessage());
        }
    }

    private void refreshPagination() {
        try {
            int totalStudents = repository.countAll();
            int pageCount = Math.max(1, (int) Math.ceil(totalStudents / (double) PAGE_SIZE));
            studentPagination.setPageCount(pageCount);
            int pageIndex = Math.min(studentPagination.getCurrentPageIndex(), pageCount - 1);
            studentPagination.setCurrentPageIndex(pageIndex);
            loadPage(pageIndex);
        } catch (SQLException e) {
            showError("Database error", e.getMessage());
        }
    }

    private javafx.scene.Node createPage(int pageIndex) { return new Region(); }

    private void loadPage(int pageIndex) throws SQLException {
        int offset = pageIndex * PAGE_SIZE;
        students.setAll(repository.findPage(PAGE_SIZE, offset));
        studentTable.getSelectionModel().clearSelection();
    }

    private Student buildStudent(boolean includeId) {
        Student student = new Student();
        if (includeId) student.setId(Integer.parseInt(idField.getText().trim()));
        student.setStudentNumber(studentNumberField.getText().trim());
        student.setFirstName(firstNameField.getText().trim());
        student.setLastName(lastNameField.getText().trim());
        student.setCourse(courseField.getText().trim());
        student.setYearLevel(Integer.parseInt(yearLevelField.getText().trim()));
        student.setEmail(emailField.getText().trim());
        student.setPhone(phoneField.getText().trim());
        return student;
    }

    private boolean validateForm(boolean allowEmptyId) {
        if (!allowEmptyId && idField.getText().trim().isEmpty()) {
            showError("Missing selection", "Select a student from the table first."); return false;
        }
        if (studentNumberField.getText().trim().isEmpty() || firstNameField.getText().trim().isEmpty()
                || lastNameField.getText().trim().isEmpty() || courseField.getText().trim().isEmpty()
                || yearLevelField.getText().trim().isEmpty()) {
            showError("Missing data", "Student number, name, course, and year level are required."); return false;
        }
        try {
            Integer.parseInt(yearLevelField.getText().trim());
            if (!allowEmptyId) Integer.parseInt(idField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Invalid number", "ID and year level must be numeric."); return false;
        }
        return true;
    }

    private void populateForm(Student student) {
        if (student == null) return;
        idField.setText(String.valueOf(student.getId()));
        studentNumberField.setText(student.getStudentNumber());
        firstNameField.setText(student.getFirstName());
        lastNameField.setText(student.getLastName());
        courseField.setText(student.getCourse());
        yearLevelField.setText(String.valueOf(student.getYearLevel()));
        emailField.setText(student.getEmail());
        phoneField.setText(student.getPhone());
    }

    private void clearForm() {
        idField.clear(); studentNumberField.clear(); firstNameField.clear();
        lastNameField.clear(); courseField.clear(); yearLevelField.clear();
        emailField.clear(); phoneField.clear();
        studentTable.getSelectionModel().clearSelection();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title); alert.setHeaderText(null); alert.showAndWait();
    }
}
