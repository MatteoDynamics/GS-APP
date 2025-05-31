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

/**
 * A TabPane subclass that supports:
 *
 *  1. Drag‐out (detach) — a tab can be dragged off into its own window.
 *  2. Drag‐back (reattach) — a tab can be dragged back into any existing DetachableTabPane.
 *  3. Auto‐close empty windows — if a detached window loses its last tab, it closes.
 *  4. “Return on close” — if the user manually closes a detached window, any tabs still in it are moved
 *     back into the original/main DetachableTabPane.
 *
 * Usage in FXML:
 *   1) Add at the top:
 *      <?import pl.pwr.groundstation.ui.DetachableTabPane?>
 *   2) Replace your <TabPane> … </TabPane> with <DetachableTabPane> … </DetachableTabPane>.
 */
public class DetachableTabPane extends TabPane {

    /** Marker DataFormat for our drag‐and‐drop. */
    private static final DataFormat TAB_DATA_FORMAT = new DataFormat("application/x-java-detached-tab");

    /** Holds the Tab currently being dragged (if any). */
    private static Tab draggingTab = null;

    /** True if any DetachableTabPane accepted the drop for the current drag. */
    private static boolean dropAccepted = false;

    /** A list of all DetachableTabPane instances (both main window and any detached windows). */
    private static final ObservableList<DetachableTabPane> allPanes = FXCollections.observableArrayList();

    /** Property key: marks this pane as “in a separate Stage.” */
    private static final String PROP_IS_DETACHED_WINDOW = "isDetachedWindow";

    /** Property key: stores the Stage that this pane lives in (if detached). */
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

    /**
     * Each DetachableTabPane must be able to accept a tab being dragged onto it.
     * If a tab is dropped here, we reattach it to THIS pane.
     * If the tab’s old parent was a detached window (and now empty), we close that window.
     */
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

    /**
     * After the TabPane’s skin is applied, its internal ".tab" header nodes exist in the scene graph.
     * We find each header node and install two handlers:
     *
     *   1) onDragDetected on the header → record which Tab is being dragged, start Dragboard
     *   2) onDragDone on the header → if no pane accepted the drop, detach into new window
     */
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

    /**
     * Called on a MouseEvent whenever user presses & moves on a tab header.
     * We identify which Tab is being dragged, store it in 'draggingTab', and start a MOVE dragboard.
     */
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

    /**
     * Called when the drag gesture ends (user releases the mouse). JavaFX fires a DragDone event
     * on the source node (tabHeader). If no DetachableTabPane accepted this drop (dropAccepted == false),
     * we detach that Tab into a brand‐new window.
     */
    private EventHandler<DragEvent> createDragDoneHandler(Node tabHeader) {
        return event -> {
            Dragboard db = event.getDragboard();
            if (db == null || !db.hasContent(TAB_DATA_FORMAT)) {
                cleanupDragState();
                return;
            }

            // Which Tab was being dragged?
            Tab draggedTab = findTabForHeader(tabHeader);
            if (draggedTab == null) {
                cleanupDragState();
                return;
            }

            // If no pane ever accepted the drop, spawn a new window (detach).
            if (!dropAccepted) {
                detachTabToNewWindow(draggedTab);
            }

            cleanupDragState();
            event.consume();
        };
    }

    /** Reset static drag state after each drag‐cycle. */
    private void cleanupDragState() {
        draggingTab = null;
        dropAccepted = false;
    }

    /**
     * “Detach” the given Tab into its own Stage:
     *  1) Remove it from its current parent (if still present).
     *     • If that parent becomes empty and was itself a detached window, close its Stage.
     *  2) Create a new DetachableTabPane, add the tab to it.
     *  3) Put that pane into a new Stage, mark it as a detached window, and show it.
     *  4) Install an onCloseRequest on that Stage so that if the user manually closes it,
     *     any tabs still inside will be returned to the main pane before the window actually closes.
     */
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

    /**
     * Returns an EventHandler for the Stage’s onCloseRequest. When the user clicks “X” on a detached window,
     * we take any tabs still in that window’s pane and move them back to the “primary/main” DetachableTabPane
     * (typically, the first one that is not marked as ‘detached’). Then we allow the Stage to actually close.
     */
    private EventHandler<WindowEvent> createWindowCloseHandler(DetachableTabPane closingPane, Stage closingStage) {
        return event -> {
            // 1) Collect all tabs still in this closingPane
            List<Tab> tabsToReturn = new ArrayList<>(closingPane.getTabs());

            if (!tabsToReturn.isEmpty()) {
                // 2) Find the “main” DetachableTabPane:
                //    the first instance in allPanes that is not marked as a detached window.
                DetachableTabPane mainPane = findPrimaryPane();
                if (mainPane != null) {
                    for (Tab t : tabsToReturn) {
                        // Remove from closingPane and add to mainPane
                        closingPane.getTabs().remove(t);
                        mainPane.getTabs().add(t);
                    }
                    // Select the first of those returned tabs
                    mainPane.getSelectionModel().select(tabsToReturn.get(0));
                }
            }

            // 3) Cleanup: remove this pane from the global registry
            allPanes.remove(closingPane);

            // After this handler returns, JavaFX will close the Stage automatically.
        };
    }

    /**
     * Find a “primary” DetachableTabPane to return tabs into. We define “primary” as any pane
     * in the global allPanes list that is NOT marked as a detached window. In a typical app,
     * that will be the main window’s pane. If everything is detached (unlikely), we just return null.
     */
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

    /**
     * Given a header‐node (".tab"), find which Tab it represents. We look for a Label inside
     * with style class ".tab-label" whose text matches the Tab’s text. If found, return that Tab.
     * Otherwise, fall back to string‐matching on headerNode.toString().
     */
    private Tab findTabForHeader(Node headerNode) {
        for (Tab t : getTabs()) {
            if (t.getText() == null) continue;

            // 1) Look for a child Label with style class ".tab-label"
            Node maybeLabel = headerNode.lookup(".tab-label");
            if (maybeLabel instanceof Label) {
                Label label = (Label) maybeLabel;
                if (t.getText().equals(label.getText())) {
                    return t;
                }
            }

            // 2) Fallback: check toString()
            if (headerNode.toString().contains(t.getText())) {
                return t;
            }
        }
        return null;
    }
}
