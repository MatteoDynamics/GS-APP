package pl.pwr.groundstation.ui;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;

public class DetachableTabPane extends TabPane {

    private static final DataFormat TAB_DATA_FORMAT = new DataFormat("application/x-java-detached-tab");

    private static Tab draggingTab = null;

    private static boolean dropAccepted = false;

    private static final ObservableList<DetachableTabPane> allPanes = FXCollections.observableArrayList();

    private static final String PROP_IS_DETACHED_WINDOW = "isDetachedWindow";

    private static final String PROP_DETACHED_STAGE = "detachedStage";

    public DetachableTabPane() {
        super();

        // 1) Register this instance in the global list
        allPanes.add(this);

        // 2) When the skin becomes non‐null (i.e. internal ".tab" nodes exist), install tab‐header handlers
        skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                // Wait until the TabPane’s skin has painted its headers
                Platform.runLater(this::installDragHandlersOnTabs);
            }
        });

        // 3) If tabs are added/removed dynamically at runtime, re‐install handlers next pulse
        getTabs().addListener((ListChangeListener<Tab>) change -> {
            Platform.runLater(this::installDragHandlersOnTabs);
        });

        // 4) Install drag‐over / drag‐dropped on the TabPane itself, so it can accept reattaching tabs
        installPaneDragHandlers();
    }

    private void installPaneDragHandlers() {
        // a) onDragOver: if our Dragboard has the TAB_DATA_FORMAT and the draggedTab is not already in this pane,
        //    then accept a MOVE.
        this.setOnDragOver(event -> {
            Dragboard db = event.getDragboard();
            if (db != null
                    && db.hasContent(TAB_DATA_FORMAT)
                    && draggingTab != null
                    && !getTabs().contains(draggingTab)) {
                event.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
            }
            event.consume();
        });

        // b) onDragDropped: actually remove the tab from its old parent and insert it here.
        this.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            if (db != null && db.hasContent(TAB_DATA_FORMAT) && draggingTab != null) {
                // 1) Remove from old parent
                TabPane oldParent = draggingTab.getTabPane();
                if (oldParent != null) {
                    oldParent.getTabs().remove(draggingTab);

                    // 2) If that old parent is now empty AND was a detached window, close its Stage
                    if (oldParent.getTabs().isEmpty()
                            && Boolean.TRUE.equals(oldParent.getProperties().get(PROP_IS_DETACHED_WINDOW))) {
                        Stage oldStage = (Stage) oldParent.getProperties().get(PROP_DETACHED_STAGE);
                        if (oldStage != null) {
                            oldStage.close();
                        }
                    }
                }

                // 3) Add to THIS pane
                getTabs().add(draggingTab);
                getSelectionModel().select(draggingTab);

                dropAccepted = true;
                event.setDropCompleted(true);
            } else {
                event.setDropCompleted(false);
            }
            event.consume();
        });
    }

    private void installDragHandlersOnTabs() {
        for (Node tabHeader : lookupAll(".tab")) {
            // Check style class just to be sure
            if (!tabHeader.getStyleClass().contains("tab")) {
                continue;
            }

            // Avoid double‐installing
            if (Boolean.TRUE.equals(tabHeader.getProperties().get("detachable-handler-installed"))) {
                continue;
            }
            tabHeader.getProperties().put("detachable-handler-installed", Boolean.TRUE);

            // 1) When user drags the tab header, start the DnD gesture
            tabHeader.setOnDragDetected(createDragDetectedHandler(tabHeader));

            // 2) When that drag is done, decide “reattach” vs “detach”
            tabHeader.setOnDragDone(createDragDoneHandler(tabHeader));
        }
    }

    private EventHandler<MouseEvent> createDragDetectedHandler(Node tabHeader) {
        return event -> {
            Tab associatedTab = findTabForHeader(tabHeader);
            if (associatedTab == null) {
                return;
            }

            // 1) Record which Tab is being dragged
            draggingTab = associatedTab;
            dropAccepted = false; // reset for this drag‐cycle

            // 2) Start a MOVE‐type Dragboard; only need a “marker” in the clipboard
            Dragboard db = tabHeader.startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(TAB_DATA_FORMAT, associatedTab.getText());
            db.setContent(content);

            event.consume();
        };
    }

    private EventHandler<DragEvent> createDragDoneHandler(Node tabHeader) {
        return event -> {
            Dragboard db = event.getDragboard();
            if (db == null || !db.hasContent(TAB_DATA_FORMAT)) {
                cleanupDragState();
                return;
            }


            Tab draggedTab = findTabForHeader(tabHeader);
            if (draggedTab == null) {
                cleanupDragState();
                return;
            }

            if (!dropAccepted) {
                detachTabToNewWindow(draggedTab);
            }

            cleanupDragState();
            event.consume();
        };
    }

    private void cleanupDragState() {
        draggingTab = null;
        dropAccepted = false;
    }

    private void detachTabToNewWindow(Tab tabToDetach) {
        if (tabToDetach == null) return;

        // 1) Remove from old parent
        TabPane oldParent = tabToDetach.getTabPane();
        if (oldParent != null) {
            oldParent.getTabs().remove(tabToDetach);

            // If that old parent is now empty and was a detached window, close it
            if (oldParent.getTabs().isEmpty()
                    && Boolean.TRUE.equals(oldParent.getProperties().get(PROP_IS_DETACHED_WINDOW))) {
                Stage oldStage = (Stage) oldParent.getProperties().get(PROP_DETACHED_STAGE);
                if (oldStage != null) {
                    oldStage.close();
                }
            }
        }

        // 2) Create a brand‐new DetachableTabPane for the new window
        DetachableTabPane newPane = new DetachableTabPane();
        newPane.getTabs().add(tabToDetach);
        newPane.getSelectionModel().select(tabToDetach);

        // 3) Build a Scene/Stage around it
        BorderPane root = new BorderPane(newPane);
        Scene scene = new Scene(root, 600, 400);
        scene.getStylesheets().add(
                getClass().getResource("/css/dark-theme.css").toExternalForm()
        );
        Stage newStage = new Stage();
        newStage.setScene(scene);
        newStage.setTitle(tabToDetach.getText());

        // 4) Mark newPane as “detached” and store its Stage
        newPane.getProperties().put(PROP_IS_DETACHED_WINDOW, Boolean.TRUE);
        newPane.getProperties().put(PROP_DETACHED_STAGE, newStage);

        // 5) When the user manually closes this Stage, return any remaining tabs into the main pane.
        newStage.setOnCloseRequest(createWindowCloseHandler(newPane, newStage));

        newStage.show();
    }

    private EventHandler<WindowEvent> createWindowCloseHandler(DetachableTabPane closingPane, Stage closingStage) {
        return event -> {

            List<Tab> tabsToReturn = new ArrayList<>(closingPane.getTabs());

            if (!tabsToReturn.isEmpty()) {

                DetachableTabPane mainPane = findPrimaryPane();
                if (mainPane != null) {
                    for (Tab t : tabsToReturn) {

                        closingPane.getTabs().remove(t);
                        mainPane.getTabs().add(t);
                    }

                    mainPane.getSelectionModel().select(tabsToReturn.get(0));
                }
            }


            allPanes.remove(closingPane);


        };
    }

    private DetachableTabPane findPrimaryPane() {
        for (DetachableTabPane pane : allPanes) {
            Object isDetachedObj = pane.getProperties().get(PROP_IS_DETACHED_WINDOW);
            boolean isDetached = (isDetachedObj instanceof Boolean) && ((Boolean) isDetachedObj);
            if (!isDetached) {
                return pane;
            }
        }
        return null;
    }

    private Tab findTabForHeader(Node headerNode) {
        for (Tab t : getTabs()) {
            if (t.getText() == null) continue;

            Node maybeLabel = headerNode.lookup(".tab-label");
            if (maybeLabel instanceof Label) {
                Label label = (Label) maybeLabel;
                if (t.getText().equals(label.getText())) {
                    return t;
                }
            }

            if (headerNode.toString().contains(t.getText())) {
                return t;
            }
        }
        return null;
    }
}
