package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.user.Role;
import com.pvz.model.user.User;
import com.pvz.model.user.UserManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class AdminView {
    private final MainApp app;
    private final UserManager userManager;
    private final User currentAdmin;

    public AdminView(MainApp app, UserManager userManager, User currentAdmin) {
        this.app = app;
        this.userManager = userManager;
        this.currentAdmin = currentAdmin;
    }

    public Parent createView() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f1f5f9;");

        // Top Bar
        HBox topBar = new HBox(14);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(16, 24, 16, 24));
        topBar.setStyle("-fx-background-color: #1e293b;");

        Label title = new Label("Admin Panel — Logged in as: " + currentAdmin.getUsername());
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button playBtn = new Button("Go to Game Menu");
        playBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        playBtn.setOnAction(e -> app.showMenu(currentAdmin));

        Button logoutBtn = new Button("Logout");
        logoutBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        logoutBtn.setOnAction(e -> app.showLogin());

        topBar.getChildren().addAll(title, spacer, playBtn, logoutBtn);
        root.setTop(topBar);

        // Center TableView
        ObservableList<User> tableData = FXCollections.observableArrayList(userManager.listUsers());
        TableView<User> table = new TableView<>(tableData);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        TableColumn<User, String> userCol = new TableColumn<>("Username");
        userCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getUsername()));

        TableColumn<User, String> roleCol = new TableColumn<>("Role");
        roleCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getRole().name()));

        table.getColumns().addAll(userCol, roleCol);

        VBox centerBox = new VBox(10, table);
        centerBox.setPadding(new Insets(20));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(centerBox);

        // Bottom Editor Form
        TextField newUsernameField = new TextField();
        newUsernameField.setPromptText("New Username");

        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New Password (optional)");

        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(Role.PLAYER);

        Label statusLabel = new Label("");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                newUsernameField.setText(selected.getUsername());
                newPasswordField.clear();
                roleBox.setValue(selected.getRole());
            }
        });

        Button updateBtn = new Button("Update Selected");
        updateBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        updateBtn.setOnAction(e -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                statusLabel.setText("Select a user first.");
                return;
            }
            boolean ok = userManager.updateUser(
                    currentAdmin,
                    selected.getUsername(),
                    newUsernameField.getText(),
                    newPasswordField.getText(),
                    roleBox.getValue()
            );
            tableData.setAll(userManager.listUsers());
            statusLabel.setText(ok ? "User updated." : "Update failed (duplicate username or invalid input).");
        });

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                statusLabel.setText("Select a user first.");
                return;
            }
            boolean ok = userManager.deleteUser(currentAdmin, selected.getUsername());
            tableData.setAll(userManager.listUsers());
            statusLabel.setText(ok ? "User deleted." : "Cannot delete your own active admin account.");
        });

        HBox controls = new HBox(10, newUsernameField, newPasswordField, roleBox, updateBtn, deleteBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        VBox bottomBox = new VBox(8, controls, statusLabel);
        bottomBox.setPadding(new Insets(12, 20, 20, 20));
        bottomBox.setStyle("-fx-background-color: #e2e8f0;");
        root.setBottom(bottomBox);

        return root;
    }
}