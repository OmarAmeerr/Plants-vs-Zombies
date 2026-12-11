package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.user.Role;
import com.pvz.model.user.User;
import com.pvz.model.user.UserManager;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Queue;

public class LoginView {
    private static final double WIDTH = 1024.0;
    private static final double HEIGHT = 640.0;

    // Matches the solid off-white lettering & subtle stone shadow of "BACK TO MAIN MENU"
    private static final String STONE_TEXT_HEX = "#f4f5fa";

    private final MainApp app;
    private final UserManager userManager;
    private final String pvzFontFamily;

    private StackPane rootStack;
    private TextField usernameField;
    private PasswordField passwordField;
    private Label statusLabel;
    private Image stoneButtonTexture;

    public LoginView(MainApp app, UserManager userManager) {
        this.app = app;
        this.userManager = userManager;
        this.pvzFontFamily = resolvePvzFontFamily();
    }

    public Parent createView() {
        rootStack = new StackPane();
        rootStack.setPrefSize(WIDTH, HEIGHT);

        // 1. Background (uses images/menu_bg.png if present, otherwise painted PvZ sky/lawn)
        Image bgImg = AssetManager.getImage("menu_bg");
        if (bgImg != null) {
            ImageView bgView = new ImageView(bgImg);
            bgView.setFitWidth(WIDTH);
            bgView.setFitHeight(HEIGHT);
            bgView.setPreserveRatio(false);
            rootStack.getChildren().add(bgView);
        } else {
            Rectangle fallbackBg = new Rectangle(WIDTH, HEIGHT);
            fallbackBg.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0.0, Color.web("#1e3a8a")),
                    new Stop(0.6, Color.web("#3b82f6")),
                    new Stop(1.0, Color.web("#365314"))
            ));
            rootStack.getChildren().add(fallbackBg);
        }

        // Subtle dark vignette so the gravestone pops
        Pane vignette = new Pane();
        vignette.setStyle("-fx-background-color: rgba(10, 15, 25, 0.35);");
        rootStack.getChildren().add(vignette);

        // 2. Main Sign-In Gravestone Container
        Pane dialogPane = new Pane();
        dialogPane.setPrefSize(760, 560);
        dialogPane.setMaxSize(760, 560);
        dialogPane.setTranslateY(-24);

        Image rawSignIn = loadCustomImage("bgup-in");
        if (rawSignIn != null) {
            // Slice the chiseled stone slab texture directly from bgup-in.png for the bottom buttons
            stoneButtonTexture = extractStoneButtonTexture(rawSignIn, 148, 46);

            ImageView stoneBg = new ImageView(removeOuterWhiteBackground(rawSignIn));
            stoneBg.setFitWidth(760);
            stoneBg.setFitHeight(570);
            stoneBg.setPreserveRatio(false);
            stoneBg.setEffect(new DropShadow(22, 0, 8, Color.rgb(0, 0, 0, 0.75)));
            dialogPane.getChildren().add(stoneBg);
        } else {
            Region fallbackStone = new Region();
            fallbackStone.setPrefSize(460, 340);
            fallbackStone.setLayoutX(173);
            fallbackStone.setLayoutY(95);
            fallbackStone.setStyle(
                    "-fx-background-color: #656984; -fx-border-color: #323547; -fx-border-width: 5;" +
                    "-fx-background-radius: 24; -fx-border-radius: 24;"
            );
            dialogPane.getChildren().add(fallbackStone);
        }

        // Top stone bar -> Username input (centered at x=403, y=215)
        usernameField = new TextField();
        usernameField.setPromptText("ENTER USERNAME");
        styleStoneInput(usernameField);
        usernameField.setLayoutX(230);
        usernameField.setLayoutY(184);
        usernameField.setPrefSize(346, 62);

        // Bottom stone bar -> Password input (centered at x=403, y=298)
        passwordField = new PasswordField();
        passwordField.setPromptText("ENTER PASSWORD");
        styleStoneInput(passwordField);
        passwordField.setLayoutX(230);
        passwordField.setLayoutY(267);
        passwordField.setPrefSize(346, 62);
        passwordField.setOnAction(e -> handleSignIn());

        // Built-in "BACK TO MAIN MENU" stone slab hotspot
        Region backToMenuHotspot = new Region();
        backToMenuHotspot.setLayoutX(240);
        backToMenuHotspot.setLayoutY(362);
        backToMenuHotspot.setPrefSize(326, 60);
        backToMenuHotspot.setCursor(Cursor.HAND);
        backToMenuHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
        backToMenuHotspot.setOnMouseEntered(e ->
                backToMenuHotspot.setStyle("-fx-background-color: rgba(255, 255, 255, 0.14); -fx-background-radius: 6;")
        );
        backToMenuHotspot.setOnMouseExited(e ->
                backToMenuHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;")
        );
        backToMenuHotspot.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            app.showMenu(new User("Guest", "", Role.PLAYER));
        });

        // Status / error message banner right above the action buttons
        statusLabel = new Label("");
        statusLabel.setPrefWidth(464);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setFont(pvzFont(18));
        statusLabel.setTextFill(Color.web(STONE_TEXT_HEX));
        statusLabel.setEffect(createSubtleStoneShadow());
        statusLabel.setLayoutX(171);
        statusLabel.setLayoutY(442);

        // Action Buttons Row below the gravestone using the exact chiseled stone texture
        HBox actionRow = new HBox(10);
        actionRow.setAlignment(Pos.CENTER);
        actionRow.setPrefWidth(464);
        actionRow.setLayoutX(171);
        actionRow.setLayoutY(470);

        StackPane signInBtn = createCarvedStoneButton("SIGN IN", this::handleSignIn);
        StackPane registerBtn = createCarvedStoneButton("REGISTER", this::handleRegister);
        StackPane deleteBtn = createCarvedStoneButton("DELETE ACC", this::showDeleteAccountModal);

        actionRow.getChildren().addAll(signInBtn, registerBtn, deleteBtn);

        dialogPane.getChildren().addAll(
                usernameField,
                passwordField,
                backToMenuHotspot,
                statusLabel,
                actionRow
        );

        rootStack.getChildren().add(dialogPane);
        return rootStack;
    }

    // =========================================================================
    // AUTHENTICATION HANDLERS
    // =========================================================================
    private void handleSignIn() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            SoundManager.playSfx("buzzer");
            setStatus("ENTER BOTH USERNAME AND PASSWORD!", "#fca5a5");
            return;
        }

        User authenticated = userManager.login(user, pass);
        if (authenticated != null) {
            SoundManager.playSfx("points");
            if (authenticated.getRole() == Role.ADMIN) {
                app.showAdmin(authenticated);
            } else {
                app.showMenu(authenticated);
            }
        } else {
            SoundManager.playSfx("buzzer");
            setStatus("INVALID USERNAME OR PASSWORD!", "#fca5a5");
        }
    }

    private void handleRegister() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            SoundManager.playSfx("buzzer");
            setStatus("TYPE A NEW USERNAME & PASSWORD FIRST!", "#fca5a5");
            return;
        }

        boolean created = userManager.register(user, pass);
        if (created) {
            SoundManager.playSfx("points");
            setStatus("ACCOUNT CREATED! CLICK SIGN IN TO PLAY.", "#bbf7d0");
        } else {
            SoundManager.playSfx("buzzer");
            setStatus("USERNAME ALREADY EXISTS!", "#fca5a5");
        }
    }

    // =========================================================================
    // DELETE ACCOUNT POPUP (USES deleteacc.png)
    // =========================================================================
    private void showDeleteAccountModal() {
        SoundManager.playSfx("points");

        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.68);");

        Pane modalPane = new Pane();
        modalPane.setPrefSize(680, 510);
        modalPane.setMaxSize(680, 510);

        Image rawDelete = loadCustomImage("deleteacc");
        if (rawDelete != null) {
            ImageView deleteBg = new ImageView(removeOuterWhiteBackground(rawDelete));
            deleteBg.setFitWidth(680);
            deleteBg.setFitHeight(510);
            deleteBg.setPreserveRatio(false);
            deleteBg.setEffect(new DropShadow(24, 0, 10, Color.rgb(0, 0, 0, 0.85)));
            modalPane.getChildren().add(deleteBg);
        } else {
            Region fallbackBox = new Region();
            fallbackBox.setPrefSize(380, 240);
            fallbackBox.setLayoutX(150);
            fallbackBox.setLayoutY(140);
            fallbackBox.setStyle(
                    "-fx-background-color: #656984; -fx-border-color: #323547; -fx-border-width: 4;" +
                    "-fx-background-radius: 18; -fx-border-radius: 18;"
            );
            modalPane.getChildren().add(fallbackBox);
        }

        VBox confirmBox = new VBox(5);
        confirmBox.setAlignment(Pos.CENTER);
        confirmBox.setLayoutX(182);
        confirmBox.setLayoutY(176);
        confirmBox.setPrefSize(322, 132);

        Label warnLbl = new Label("PERMANENTLY DELETE ACCOUNT?");
        warnLbl.setFont(pvzFont(17));
        warnLbl.setTextFill(Color.web(STONE_TEXT_HEX));
        warnLbl.setTextAlignment(TextAlignment.CENTER);
        warnLbl.setEffect(createSubtleStoneShadow());

        TextField delUserField = new TextField(usernameField.getText().trim());
        delUserField.setPromptText("CONFIRM USERNAME");
        delUserField.setAlignment(Pos.CENTER);
        delUserField.setMaxWidth(260);
        delUserField.setFont(pvzFont(16));
        delUserField.setStyle(
                "-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: " + STONE_TEXT_HEX + "; " +
                "-fx-prompt-text-fill: rgba(244, 245, 250, 0.85); -fx-background-radius: 6; -fx-padding: 3 8 3 8;"
        );
        delUserField.setEffect(createSubtleStoneShadow());

        PasswordField delPassField = new PasswordField();
        delPassField.setText(passwordField.getText().trim());
        delPassField.setPromptText("CONFIRM PASSWORD");
        delPassField.setAlignment(Pos.CENTER);
        delPassField.setMaxWidth(260);
        delPassField.setFont(pvzFont(16));
        delPassField.setStyle(
                "-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: " + STONE_TEXT_HEX + "; " +
                "-fx-prompt-text-fill: rgba(244, 245, 250, 0.85); -fx-background-radius: 6; -fx-padding: 3 8 3 8;"
        );
        delPassField.setEffect(createSubtleStoneShadow());

        Label modalFeedback = new Label("");
        modalFeedback.setFont(pvzFont(14));
        modalFeedback.setTextFill(Color.web("#fca5a5"));
        modalFeedback.setEffect(createSubtleStoneShadow());

        confirmBox.getChildren().addAll(warnLbl, delUserField, delPassField, modalFeedback);

        // Built-in "CANCEL" button hotspot
        Region cancelHotspot = new Region();
        cancelHotspot.setLayoutX(175);
        cancelHotspot.setLayoutY(318);
        cancelHotspot.setPrefSize(162, 56);
        cancelHotspot.setCursor(Cursor.HAND);
        cancelHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
        cancelHotspot.setOnMouseEntered(e ->
                cancelHotspot.setStyle("-fx-background-color: rgba(255, 255, 255, 0.14); -fx-background-radius: 6;")
        );
        cancelHotspot.setOnMouseExited(e ->
                cancelHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;")
        );
        cancelHotspot.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            rootStack.getChildren().remove(overlay);
        });

        // Built-in "DELETE" button hotspot
        Region deleteHotspot = new Region();
        deleteHotspot.setLayoutX(345);
        deleteHotspot.setLayoutY(318);
        deleteHotspot.setPrefSize(164, 56);
        deleteHotspot.setCursor(Cursor.HAND);
        deleteHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
        deleteHotspot.setOnMouseEntered(e ->
                deleteHotspot.setStyle("-fx-background-color: rgba(255, 255, 255, 0.14); -fx-background-radius: 6;")
        );
        deleteHotspot.setOnMouseExited(e ->
                deleteHotspot.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;")
        );
        deleteHotspot.setOnMouseClicked(e -> {
            String u = delUserField.getText().trim();
            String p = delPassField.getText().trim();
            if (u.isEmpty() || p.isEmpty()) {
                SoundManager.playSfx("buzzer");
                modalFeedback.setText("ENTER USERNAME & PASSWORD!");
                return;
            }
            User target = userManager.login(u, p);
            if (target == null) {
                SoundManager.playSfx("buzzer");
                modalFeedback.setText("WRONG CREDENTIALS!");
                return;
            }
            if (target.getRole() == Role.ADMIN) {
                SoundManager.playSfx("buzzer");
                modalFeedback.setText("ADMIN ACCOUNT CANNOT BE DELETED!");
                return;
            }
            boolean removed = userManager.deleteUser(new User("admin", "", Role.ADMIN), u);
            if (removed) {
                SoundManager.playSfx("shovel");
                usernameField.clear();
                passwordField.clear();
                rootStack.getChildren().remove(overlay);
                setStatus("ACCOUNT '" + u.toUpperCase() + "' DELETED.", "#fca5a5");
            } else {
                SoundManager.playSfx("buzzer");
                modalFeedback.setText("COULD NOT DELETE ACCOUNT.");
            }
        });

        modalPane.getChildren().addAll(confirmBox, cancelHotspot, deleteHotspot);
        overlay.getChildren().add(modalPane);
        rootStack.getChildren().add(overlay);
    }

    // =========================================================================
    // FONT & CHISELED STONE BUTTON HELPERS
    // =========================================================================
    private String resolvePvzFontFamily() {
        String[] folders = {"fonts", "data", "images"};
        for (String folderName : folders) {
            File dir = new File(folderName);
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> {
                    String lower = name.toLowerCase();
                    return lower.endsWith(".ttf") || lower.endsWith(".otf");
                });
                if (files != null && files.length > 0) {
                    Font loaded = Font.loadFont(files[0].toURI().toString(), 24);
                    if (loaded != null && loaded.getFamily() != null) {
                        return loaded.getFamily();
                    }
                }
            }
        }
        return "Impact";
    }

    private Font pvzFont(double size) {
        return Font.font(pvzFontFamily, FontWeight.NORMAL, size);
    }

    private void styleStoneInput(TextField field) {
        field.setAlignment(Pos.CENTER);
        field.setFont(pvzFont(25));
        field.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-border-color: transparent;" +
                "-fx-padding: 0 14 0 14;" +
                "-fx-text-fill: " + STONE_TEXT_HEX + ";" +
                "-fx-prompt-text-fill: " + STONE_TEXT_HEX + ";" +
                "-fx-highlight-fill: #8d92b0;" +
                "-fx-highlight-text-fill: " + STONE_TEXT_HEX + ";"
        );
        field.setEffect(createSubtleStoneShadow());
    }

    /**
     * Builds a button using the exact hand-drawn chiseled stone slab texture sliced
     * from bgup-in.png so it matches "BACK TO MAIN MENU" in shape, cracks, and color.
     */
    private StackPane createCarvedStoneButton(String text, Runnable onClick) {
        StackPane btn = new StackPane();
        btn.setPrefSize(148, 46);
        btn.setCursor(Cursor.HAND);

        Label lbl = new Label(text);
        lbl.setFont(pvzFont(21));
        lbl.setTextFill(Color.web(STONE_TEXT_HEX));
        lbl.setEffect(createSubtleStoneShadow());

        if (stoneButtonTexture != null) {
            ImageView texView = new ImageView(stoneButtonTexture);
            texView.setFitWidth(148);
            texView.setFitHeight(46);
            texView.setEffect(new DropShadow(8, 0, 3, Color.rgb(0, 0, 0, 0.7)));

            ColorAdjust hoverBrighten = new ColorAdjust();
            hoverBrighten.setBrightness(0.14);

            btn.getChildren().addAll(texView, lbl);

            btn.setOnMouseEntered(e -> {
                texView.setEffect(hoverBrighten);
                lbl.setTextFill(Color.WHITE);
            });
            btn.setOnMouseExited(e -> {
                texView.setEffect(new DropShadow(8, 0, 3, Color.rgb(0, 0, 0, 0.7)));
                lbl.setTextFill(Color.web(STONE_TEXT_HEX));
            });
        } else {
            String base =
                    "-fx-background-color: #323547, #7f84a1, linear-gradient(to bottom, #666a85, #565a73 55%, #4a4d64);" +
                    "-fx-background-insets: 0, 2, 4 2 2 2;" +
                    "-fx-background-radius: 4, 3, 2;";
            btn.setStyle(base);
            btn.getChildren().add(lbl);
        }

        btn.setOnMouseClicked(e -> onClick.run());
        return btn;
    }

    /**
     * Extracts the blank stone slab from bgup-in.png and performs a 3-slice
     * horizontal stitch so the chiseled left/right edges never look squished.
     */
    private Image extractStoneButtonTexture(Image rawSignIn, int targetW, int targetH) {
        int imgW = (int) rawSignIn.getWidth();
        int imgH = (int) rawSignIn.getHeight();
        PixelReader reader = rawSignIn.getPixelReader();
        if (reader == null || imgW < 100 || imgH < 100) return null;

        int cropX = (int) Math.round(imgW * 0.298);
        int cropY = (int) Math.round(imgH * 0.319);
        int cropW = Math.min((int) Math.round(imgW * 0.464), imgW - cropX);
        int cropH = Math.min((int) Math.round(imgH * 0.115), imgH - cropY);
        if (cropW <= 20 || cropH <= 10) return null;

        int scaledW = Math.max(targetW, (int) Math.round(cropW * ((double) targetH / cropH)));
        int capW = Math.min(24, targetW / 3);

        WritableImage out = new WritableImage(targetW, targetH);
        PixelWriter writer = out.getPixelWriter();

        for (int y = 0; y < targetH; y++) {
            double origY = cropY + ((double) y / (targetH - 1.0)) * (cropH - 1.0);
            for (int x = 0; x < targetW; x++) {
                double srcScaledX;
                if (x < capW) {
                    srcScaledX = x;
                } else if (x >= targetW - capW) {
                    srcScaledX = scaledW - (targetW - x);
                } else {
                    double t = (double) (x - capW) / Math.max(1, (targetW - 2 * capW - 1));
                    srcScaledX = capW + t * (scaledW - 2 * capW - 1);
                }
                double origX = cropX + (srcScaledX / (scaledW - 1.0)) * (cropW - 1.0);
                writer.setColor(x, y, sampleBilinear(reader, origX, origY, imgW, imgH));
            }
        }
        return out;
    }

    private Color sampleBilinear(PixelReader reader, double x, double y, int maxW, int maxH) {
        int x0 = Math.max(0, Math.min(maxW - 1, (int) Math.floor(x)));
        int y0 = Math.max(0, Math.min(maxH - 1, (int) Math.floor(y)));
        int x1 = Math.max(0, Math.min(maxW - 1, x0 + 1));
        int y1 = Math.max(0, Math.min(maxH - 1, y0 + 1));

        double fx = x - x0;
        double fy = y - y0;

        Color c00 = reader.getColor(x0, y0);
        Color c10 = reader.getColor(x1, y0);
        Color c01 = reader.getColor(x0, y1);
        Color c11 = reader.getColor(x1, y1);

        double r = (c00.getRed() * (1 - fx) + c10.getRed() * fx) * (1 - fy)
                 + (c01.getRed() * (1 - fx) + c11.getRed() * fx) * fy;
        double g = (c00.getGreen() * (1 - fx) + c10.getGreen() * fx) * (1 - fy)
                 + (c01.getGreen() * (1 - fx) + c11.getGreen() * fx) * fy;
        double b = (c00.getBlue() * (1 - fx) + c10.getBlue() * fx) * (1 - fy)
                 + (c01.getBlue() * (1 - fx) + c11.getBlue() * fx) * fy;
        double a = (c00.getOpacity() * (1 - fx) + c10.getOpacity() * fx) * (1 - fy)
                 + (c01.getOpacity() * (1 - fx) + c11.getOpacity() * fx) * fy;

        return new Color(
                Math.max(0, Math.min(1, r)),
                Math.max(0, Math.min(1, g)),
                Math.max(0, Math.min(1, b)),
                Math.max(0, Math.min(1, a))
        );
    }

    private Image loadCustomImage(String baseName) {
        Image img = AssetManager.getImage(baseName);
        if (img != null) return img;
        img = AssetManager.getImage(baseName.replace("-", ""));
        if (img != null) return img;

        File direct = new File("images/" + baseName + ".png");
        if (direct.exists()) {
            return new Image(direct.toURI().toString());
        }
        return null;
    }

    private Image removeOuterWhiteBackground(Image src) {
        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        PixelReader reader = src.getPixelReader();
        if (reader == null) return src;

        WritableImage out = new WritableImage(w, h);
        PixelWriter writer = out.getPixelWriter();

        boolean[][] transparent = new boolean[h][w];
        Queue<int[]> queue = new ArrayDeque<>();

        for (int x = 0; x < w; x++) {
            tryEnqueueWhite(reader, x, 0, transparent, queue);
            tryEnqueueWhite(reader, x, h - 1, transparent, queue);
        }
        for (int y = 0; y < h; y++) {
            tryEnqueueWhite(reader, 0, y, transparent, queue);
            tryEnqueueWhite(reader, w - 1, y, transparent, queue);
        }

        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int i = 0; i < 4; i++) {
                int nx = p[0] + dx[i];
                int ny = p[1] + dy[i];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && !transparent[ny][nx]) {
                    tryEnqueueWhite(reader, nx, ny, transparent, queue);
                }
            }
        }

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (transparent[y][x]) {
                    writer.setColor(x, y, Color.TRANSPARENT);
                } else {
                    writer.setColor(x, y, reader.getColor(x, y));
                }
            }
        }
        return out;
    }

    private void tryEnqueueWhite(PixelReader reader, int x, int y, boolean[][] visited, Queue<int[]> queue) {
        Color c = reader.getColor(x, y);
        if (c.getOpacity() < 0.1 || (c.getRed() > 0.90 && c.getGreen() > 0.90 && c.getBlue() > 0.90)) {
            visited[y][x] = true;
            queue.add(new int[]{x, y});
        }
    }

    private void setStatus(String msg, String hexColor) {
        statusLabel.setText(msg);
        statusLabel.setTextFill(Color.web(hexColor));
        statusLabel.setEffect(createSubtleStoneShadow());
    }

    private DropShadow createSubtleStoneShadow() {
        DropShadow ds = new DropShadow();
        ds.setColor(Color.rgb(32, 35, 50, 0.85));
        ds.setRadius(1.2);
        ds.setSpread(0.0);
        ds.setOffsetX(0.0);
        ds.setOffsetY(1.5);
        return ds;
    }
}