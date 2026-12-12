package com.sanchay.ui.insurance;

import com.sanchay.model.FamilyMember;
import com.sanchay.model.InsurancePolicy;
import com.sanchay.service.DataStore;
import com.sanchay.service.MoneyFormatter;
import com.sanchay.ui.UiUtils;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Household health and term insurance register. */
public class InsuranceScreen {
    private final StackPane view = new StackPane();
    public InsuranceScreen() { refresh(); }
    public Node getView() { return view; }
    public void refresh() { buildView(); }

    private void buildView() {
        DataStore store = DataStore.getInstance();
        VBox content = new VBox(18);
        content.getStyleClass().add("main-panel");
        content.setPadding(new Insets(24));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox heading = new VBox(3);
        Label title = new Label("Insurance");
        title.getStyleClass().add("screen-title");
        Label subtitle = new Label("Track household health and term coverage, including employer benefits.");
        subtitle.getStyleClass().add("text-hint");
        heading.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button add = new Button("+ Add Policy");
        add.getStyleClass().add("btn-gold");
        add.setOnAction(e -> { editPolicy(null); buildView(); });
        header.getChildren().addAll(heading, spacer, add);
        content.getChildren().add(header);

        long healthCover = store.getInsurancePolicies().stream().filter(p -> p.getType() == InsurancePolicy.Type.HEALTH).mapToLong(InsurancePolicy::getCoveragePaise).sum();
        long termCover = store.getInsurancePolicies().stream().filter(p -> p.getType() == InsurancePolicy.Type.TERM).mapToLong(InsurancePolicy::getCoveragePaise).sum();
        HBox summary = new HBox(12,
                summaryCard("HEALTH COVER", MoneyFormatter.format(healthCover)),
                summaryCard("TERM COVER", MoneyFormatter.format(termCover)),
                summaryCard("POLICIES", String.valueOf(store.getInsurancePolicies().size())));
        content.getChildren().add(summary);

        TableView<InsurancePolicy> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No insurance policies yet. Add personal or employer provided coverage."));
        table.getItems().setAll(store.getInsurancePolicies());
        table.getColumns().add(column("TYPE", p -> p.getType() == null ? "—" : titleCase(p.getType().name()), 85));
        table.getColumns().add(column("POLICY", p -> safe(p.getPolicyName(), p.getType() == null ? "Policy" : titleCase(p.getType().name())), 150));
        table.getColumns().add(column("PROVIDER", p -> safe(p.getProvider(), "—"), 110));
        table.getColumns().add(column("SOURCE", p -> p.getSource() == InsurancePolicy.Source.EMPLOYER ? "Employer · " + safe(p.getEmployer(), "Group") : "Personal" , 120));
        table.getColumns().add(column("COVERAGE", p -> MoneyFormatter.format(p.getCoveragePaise()), 100));
        table.getColumns().add(column("INSURED", p -> memberNames(p, store), 140));
        table.getColumns().add(column("RENEWAL / END", p -> formatDate(p.getRenewalDate() != null ? p.getRenewalDate() : p.getEndDate()), 105));
        TableColumn<InsurancePolicy, Void> actions = new TableColumn<>("");
        actions.setMinWidth(86); actions.setMaxWidth(86);
        actions.setCellFactory(tc -> new TableCell<>() {
            private final Button details = new Button("ⓘ");
            private final Button delete = new Button("×");
            { details.getStyleClass().add("btn-icon"); details.setTooltip(new Tooltip("Details")); delete.getStyleClass().add("btn-danger-sm"); delete.setTooltip(new Tooltip("Delete policy")); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                InsurancePolicy p = empty ? null : getTableRow().getItem();
                if (p == null) { setGraphic(null); return; }
                details.setOnAction(e -> showPolicyDetails(p));
                delete.setOnAction(e -> {
                    ButtonType deleteType = new ButtonType("Delete", ButtonBar.ButtonData.YES);
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this insurance policy?", ButtonType.CANCEL, deleteType);
                    confirm.setHeaderText("Delete Policy");
                    confirm.showAndWait().filter(b -> b == deleteType).ifPresent(b -> { store.deleteInsurancePolicy(p.getId()); buildView(); });
                });
                setGraphic(new HBox(4, details, delete));
            }
        });
        table.getColumns().add(actions);
        VBox card = new VBox(table); card.getStyleClass().add("table-card"); card.setPadding(new Insets(8));
        VBox.setVgrow(table, Priority.ALWAYS);
        content.getChildren().add(card);
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); scroll.getStyleClass().add("scroll-page-bg");
        view.getChildren().setAll(scroll);
    }

    private VBox summaryCard(String label, String value) {
        VBox card = new VBox(6); card.getStyleClass().add("table-card"); card.setPadding(new Insets(14));
        Label caption = new Label(label); caption.getStyleClass().add("section-group-label");
        Label amount = new Label(value); amount.getStyleClass().add("text-step-title");
        card.getChildren().addAll(caption, amount); HBox.setHgrow(card, Priority.ALWAYS); card.setMaxWidth(Double.MAX_VALUE); return card;
    }

    private void showPolicyDetails(InsurancePolicy policy) {
        VBox panel = new VBox(16);
        panel.getStyleClass().add("main-panel");
        panel.setPadding(new Insets(24));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Button back = new Button("←");
        back.getStyleClass().add("btn-secondary");
        back.setTooltip(new Tooltip("Back to insurance policies"));
        back.setOnAction(e -> buildView());
        Label title = new Label(safe(policy.getPolicyName(), "Insurance Policy") + " — Details");
        title.getStyleClass().add("screen-title");
        header.getChildren().addAll(back, title);

        VBox details = new VBox(8);
        details.getChildren().addAll(
                detailLine("Type", policy.getType() == null ? "—" : titleCase(policy.getType().name())),
                detailLine("Provider", safe(policy.getProvider(), "—")),
                detailLine("Source", policy.getSource() == InsurancePolicy.Source.EMPLOYER ? "Employer · " + safe(policy.getEmployer(), "Group") : "Personal"),
                detailLine("Policy number", safe(policy.getPolicyNumber(), "—")),
                detailLine("Coverage", MoneyFormatter.format(policy.getCoveragePaise())),
                detailLine("Premium", policy.getSource() == InsurancePolicy.Source.EMPLOYER ? "Provided by employer" : MoneyFormatter.format(policy.getPremiumPaise()) + " · " + safe(policy.getPremiumFrequency(), "Yearly")),
                detailLine("Covered people", safe(memberNames(policy, DataStore.getInstance()), "—")),
                detailLine("Start date", formatDate(policy.getStartDate())),
                detailLine("Renewal date", formatDate(policy.getRenewalDate())),
                detailLine("End date", formatDate(policy.getEndDate())),
                detailLine("Nominee", safe(policy.getNominee(), "—")),
                detailLine("Notes", safe(policy.getNotes(), "—")));

        Button edit = new Button("Edit");
        edit.getStyleClass().add("btn-gold");
        edit.setOnAction(e -> {
            editPolicy(policy);
            showPolicyDetails(policy);
        });
        HBox actions = new HBox(edit);
        actions.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().addAll(header, details, actions);

        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-page-bg");
        view.getChildren().setAll(scroll);
    }

    private HBox detailLine(String label, String value) {
        Label key = new Label(label);
        key.getStyleClass().add("form-label");
        key.setMinWidth(180);
        Label text = new Label(value);
        text.getStyleClass().add("text-form-value");
        text.setWrapText(true);
        HBox line = new HBox(12, key, text);
        line.setAlignment(Pos.TOP_LEFT);
        line.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(text, Priority.ALWAYS);
        return line;
    }

    private TableColumn<InsurancePolicy, String> column(String title, java.util.function.Function<InsurancePolicy, String> value, double width) {
        TableColumn<InsurancePolicy, String> col = new TableColumn<>(title); col.setPrefWidth(width); col.setMinWidth(Math.min(width, 80));
        col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(value.apply(d.getValue()))); return col;
    }

    private void editPolicy(InsurancePolicy existing) {
        boolean isNew = existing == null;
        InsurancePolicy policy = isNew ? new InsurancePolicy() : existing;
        Dialog<Boolean> dialog = new Dialog<>();
        UiUtils.initDialog(dialog, isNew ? "Add Insurance Policy" : "Edit Insurance Policy", isNew ? "+" : "✎", 560);
        GridPane form = UiUtils.buildFormGrid(145); form.setPadding(new Insets(16));
        int row = 0;
        ComboBox<InsurancePolicy.Type> type = new ComboBox<>(); type.getItems().setAll(InsurancePolicy.Type.values()); type.setValue(policy.getType() == null ? InsurancePolicy.Type.HEALTH : policy.getType()); type.setMaxWidth(Double.MAX_VALUE);
        type.setConverter(enumConverter());
        ComboBox<InsurancePolicy.Source> source = new ComboBox<>(); source.getItems().setAll(InsurancePolicy.Source.values()); source.setValue(policy.getSource() == null ? InsurancePolicy.Source.PERSONAL : policy.getSource()); source.setMaxWidth(Double.MAX_VALUE); source.setConverter(enumConverter());
        TextField provider = field(policy.getProvider(), "Insurer or benefits provider");
        TextField name = field(policy.getPolicyName(), "Policy name");
        TextField number = field(policy.getPolicyNumber(), "Optional; avoid full sensitive identifiers");
        TextField employer = field(policy.getEmployer(), "Employer name (for group cover)");
        Label employerLabel = new Label("Employer");
        TextField cover = field(policy.getCoveragePaise() == 0 ? "" : BigDecimal.valueOf(policy.getCoveragePaise(), 2).toPlainString(), "Amount in " + DataStore.getInstance().getCurrency());
        TextField premium = field(policy.getPremiumPaise() == 0 ? "" : BigDecimal.valueOf(policy.getPremiumPaise(), 2).toPlainString(), "Personal policy premium");
        ComboBox<String> frequency = new ComboBox<>(); frequency.getItems().setAll("Monthly", "Quarterly", "Half-yearly", "Yearly", "Every 2 years"); frequency.setValue(policy.getPremiumFrequency() == null ? "Yearly" : policy.getPremiumFrequency()); frequency.setMaxWidth(Double.MAX_VALUE);
        DatePicker start = UiUtils.createDatePicker(policy.getStartDate());
        DatePicker renewal = UiUtils.createDatePicker(policy.getRenewalDate());
        DatePicker end = UiUtils.createDatePicker(policy.getEndDate());
        TextField nominee = field(policy.getNominee(), "Nominee / beneficiary");
        TextArea notes = new TextArea(policy.getNotes() == null ? "" : policy.getNotes()); notes.setPromptText("Key limits, waiting periods, exclusions, claim contacts…"); notes.setPrefRowCount(3); notes.setWrapText(true);
        List<CheckBox> memberChecks = new ArrayList<>();
        VBox memberBox = new VBox(5);
        for (FamilyMember member : DataStore.getInstance().getFamilyMembers()) {
            CheckBox check = new CheckBox(member.getName()); check.setSelected(policy.getInsuredMemberIds() != null && policy.getInsuredMemberIds().contains(member.getId())); memberChecks.add(check); memberBox.getChildren().add(check);
        }
        if (memberChecks.isEmpty()) memberBox.getChildren().add(new Label("Add household members in Profile to link covered people."));

        UiUtils.addFormRow(form, row++, "Policy type", type);
        UiUtils.addFormRow(form, row++, "Provided by", source);
        UiUtils.addFormRow(form, row++, "Provider", provider);
        UiUtils.addFormRow(form, row++, "Policy name", name);
        UiUtils.addFormRow(form, row++, "Policy number", number);
        employerLabel.getStyleClass().add("form-label");
        form.add(employerLabel, 0, row);
        form.add(employer, 1, row++);
        GridPane.setFillWidth(employer, true);
        UiUtils.addFormRow(form, row++, "Coverage amount", cover);
        UiUtils.addFormRow(form, row++, "Premium amount", premium);
        UiUtils.addFormRow(form, row++, "Premium frequency", frequency);
        UiUtils.addFormRow(form, row++, "Start date", start);
        UiUtils.addFormRow(form, row++, "Renewal date", renewal);
        UiUtils.addFormRow(form, row++, "End date", end);
        UiUtils.addFormRow(form, row++, "Covered people", memberBox);
        UiUtils.addFormRow(form, row++, "Nominee", nominee);
        UiUtils.addFormRow(form, row, "Notes", notes);
        source.valueProperty().addListener((obs, old, val) -> { boolean group = val == InsurancePolicy.Source.EMPLOYER; employer.setDisable(!group); premium.setDisable(group); frequency.setDisable(group); });
        boolean group = source.getValue() == InsurancePolicy.Source.EMPLOYER; employer.setDisable(!group); premium.setDisable(group); frequency.setDisable(group);
        employer.visibleProperty().bind(source.valueProperty().isEqualTo(InsurancePolicy.Source.EMPLOYER));
        employer.managedProperty().bind(employer.visibleProperty());
        employerLabel.visibleProperty().bind(employer.visibleProperty());
        employerLabel.managedProperty().bind(employer.visibleProperty());
        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        formScroll.getStyleClass().add("scroll-transparent");
        form.setMinWidth(0);
        GridPane.setHgrow(notes, Priority.ALWAYS);
        dialog.getDialogPane().setContent(formScroll);
        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String error = null;
            Node invalidField = null;
            if (name.getText().isBlank()) {
                error = "Enter a policy name.";
                invalidField = name;
            } else if (provider.getText().isBlank()) {
                error = "Enter the insurer or benefits provider.";
                invalidField = provider;
            } else {
                try {
                    parseMoney(cover.getText());
                } catch (RuntimeException ex) {
                    error = ex.getMessage();
                    invalidField = cover;
                }
                if (error == null && source.getValue() == InsurancePolicy.Source.PERSONAL) {
                    try {
                        parseMoney(premium.getText());
                    } catch (RuntimeException ex) {
                        error = ex.getMessage();
                        invalidField = premium;
                    }
                }
            }
            if (error != null) {
                event.consume();
                Alert alert = new Alert(Alert.AlertType.ERROR, error, ButtonType.OK);
                alert.setHeaderText("Check policy details");
                alert.showAndWait();
                invalidField.requestFocus();
            }
        });
        dialog.setResultConverter(button -> {
            if (button != saveType) return false;
            try {
                if (name.getText().isBlank() || provider.getText().isBlank()) throw new IllegalArgumentException("Enter a policy name and provider.");
                policy.setType(type.getValue()); policy.setSource(source.getValue()); policy.setProvider(provider.getText().trim()); policy.setPolicyName(name.getText().trim());
                policy.setPolicyNumber(blankToNull(number.getText())); policy.setEmployer(blankToNull(employer.getText()));
                policy.setCoveragePaise(parseMoney(cover.getText())); policy.setPremiumPaise(source.getValue() == InsurancePolicy.Source.PERSONAL ? parseMoney(premium.getText()) : 0);
                policy.setPremiumFrequency(frequency.getValue()); policy.setStartDate(start.getValue()); policy.setRenewalDate(renewal.getValue()); policy.setEndDate(end.getValue());
                policy.setInsuredMemberIds(memberChecks.stream().filter(CheckBox::isSelected).map(c -> DataStore.getInstance().getFamilyMembers().stream().filter(m -> m.getName().equals(c.getText())).map(FamilyMember::getId).findFirst().orElse(null)).filter(java.util.Objects::nonNull).collect(Collectors.toList()));
                policy.setNominee(blankToNull(nominee.getText())); policy.setNotes(blankToNull(notes.getText()));
                if (isNew) DataStore.getInstance().addInsurancePolicy(policy); else DataStore.getInstance().updateInsurancePolicy(policy);
                return true;
            } catch (RuntimeException ex) {
                Alert alert = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK); alert.setHeaderText("Check policy details"); alert.showAndWait(); return false;
            }
        });
        dialog.showAndWait();
    }

    private TextField field(String value, String prompt) { TextField f = new TextField(value == null ? "" : value); f.setPromptText(prompt); f.setMaxWidth(Double.MAX_VALUE); f.setMinWidth(0); return f; }
    private static long parseMoney(String text) { if (text == null || text.isBlank()) return 0; BigDecimal value = new BigDecimal(text.trim()); if (value.signum() < 0) throw new IllegalArgumentException("Amounts cannot be negative."); return value.movePointRight(2).longValueExact(); }
    private static String blankToNull(String text) { return text == null || text.isBlank() ? null : text.trim(); }
    private static String safe(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    private static String titleCase(String value) { return value.charAt(0) + value.substring(1).toLowerCase(); }
    private static String formatDate(LocalDate date) { return date == null ? "—" : date.format(DataStore.getInstance().getDateFormatter()); }
    private static String memberNames(InsurancePolicy policy, DataStore store) { return policy.getInsuredMemberIds() == null ? "—" : policy.getInsuredMemberIds().stream().map(id -> store.getFamilyMembers().stream().filter(m -> id.equals(m.getId())).map(FamilyMember::getName).findFirst().orElse(null)).filter(java.util.Objects::nonNull).collect(Collectors.joining(", ")); }
    private static <T extends Enum<T>> javafx.util.StringConverter<T> enumConverter() { return new javafx.util.StringConverter<>() { public String toString(T value) { return value == null ? "" : titleCase(value.name()); } public T fromString(String text) { return null; } }; }
}
