package com.example.test_student_management.controller;

import com.example.test_student_management.model.AuditLog;
import com.example.test_student_management.repository.AuditLogRepository;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;

import java.sql.SQLException;
import java.time.LocalDateTime;

public class AuditLogController {
    private static final int PAGE_SIZE = 15;

    @FXML private TableView<AuditLog> logTable;
    @FXML private TableColumn<AuditLog, Integer> idColumn;
    @FXML private TableColumn<AuditLog, String> usernameColumn;
    @FXML private TableColumn<AuditLog, String> actionColumn;
    @FXML private TableColumn<AuditLog, String> targetInfoColumn;
    @FXML private TableColumn<AuditLog, LocalDateTime> timestampColumn;
    @FXML private Pagination logPagination;
    @FXML private Label totalLabel;

    private final AuditLogRepository repository = new AuditLogRepository();
    private final ObservableList<AuditLog> logs = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("action"));
        targetInfoColumn.setCellValueFactory(new PropertyValueFactory<>("targetInfo"));
        timestampColumn.setCellValueFactory(new PropertyValueFactory<>("timestamp"));

        logTable.setItems(logs);
        logPagination.setPageFactory(this::createPage);
        logPagination.currentPageIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            try { loadPage(newIdx.intValue()); }
            catch (SQLException e) { showError("Database error", e.getMessage()); }
        });
        refreshPagination();
    }

    @FXML
    private void handleRefresh() {
        refreshPagination();
    }

    private void refreshPagination() {
        try {
            int total = repository.countAll();
            totalLabel.setText("Total entries: " + total);
            int pageCount = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
            logPagination.setPageCount(pageCount);
            int pageIndex = Math.min(logPagination.getCurrentPageIndex(), pageCount - 1);
            logPagination.setCurrentPageIndex(pageIndex);
            loadPage(pageIndex);
        } catch (SQLException e) {
            showError("Database error", e.getMessage());
        }
    }

    private javafx.scene.Node createPage(int pageIndex) { return new Region(); }

    private void loadPage(int pageIndex) throws SQLException {
        int offset = pageIndex * PAGE_SIZE;
        logs.setAll(repository.findPage(PAGE_SIZE, offset));
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title); alert.setHeaderText(null); alert.showAndWait();
    }
}
