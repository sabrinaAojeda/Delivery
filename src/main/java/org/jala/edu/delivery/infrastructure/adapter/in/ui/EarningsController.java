package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Callback;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.in.FilterCourierEarningsByDateRangeQuery;
import org.jala.edu.delivery.application.port.in.GenerateCommissionPdfCommand;
import org.jala.edu.delivery.application.port.in.GetCourierCommissionHistoryQuery;
import org.jala.edu.delivery.application.port.in.GetOrderCommissionBreakdownQuery;
import org.jala.edu.delivery.application.usecase.FilterCourierEarningsByDateRangeUseCase;
import org.jala.edu.delivery.application.usecase.GenerateCommissionPdfUseCase;
import org.jala.edu.delivery.application.usecase.GetCourierCommissionHistoryUseCase;
import org.jala.edu.delivery.application.usecase.GetOrderCommissionBreakdownUseCase;
import org.jala.edu.delivery.application.usecase.GetRepartidorEarningsUseCase;
import org.jala.edu.delivery.domain.CommissionBreakdown;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.EarningsSummary;
import org.jala.edu.delivery.domain.EmptyCommissionHistoryException;
import org.jala.edu.delivery.domain.FilteredEarningsResult;
import org.jala.edu.delivery.domain.InvalidDateRangeException;
import org.jala.edu.delivery.domain.OrderNotDeliveredException;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.domain.PdfGenerationException;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.infrastructure.adapter.out.pdf.PdfBoxGeneratorAdapter;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryCommissionHistoryAdapter;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryOrderAdapter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class EarningsController {

    private static final String DEFAULT_COURIER_ID = "REP-001";
    private static final double DEFAULT_BAR_TOTAL_WIDTH = 780.0;
    public static final String EMPTY_HISTORY_MESSAGE =
            "Aún no tienes comisiones registradas en tu historial";
    public static final String EMPTY_FILTER_PERIOD_MESSAGE =
            "No se encontraron entregas en el periodo seleccionado";
    public static final String INVALID_DATE_RANGE_MESSAGE =
            InvalidDateRangeException.END_DATE_BEFORE_START_DATE_MESSAGE;
    public static final String FUTURE_DATE_MESSAGE =
            InvalidDateRangeException.FUTURE_DATE_NOT_ALLOWED_MESSAGE;
    public static final String PDF_INVALID_DATE_RANGE_MESSAGE =
            "La fecha inicial no puede ser mayor que la fecha final.";
    public static final String PDF_EMPTY_PERIOD_MESSAGE =
            "No hay ganancias registradas en este período.";
    public static final String PDF_GENERATION_ERROR_MESSAGE =
            "Hubo un problema al generar el PDF. Intente nuevamente.";
    public static final String PDF_DOWNLOAD_SUCCESS_MESSAGE =
            "Descarga exitosa";
    public static final String PDF_GENERATED_SUCCESS_MESSAGE =
            PDF_DOWNLOAD_SUCCESS_MESSAGE;
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FILE_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    public record CourierOption(String courierId, String displayName) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    @FXML
    private Label lblTotalEarnings;

    @FXML
    private Label lblDeliveriesCount;

    @FXML
    private Label lblStatusMessage;

    @FXML
    private Label lblErrorMessage;

    @FXML
    private ComboBox<CourierOption> cmbCourierSelector;

    @FXML
    private DatePicker dpStartDate;

    @FXML
    private DatePicker dpEndDate;

    @FXML
    private Button btnApplyFilter;

    @FXML
    private Button btnClearFilter;

    @FXML
    private Button btnDownloadPdf;

    @FXML
    private ProgressIndicator progressDownloadPdf;

    @FXML
    private TableView<CommissionHistoryItem> tblCommissionHistory;

    @FXML
    private TableColumn<CommissionHistoryItem, String> colOrderId;

    @FXML
    private TableColumn<CommissionHistoryItem, String> colDeliveredAt;

    @FXML
    private TableColumn<CommissionHistoryItem, String> colCommissionAmount;

    @FXML
    private TableColumn<CommissionHistoryItem, String> colPaymentStatus;

    @FXML
    private VBox vboxBreakdownPanel;

    @FXML
    private Label lblBreakdownOrderId;

    @FXML
    private Label lblBreakdownTotal;

    @FXML
    private Label lblBaseFareAmount;

    @FXML
    private Label lblBaseFarePercentage;

    @FXML
    private Label lblTipsAmount;

    @FXML
    private Label lblTipsPercentage;

    @FXML
    private Label lblAttendanceBonusAmount;

    @FXML
    private Label lblAttendanceBonusPercentage;

    @FXML
    private HBox hboxPercentageBar;

    @FXML
    private Region barBaseFareSegment;

    @FXML
    private Region barTipsSegment;

    @FXML
    private Region barAttendanceBonusSegment;

    @FXML
    private Label lblPercentageBarSummary;

    private final GetRepartidorEarningsUseCase getRepartidorEarningsUseCase;
    private final GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase;
    private final FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase;
    private final GetOrderCommissionBreakdownUseCase getOrderCommissionBreakdownUseCase;
    private final GenerateCommissionPdfUseCase generateCommissionPdfUseCase;
    private final CourierRepositoryPort courierRepositoryPort;
    private String currentRepartidorId = DEFAULT_COURIER_ID;
    private boolean updatingCourierSelector = false;

    public EarningsController() {
        this(
                new GetRepartidorEarningsUseCase(new InMemoryOrderAdapter()),
                new GetCourierCommissionHistoryUseCase(new InMemoryCommissionHistoryAdapter()),
                new FilterCourierEarningsByDateRangeUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GetOrderCommissionBreakdownUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GenerateCommissionPdfUseCase(
                        new InMemoryCommissionHistoryAdapter(),
                        new PdfBoxGeneratorAdapter()
                ),
                (CourierRepositoryPort) null
        );
    }

    public EarningsController(GetRepartidorEarningsUseCase getRepartidorEarningsUseCase) {
        this(
                getRepartidorEarningsUseCase,
                new GetCourierCommissionHistoryUseCase(new InMemoryCommissionHistoryAdapter()),
                new FilterCourierEarningsByDateRangeUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GetOrderCommissionBreakdownUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GenerateCommissionPdfUseCase(
                        new InMemoryCommissionHistoryAdapter(),
                        new PdfBoxGeneratorAdapter()
                ),
                (CourierRepositoryPort) null
        );
    }

    public EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase
    ) {
        this(
                getRepartidorEarningsUseCase,
                getCourierCommissionHistoryUseCase,
                new FilterCourierEarningsByDateRangeUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GetOrderCommissionBreakdownUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GenerateCommissionPdfUseCase(
                        new InMemoryCommissionHistoryAdapter(),
                        new PdfBoxGeneratorAdapter()
                ),
                (CourierRepositoryPort) null
        );
    }

    public EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase,
            FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase
    ) {
        this(
                getRepartidorEarningsUseCase,
                getCourierCommissionHistoryUseCase,
                filterCourierEarningsByDateRangeUseCase,
                new GetOrderCommissionBreakdownUseCase(
                        new InMemoryOrderAdapter(),
                        new InMemoryCommissionHistoryAdapter()
                ),
                new GenerateCommissionPdfUseCase(
                        new InMemoryCommissionHistoryAdapter(),
                        new PdfBoxGeneratorAdapter()
                ),
                (CourierRepositoryPort) null
        );
    }

    public EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase,
            FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase,
            GetOrderCommissionBreakdownUseCase getOrderCommissionBreakdownUseCase
    ) {
        this(
                getRepartidorEarningsUseCase,
                getCourierCommissionHistoryUseCase,
                filterCourierEarningsByDateRangeUseCase,
                getOrderCommissionBreakdownUseCase,
                new GenerateCommissionPdfUseCase(
                        new InMemoryCommissionHistoryAdapter(),
                        new PdfBoxGeneratorAdapter()
                ),
                (CourierRepositoryPort) null
        );
    }

    public EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase,
            FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase,
            GetOrderCommissionBreakdownUseCase getOrderCommissionBreakdownUseCase,
            GenerateCommissionPdfUseCase generateCommissionPdfUseCase
    ) {
        this(
                getRepartidorEarningsUseCase,
                getCourierCommissionHistoryUseCase,
                filterCourierEarningsByDateRangeUseCase,
                getOrderCommissionBreakdownUseCase,
                generateCommissionPdfUseCase,
                (CourierRepositoryPort) null
        );
    }

    @Autowired
    public EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase,
            FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase,
            GetOrderCommissionBreakdownUseCase getOrderCommissionBreakdownUseCase,
            GenerateCommissionPdfUseCase generateCommissionPdfUseCase,
            ObjectProvider<CourierRepositoryPort> courierRepositoryPortProvider
    ) {
        this(
                getRepartidorEarningsUseCase,
                getCourierCommissionHistoryUseCase,
                filterCourierEarningsByDateRangeUseCase,
                getOrderCommissionBreakdownUseCase,
                generateCommissionPdfUseCase,
                courierRepositoryPortProvider != null ? courierRepositoryPortProvider.getIfAvailable() : null
        );
    }

    private EarningsController(
            GetRepartidorEarningsUseCase getRepartidorEarningsUseCase,
            GetCourierCommissionHistoryUseCase getCourierCommissionHistoryUseCase,
            FilterCourierEarningsByDateRangeUseCase filterCourierEarningsByDateRangeUseCase,
            GetOrderCommissionBreakdownUseCase getOrderCommissionBreakdownUseCase,
            GenerateCommissionPdfUseCase generateCommissionPdfUseCase,
            CourierRepositoryPort courierRepositoryPort
    ) {
        this.getRepartidorEarningsUseCase = getRepartidorEarningsUseCase;
        this.getCourierCommissionHistoryUseCase = getCourierCommissionHistoryUseCase;
        this.filterCourierEarningsByDateRangeUseCase = filterCourierEarningsByDateRangeUseCase;
        this.getOrderCommissionBreakdownUseCase = getOrderCommissionBreakdownUseCase;
        this.generateCommissionPdfUseCase = generateCommissionPdfUseCase;
        this.courierRepositoryPort = courierRepositoryPort;
    }

    @FXML
    public void initialize() {
        configureDatePickers();
        configureHistoryTableColumns();
        configureCourierSelector();
        loadEarningsForRepartidor(currentRepartidorId);
    }

    private void configureCourierSelector() {
        List<CourierOption> options = buildCourierOptions();
        if (!options.isEmpty()) {
            this.currentRepartidorId = options.getFirst().courierId();
        }
        if (cmbCourierSelector == null) {
            return;
        }
        updatingCourierSelector = true;
        try {
            cmbCourierSelector.setItems(FXCollections.observableArrayList(options));
            if (!options.isEmpty()) {
                cmbCourierSelector.getSelectionModel().selectFirst();
            }
        } finally {
            updatingCourierSelector = false;
        }
    }

    public List<CourierOption> buildCourierOptions() {
        List<CourierOption> options = new ArrayList<>();
        Set<String> seenIds = new LinkedHashSet<>();

        if (courierRepositoryPort != null) {
            for (Courier courier : courierRepositoryPort.findAll()) {
                if (courier == null || courier.getId() == null) {
                    continue;
                }
                String id = courier.getId().toString();
                if (seenIds.add(id)) {
                    options.add(new CourierOption(id, formatCourierDisplayName(courier)));
                }
            }
        }

        if (seenIds.add("REP-001")) {
            options.add(new CourierOption("REP-001", "REP-001 - Repartidor Demo (Con entregas completadas)"));
        }
        if (seenIds.add("REP-002")) {
            options.add(new CourierOption("REP-002", "REP-002 - Repartidor Demo (Sin entregas)"));
        }
        return options;
    }

    private String formatCourierDisplayName(Courier courier) {
        String id = courier.getId().toString();
        String shortId = id.length() > 8 ? id.substring(0, 8) + "..." : id;
        String namePart = (courier.getFullName() != null && !courier.getFullName().isBlank())
                ? courier.getFullName().trim() + " "
                : "Repartidor " + shortId + " ";
        String vehiclePart = courier.getVehicleType() != null ? courier.getVehicleType().name() : "";
        String platePart = (courier.getLicensePlate() != null && !courier.getLicensePlate().isBlank())
                ? " - " + courier.getLicensePlate().trim()
                : "";
        String statusPart = courier.getAvailabilityStatus() != null
                ? " [" + courier.getAvailabilityStatus().name() + "]"
                : "";
        return namePart + "(" + vehiclePart + platePart + ")" + statusPart + " | ID: " + id;
    }

    private String resolveCurrentCourierName() {
        if (courierRepositoryPort != null) {
            for (Courier courier : courierRepositoryPort.findAll()) {
                if (courier != null && courier.getId() != null
                        && courier.getId().toString().equals(currentRepartidorId)
                        && courier.getFullName() != null
                        && !courier.getFullName().isBlank()) {
                    return courier.getFullName().trim();
                }
            }
        }
        if (cmbCourierSelector != null && cmbCourierSelector.getSelectionModel().getSelectedItem() != null) {
            CourierOption selected = cmbCourierSelector.getSelectionModel().getSelectedItem();
            if (selected.displayName() != null && !selected.displayName().isBlank()) {
                return selected.displayName().trim();
            }
        }
        return currentRepartidorId;
    }

    @FXML
    public void onCourierSelected(ActionEvent event) {
        if (updatingCourierSelector || cmbCourierSelector == null) {
            return;
        }
        CourierOption selected = cmbCourierSelector.getSelectionModel().getSelectedItem();
        if (selected == null || selected.courierId() == null || selected.courierId().isBlank()) {
            return;
        }
        this.currentRepartidorId = selected.courierId();
        LocalDate startDate = dpStartDate != null ? dpStartDate.getValue() : null;
        LocalDate endDate = dpEndDate != null ? dpEndDate.getValue() : null;
        if (startDate != null || endDate != null) {
            applyDateFilter(startDate, endDate);
        } else {
            loadEarningsForRepartidor(this.currentRepartidorId);
        }
    }

    private void configureDatePickers() {
        Callback<DatePicker, DateCell> futureDateDisabler = picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (item != null && item.isAfter(LocalDate.now())) {
                    setDisable(true);
                    setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #94A3B8;");
                }
            }
        };

        if (dpStartDate != null) {
            dpStartDate.setDayCellFactory(futureDateDisabler);
        }
        if (dpEndDate != null) {
            dpEndDate.setDayCellFactory(futureDateDisabler);
        }
    }

    private void configureHistoryTableColumns() {
        if (tblCommissionHistory == null) {
            return;
        }
        tblCommissionHistory.setPlaceholder(new Label(EMPTY_HISTORY_MESSAGE));
        tblCommissionHistory.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        colOrderId.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().orderId()));
        colDeliveredAt.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().deliveredAt().format(DATE_TIME_FORMATTER)));
        colCommissionAmount.setCellValueFactory(cell ->
                new SimpleStringProperty(formatCurrency(cell.getValue().commissionAmount())));
        colPaymentStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().paymentStatusLabel()));

        tblCommissionHistory.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldSelection, newSelection) -> {
                    if (newSelection != null) {
                        showBreakdownForOrder(newSelection.orderId());
                    }
                }
        );
    }

    @FXML
    public void onApplyFilter(ActionEvent event) {
        LocalDate startDate = dpStartDate != null ? dpStartDate.getValue() : null;
        LocalDate endDate = dpEndDate != null ? dpEndDate.getValue() : null;
        applyDateFilter(startDate, endDate);
    }

    public void applyDateFilter(LocalDate startDate, LocalDate endDate) {
        if (startDate == null && endDate == null) {
            hideErrorMessage();
            loadEarningsForRepartidor(currentRepartidorId);
            return;
        }

        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.of(1970, 1, 1);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now();

        try {
            FilterCourierEarningsByDateRangeQuery query = new FilterCourierEarningsByDateRangeQuery(
                    currentRepartidorId,
                    effectiveStart,
                    effectiveEnd
            );
            FilteredEarningsResult result = filterCourierEarningsByDateRangeUseCase.execute(query);
            hideErrorMessage();
            renderFilteredResult(result, effectiveStart, effectiveEnd);
        } catch (InvalidDateRangeException exception) {
            showErrorMessage(exception.getMessage());
        }
    }

    @FXML
    public void onClearFilter(ActionEvent event) {
        clearDateFilter();
    }

    public void clearDateFilter() {
        if (dpStartDate != null) {
            dpStartDate.setValue(null);
        }
        if (dpEndDate != null) {
            dpEndDate.setValue(null);
        }
        hideErrorMessage();
        if (tblCommissionHistory != null) {
            tblCommissionHistory.setPlaceholder(new Label(EMPTY_HISTORY_MESSAGE));
        }
        loadEarningsForRepartidor(currentRepartidorId);
    }

    public void loadEarningsForRepartidor(String repartidorId) {
        this.currentRepartidorId = repartidorId;
        hideErrorMessage();

        EarningsSummary summary = getRepartidorEarningsUseCase.execute(repartidorId);
        List<CommissionHistoryItem> history = getCourierCommissionHistoryUseCase.execute(
                new GetCourierCommissionHistoryQuery(repartidorId)
        );

        if (lblTotalEarnings != null) {
            lblTotalEarnings.setText(formatCurrency(summary.totalEarnings()));
        }
        if (lblDeliveriesCount != null) {
            lblDeliveriesCount.setText(String.valueOf(summary.completedDeliveriesCount()));
        }

        CommissionHistoryItem firstPaidItem = history.stream()
                .filter(item -> item.paymentStatus() == PaymentStatus.PAID)
                .findFirst()
                .orElse(null);

        if (tblCommissionHistory != null) {
            tblCommissionHistory.setPlaceholder(new Label(EMPTY_HISTORY_MESSAGE));
            tblCommissionHistory.setItems(FXCollections.observableArrayList(history));
            if (firstPaidItem != null) {
                tblCommissionHistory.getSelectionModel().select(firstPaidItem);
            } else {
                tblCommissionHistory.getSelectionModel().clearSelection();
                hideBreakdownPanel();
            }
        } else if (firstPaidItem != null) {
            showBreakdownForOrder(firstPaidItem.orderId());
        } else {
            hideBreakdownPanel();
        }

        if (lblStatusMessage != null) {
            if (history.isEmpty()) {
                lblStatusMessage.setText(EMPTY_HISTORY_MESSAGE);
            } else {
                lblStatusMessage.setText(
                        "Historial de comisiones de " + repartidorId + " (ordenado del más reciente al más antiguo)."
                );
            }
        }
        if (btnDownloadPdf != null) {
            btnDownloadPdf.setDisable(false);
        }
    }

    public String buildDefaultPdfFileName(String courierId, LocalDate startDate, LocalDate endDate) {
        LocalDate effectiveStart = startDate != null ? startDate : resolveEarliestLoadedDate();
        LocalDate effectiveEnd = endDate != null ? endDate : resolveLatestLoadedDate();
        String startToken = effectiveStart.format(FILE_DATE_FORMATTER);
        String endToken = effectiveEnd.format(FILE_DATE_FORMATTER);
        return "Resumen_Ganancias_" + courierId + "_" + startToken + "_" + endToken + ".pdf";
    }

    private LocalDate resolveEarliestLoadedDate() {
        if (tblCommissionHistory != null && tblCommissionHistory.getItems() != null
                && !tblCommissionHistory.getItems().isEmpty()) {
            return tblCommissionHistory.getItems().stream()
                    .filter(item -> item != null && item.deliveredAt() != null)
                    .map(item -> item.deliveredAt().toLocalDate())
                    .min(LocalDate::compareTo)
                    .orElse(LocalDate.now());
        }
        return LocalDate.now();
    }

    private LocalDate resolveLatestLoadedDate() {
        if (tblCommissionHistory != null && tblCommissionHistory.getItems() != null
                && !tblCommissionHistory.getItems().isEmpty()) {
            return tblCommissionHistory.getItems().stream()
                    .filter(item -> item != null && item.deliveredAt() != null)
                    .map(item -> item.deliveredAt().toLocalDate())
                    .max(LocalDate::compareTo)
                    .orElse(LocalDate.now());
        }
        return LocalDate.now();
    }

    @FXML
    public void onDownloadPdf(ActionEvent event) {
        LocalDate startDate = dpStartDate != null ? dpStartDate.getValue() : null;
        LocalDate endDate = dpEndDate != null ? dpEndDate.getValue() : null;

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            handlePdfFailure(new InvalidDateRangeException(PDF_INVALID_DATE_RANGE_MESSAGE));
            return;
        }

        Window ownerWindow = (btnDownloadPdf != null && btnDownloadPdf.getScene() != null)
                ? btnDownloadPdf.getScene().getWindow()
                : null;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Resumen Financiero en PDF");
        fileChooser.setInitialFileName(buildDefaultPdfFileName(currentRepartidorId, startDate, endDate));
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos PDF (*.pdf)", "*.pdf")
        );

        File selectedFile = fileChooser.showSaveDialog(ownerWindow);
        if (selectedFile == null) {
            return;
        }
        downloadCommissionPdfAsync(selectedFile.toPath());
    }

    public Task<Path> createDownloadPdfTask(Path outputPath) {
        GenerateCommissionPdfCommand command = buildGeneratePdfCommand(outputPath);
        return new Task<>() {
            @Override
            protected Path call() {
                return generateCommissionPdfUseCase.execute(command);
            }
        };
    }

    private GenerateCommissionPdfCommand buildGeneratePdfCommand(Path outputPath) {
        String courierIdSnapshot = this.currentRepartidorId;
        String courierNameSnapshot = resolveCurrentCourierName();
        LocalDate startDate = dpStartDate != null ? dpStartDate.getValue() : null;
        LocalDate endDate = dpEndDate != null ? dpEndDate.getValue() : null;
        return new GenerateCommissionPdfCommand(
                courierIdSnapshot,
                courierNameSnapshot,
                startDate,
                endDate,
                outputPath
        );
    }

    public CompletableFuture<Path> downloadCommissionPdfAsync(Path outputPath) {
        hideErrorMessage();
        setPdfLoadingState(true);

        CompletableFuture<Path> future = new CompletableFuture<>();
        GenerateCommissionPdfCommand command = buildGeneratePdfCommand(outputPath);

        if (isJavaFxToolkitActive()) {
            Task<Path> task = createDownloadPdfTask(outputPath);
            task.setOnSucceeded(event -> {
                Path generatedPath = task.getValue();
                handlePdfSuccess(generatedPath);
                future.complete(generatedPath);
            });
            task.setOnFailed(event -> {
                Throwable exception = task.getException();
                handlePdfFailure(exception);
                future.completeExceptionally(exception);
            });
            Thread.ofVirtual().start(task);
            return future;
        }

        return CompletableFuture.supplyAsync(
                () -> generateCommissionPdfUseCase.execute(command),
                Executors.newVirtualThreadPerTaskExecutor()
        ).whenComplete((generatedPath, throwable) -> {
            if (throwable == null) {
                runOnUiThread(() -> handlePdfSuccess(generatedPath));
            } else {
                Throwable rootCause = (throwable.getCause() != null) ? throwable.getCause() : throwable;
                runOnUiThread(() -> handlePdfFailure(rootCause));
            }
        });
    }

    private void setPdfLoadingState(boolean loading) {
        if (btnDownloadPdf != null) {
            btnDownloadPdf.setDisable(loading);
        }
        if (progressDownloadPdf != null) {
            progressDownloadPdf.setVisible(loading);
            progressDownloadPdf.setManaged(loading);
        }
    }

    private void handlePdfSuccess(Path generatedPath) {
        setPdfLoadingState(false);
        hideErrorMessage();
        if (lblStatusMessage != null) {
            lblStatusMessage.setText(PDF_DOWNLOAD_SUCCESS_MESSAGE + ": " + generatedPath);
        }
        showAlert(Alert.AlertType.INFORMATION, PDF_DOWNLOAD_SUCCESS_MESSAGE, PDF_DOWNLOAD_SUCCESS_MESSAGE);
    }

    private void handlePdfFailure(Throwable exception) {
        setPdfLoadingState(false);
        Throwable cause = unwrapCause(exception);

        if (cause instanceof InvalidDateRangeException) {
            showErrorMessage(PDF_INVALID_DATE_RANGE_MESSAGE);
            showAlert(Alert.AlertType.WARNING, "Rango de fechas inválido", PDF_INVALID_DATE_RANGE_MESSAGE);
            return;
        }
        if (cause instanceof EmptyCommissionHistoryException) {
            showErrorMessage(PDF_EMPTY_PERIOD_MESSAGE);
            showAlert(Alert.AlertType.WARNING, "Sin ganancias registradas", PDF_EMPTY_PERIOD_MESSAGE);
            return;
        }
        if (cause instanceof PdfGenerationException) {
            showErrorMessage(PDF_GENERATION_ERROR_MESSAGE);
            showAlert(Alert.AlertType.ERROR, "Error al generar PDF", PDF_GENERATION_ERROR_MESSAGE);
            return;
        }

        showErrorMessage(PDF_GENERATION_ERROR_MESSAGE);
        showAlert(Alert.AlertType.ERROR, "Error al generar PDF", PDF_GENERATION_ERROR_MESSAGE);
    }

    private Throwable unwrapCause(Throwable throwable) {
        if (throwable == null) {
            return null;
        }
        if (throwable instanceof InvalidDateRangeException
                || throwable instanceof EmptyCommissionHistoryException
                || throwable instanceof PdfGenerationException) {
            return throwable;
        }
        if (throwable.getCause() != null && throwable.getCause() != throwable) {
            return unwrapCause(throwable.getCause());
        }
        return throwable;
    }

    private void showAlert(Alert.AlertType alertType, String title, String content) {
        if (!isJavaFxToolkitActive()) {
            return;
        }
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private boolean isJavaFxToolkitActive() {
        try {
            return Platform.isFxApplicationThread();
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private void runOnUiThread(Runnable action) {
        try {
            if (Platform.isFxApplicationThread()) {
                action.run();
            } else {
                Platform.runLater(action);
            }
        } catch (IllegalStateException exception) {
            action.run();
        }
    }

    public void showBreakdownForOrder(String orderId) {
        try {
            CommissionBreakdown breakdown = getOrderCommissionBreakdownUseCase.execute(
                    new GetOrderCommissionBreakdownQuery(currentRepartidorId, orderId)
            );
            hideErrorMessage();
            renderBreakdown(breakdown);
        } catch (OrderNotDeliveredException exception) {
            hideBreakdownPanel();
            showErrorMessage(exception.getMessage());
        } catch (IllegalArgumentException exception) {
            hideBreakdownPanel();
            showErrorMessage(exception.getMessage());
        }
    }

    public void renderBreakdown(CommissionBreakdown breakdown) {
        if (breakdown == null) {
            hideBreakdownPanel();
            return;
        }

        if (vboxBreakdownPanel != null) {
            vboxBreakdownPanel.setVisible(true);
            vboxBreakdownPanel.setManaged(true);
        }
        if (lblBreakdownOrderId != null) {
            lblBreakdownOrderId.setText("Pedido: " + breakdown.orderId());
        }
        if (lblBreakdownTotal != null) {
            lblBreakdownTotal.setText(formatCurrency(breakdown.totalAmount()));
        }
        if (lblBaseFareAmount != null) {
            lblBaseFareAmount.setText(formatCurrency(breakdown.baseFare()));
        }
        if (lblBaseFarePercentage != null) {
            lblBaseFarePercentage.setText(breakdown.formattedBaseFarePercentage());
        }
        if (lblTipsAmount != null) {
            lblTipsAmount.setText(formatCurrency(breakdown.tipsAmount()));
        }
        if (lblTipsPercentage != null) {
            lblTipsPercentage.setText(breakdown.formattedTipsPercentage());
        }
        if (lblAttendanceBonusAmount != null) {
            lblAttendanceBonusAmount.setText(formatCurrency(breakdown.attendanceBonus()));
        }
        if (lblAttendanceBonusPercentage != null) {
            lblAttendanceBonusPercentage.setText(breakdown.formattedAttendanceBonusPercentage());
        }

        double totalWidth = (hboxPercentageBar != null && hboxPercentageBar.getWidth() > 0)
                ? hboxPercentageBar.getWidth()
                : DEFAULT_BAR_TOTAL_WIDTH;

        double baseWidth = totalWidth * (breakdown.baseFarePercentage().doubleValue() / 100.0);
        double tipsWidth = totalWidth * (breakdown.tipsPercentage().doubleValue() / 100.0);
        double bonusWidth = totalWidth * (breakdown.attendanceBonusPercentage().doubleValue() / 100.0);

        updateBarSegment(barBaseFareSegment, baseWidth);
        updateBarSegment(barTipsSegment, tipsWidth);
        updateBarSegment(barAttendanceBonusSegment, bonusWidth);

        if (lblPercentageBarSummary != null) {
            lblPercentageBarSummary.setText(
                    "Distribución porcentual (" + CommissionBreakdown.formatPercentage(breakdown.totalPercentage()) + "): "
                            + "Tarifa base " + breakdown.formattedBaseFarePercentage()
                            + " (" + formatCurrency(breakdown.baseFare()) + ") | "
                            + "Propinas " + breakdown.formattedTipsPercentage()
                            + " (" + formatCurrency(breakdown.tipsAmount()) + ") | "
                            + "Bono de asistencia " + breakdown.formattedAttendanceBonusPercentage()
                            + " (" + formatCurrency(breakdown.attendanceBonus()) + ")"
            );
        }
    }

    private void updateBarSegment(Region segment, double width) {
        if (segment == null) {
            return;
        }
        boolean visible = width > 0.0;
        segment.setVisible(visible);
        segment.setManaged(visible);
        segment.setMinWidth(visible ? width : 0.0);
        segment.setPrefWidth(visible ? width : 0.0);
        segment.setMaxWidth(visible ? width : 0.0);
    }

    private void hideBreakdownPanel() {
        if (vboxBreakdownPanel != null) {
            vboxBreakdownPanel.setVisible(false);
            vboxBreakdownPanel.setManaged(false);
        }
        updateBarSegment(barBaseFareSegment, 0.0);
        updateBarSegment(barTipsSegment, 0.0);
        updateBarSegment(barAttendanceBonusSegment, 0.0);
    }

    private void renderFilteredResult(
            FilteredEarningsResult result,
            LocalDate startDate,
            LocalDate endDate
    ) {
        EarningsSummary summary = result.summary();
        List<CommissionHistoryItem> deliveries = result.deliveries();

        if (lblTotalEarnings != null) {
            lblTotalEarnings.setText(formatCurrency(summary.totalEarnings()));
        }
        if (lblDeliveriesCount != null) {
            lblDeliveriesCount.setText(String.valueOf(summary.completedDeliveriesCount()));
        }

        if (tblCommissionHistory != null) {
            tblCommissionHistory.setItems(FXCollections.observableArrayList(deliveries));
            if (!deliveries.isEmpty()) {
                tblCommissionHistory.getSelectionModel().selectFirst();
            } else {
                hideBreakdownPanel();
            }
        } else if (!deliveries.isEmpty()) {
            showBreakdownForOrder(deliveries.getFirst().orderId());
        } else {
            hideBreakdownPanel();
        }

        if (deliveries.isEmpty() || !summary.hasCompletedDeliveries()) {
            if (tblCommissionHistory != null) {
                tblCommissionHistory.setPlaceholder(new Label(EMPTY_FILTER_PERIOD_MESSAGE));
            }
            if (lblStatusMessage != null) {
                lblStatusMessage.setText(EMPTY_FILTER_PERIOD_MESSAGE);
            }
        } else {
            if (tblCommissionHistory != null) {
                tblCommissionHistory.setPlaceholder(new Label(EMPTY_HISTORY_MESSAGE));
            }
            if (lblStatusMessage != null) {
                lblStatusMessage.setText(
                        "Mostrando entregas del " + startDate.format(DATE_FORMATTER)
                                + " al " + endDate.format(DATE_FORMATTER) + "."
                );
            }
        }
        if (btnDownloadPdf != null) {
            btnDownloadPdf.setDisable(false);
        }
    }

    private void showErrorMessage(String message) {
        if (lblErrorMessage != null) {
            lblErrorMessage.setText(message);
            lblErrorMessage.setVisible(true);
            lblErrorMessage.setManaged(true);
        }
    }

    private void hideErrorMessage() {
        if (lblErrorMessage != null) {
            lblErrorMessage.setText("");
            lblErrorMessage.setVisible(false);
            lblErrorMessage.setManaged(false);
        }
    }

    public static String formatCurrency(BigDecimal amount) {
        BigDecimal safeAmount = (amount != null) ? amount : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("es", "AR"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat decimalFormat = new DecimalFormat("#,##0.00", symbols);
        return "$ " + decimalFormat.format(safeAmount);
    }
}
