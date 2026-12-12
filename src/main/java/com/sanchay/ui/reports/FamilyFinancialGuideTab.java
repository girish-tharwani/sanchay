package com.sanchay.ui.reports;

import com.sanchay.model.*;
import com.sanchay.service.DataStore;
import com.sanchay.service.MoneyFormatter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Household handover report for family members. */
class FamilyFinancialGuideTab {
    private record Section(String title, List<String> columns, List<List<String>> rows, List<String> accountIds) {
        Section(String title, List<String> columns, List<List<String>> rows) {
            this(title, columns, rows, java.util.Collections.nCopies(rows.size(), null));
        }
    }

    private final ScrollPane view;
    private final VBox content = new VBox(18);
    private final Consumer<Account> onAccountSelected;
    private List<Section> sections = List.of();

    FamilyFinancialGuideTab(Consumer<Account> onAccountSelected) {
        this.onAccountSelected = onAccountSelected;
        content.setPadding(new Insets(18, 0, 24, 0));
        view = new ScrollPane(content);
        view.setFitToWidth(true);
        view.getStyleClass().add("scroll-page-bg");
        refresh();
    }

    Node getView() { return view; }

    void refresh() {
        DataStore ds = DataStore.getInstance();
        sections = buildSections(ds);
        content.getChildren().clear();

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox intro = new VBox(4);
        Label heading = new Label("Family Financial Guide");
        heading.getStyleClass().add("text-section-title");
        Label hint = new Label("A household overview to help your family understand the finances and what needs attention.");
        hint.getStyleClass().add("text-body-muted");
        intro.getChildren().addAll(heading, hint);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button export = new Button("⬇ Save Printable Guide");
        export.getStyleClass().add("btn-gold");
        export.setOnAction(e -> saveGuide(export));
        actions.getChildren().addAll(intro, spacer, export);
        content.getChildren().add(actions);

        for (Section section : sections) content.getChildren().add(buildSection(section));
        Label note = new Label("This guide reflects information recorded in Sanchay. Check original statements and policy documents for current balances, terms, and instructions.");
        note.getStyleClass().add("text-body-muted");
        note.setWrapText(true);
        content.getChildren().add(note);
    }

    private Node buildSection(Section section) {
        VBox block = new VBox(8);
        Label heading = new Label(section.title());
        heading.getStyleClass().add("section-group-label");
        GridPane grid = new GridPane();
        grid.getStyleClass().add("table-card");
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));
        for (int c = 0; c < section.columns().size(); c++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setHgrow(Priority.ALWAYS);
            constraint.setPercentWidth(100.0 / section.columns().size());
            grid.getColumnConstraints().add(constraint);
            Label header = new Label(section.columns().get(c));
            header.getStyleClass().add("form-label");
            grid.add(header, c, 0);
        }
        int row = 1;
        if (section.rows().isEmpty()) {
            Label empty = new Label("No information recorded.");
            empty.getStyleClass().add("text-body-muted");
            grid.add(empty, 0, row);
            GridPane.setColumnSpan(empty, section.columns().size());
        } else {
            for (int dataRow = 0; dataRow < section.rows().size(); dataRow++) {
                List<String> values = section.rows().get(dataRow);
                for (int c = 0; c < section.columns().size(); c++) {
                    String text = c < values.size() ? values.get(c) : "";
                    String linkedAccountId = c == 0 && dataRow < section.accountIds().size()
                            ? section.accountIds().get(dataRow) : null;
                    if (linkedAccountId != null) {
                        Hyperlink link = new Hyperlink(text);
                        link.getStyleClass().add("link-teal");
                        link.setOnAction(e -> DataStore.getInstance().getAccounts().stream()
                                .filter(account -> linkedAccountId.equals(account.getId()))
                                .findFirst().ifPresent(onAccountSelected));
                        link.setWrapText(true);
                        link.setMaxWidth(Double.MAX_VALUE);
                        grid.add(link, c, row);
                    } else {
                        Label value = new Label(text);
                        value.getStyleClass().add("text-form-value");
                        value.setWrapText(true);
                        value.setMaxWidth(Double.MAX_VALUE);
                        grid.add(value, c, row);
                    }
                }
                row++;
            }
        }
        block.getChildren().addAll(heading, grid);
        return block;
    }

    private List<Section> buildSections(DataStore ds) {
        List<Section> result = new ArrayList<>();

        List<List<String>> bankRows = new ArrayList<>();
        List<String> bankIds = new ArrayList<>();
        List<List<String>> investmentRows = new ArrayList<>();
        List<String> investmentIds = new ArrayList<>();
        List<List<String>> liabilityRows = new ArrayList<>();
        List<String> liabilityIds = new ArrayList<>();
        for (Account account : ds.getAccounts()) {
            if (!account.isActive()) continue;
            if (account instanceof BankAccount bank) {
                long balancePaise = ds.getBankBalancePaise(bank.getId());
                if (balancePaise == 0) continue;
                bankRows.add(List.of(text(bank.getName()), joinAvailable(bank.getBankName(), bank.getBranchName()),
                        text(bank.getAccountNumber()) + (blank(bank.getIfscCode()) ? "" : " · IFSC " + bank.getIfscCode()),
                        MoneyFormatter.format(balancePaise), text(account.getNotes())));
                bankIds.add(account.getId());
            } else if (account instanceof CreditCardAccount card) {
                liabilityRows.add(List.of(text(card.getName()), text(card.getBankIssuer()), text(card.getCardNumber()),
                        liabilityBalance(ds.getCreditCardOutstandingPaise(card.getId())),
                        text(account.getNotes())));
                liabilityIds.add(account.getId());
            } else if (account instanceof InvestmentAccount investment) {
                MarketValueEntry latestValue = ds.getLatestMarketValue(investment.getId());
                investmentRows.add(List.of(text(investment.getName()), text(investment.getInstitutionName()), text(investment.getFolioAccountNumber()),
                        MoneyFormatter.format(recordedInvestmentValue(ds, investment)),
                        latestValue == null ? "—" : MoneyFormatter.format(latestValue.getMarketValuePaise()), text(account.getNotes())));
                investmentIds.add(account.getId());
            } else if (account instanceof LoanAccount loan) {
                liabilityRows.add(List.of(text(loan.getName()), text(loan.getLenderName()), text(loan.getLoanAccountNumber()),
                        liabilityBalance(ds.getLoanOutstandingPaise(loan)), text(account.getNotes())));
                liabilityIds.add(account.getId());
            }
        }
        result.add(new Section("Bank Accounts", List.of("Name", "Institution", "Account", "Balance", "Notes"), bankRows, bankIds));
        result.add(new Section("Investment Accounts", List.of("Name", "Institution", "Account / Folio", "Invested Amount", "Market Value", "Notes"), investmentRows, investmentIds));
        result.add(new Section("Liabilities", List.of("Name", "Institution / Lender", "Account", "Outstanding Balance", "Notes"), liabilityRows, liabilityIds));

        List<List<String>> insurance = new ArrayList<>();
        for (InsurancePolicy policy : ds.getInsurancePolicies()) {
            String provider = text(policy.getProvider()) + (policy.getPolicyNumber() == null || policy.getPolicyNumber().isBlank() ? "" : " · Policy " + policy.getPolicyNumber());
            String source = policy.getSource() == InsurancePolicy.Source.EMPLOYER ? "Employer · " + text(policy.getEmployer()) : "Personal";
            insurance.add(List.of(title(policy.getType()), text(policy.getPolicyName()), provider, source,
                    MoneyFormatter.format(policy.getCoveragePaise()),
                    policy.getSource() == InsurancePolicy.Source.EMPLOYER ? "Employer provided" : MoneyFormatter.format(policy.getPremiumPaise()) + " · " + text(policy.getPremiumFrequency()),
                    memberNames(policy, ds), date(policy.getStartDate()), date(policy.getRenewalDate()), date(policy.getEndDate()), text(policy.getNominee()), text(policy.getNotes())));
        }
        result.add(new Section("Insurance", List.of("Type", "Policy", "Provider / number", "Source", "Coverage", "Premium", "Covered people", "Start", "Renewal", "End", "Nominee", "Notes"), insurance));

        return result;
    }

    private long recordedInvestmentValue(DataStore ds, InvestmentAccount account) {
        long value = ds.getBaseInvestedPaise(account);
        for (Transaction transaction : ds.getTransactions()) {
            if (transaction.getType() == Transaction.Type.INVESTMENT && account.getId().equals(transaction.getToAccountId())) value += transaction.getAmountPaise();
            if (transaction.getType() == Transaction.Type.TRANSFER && account.getId().equals(transaction.getFromAccountId())) value -= transaction.getAmountPaise();
            if (transaction.getType() == Transaction.Type.REDEEM && account.getId().equals(transaction.getFromAccountId())) {
                long principal = transaction.getRedeemDetails() == null ? 0 : transaction.getRedeemDetails().getPrincipalPaise();
                value -= principal > 0 ? principal : transaction.getAmountPaise();
            }
        }
        return Math.max(0, value);
    }

    private String memberNames(InsurancePolicy policy, DataStore ds) {
        if (policy.getInsuredMemberIds() == null) return "—";
        return policy.getInsuredMemberIds().stream().map(id -> ds.getFamilyMembers().stream().filter(m -> id.equals(m.getId())).map(FamilyMember::getName).findFirst().orElse(null)).filter(java.util.Objects::nonNull).reduce((a, b) -> a + ", " + b).orElse("—");
    }

    private String date(LocalDate date) { return date == null ? "—" : date.format(DataStore.getInstance().getDateFormatter()); }
    private String text(String value) { return value == null || value.isBlank() ? "—" : value; }
    private String liabilityBalance(long paise) { return paise > 0 ? "(" + MoneyFormatter.format(paise) + ")" : MoneyFormatter.format(paise); }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String joinAvailable(String first, String second) {
        if (blank(first)) return text(second);
        if (blank(second)) return first;
        return first + " · " + second;
    }
    private String title(Enum<?> value) {
        if (value == null) return "—";
        String[] words = value.name().toLowerCase().split("_");
        List<String> titled = new ArrayList<>();
        for (String word : words) titled.add(Character.toUpperCase(word.charAt(0)) + word.substring(1));
        return String.join(" ", titled);
    }

    private void saveGuide(Node owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Family Financial Guide");
        chooser.setInitialFileName("Family-Financial-Guide.html");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML document", "*.html"));
        java.io.File file = chooser.showSaveDialog(owner.getScene().getWindow());
        if (file == null) return;
        try {
            Files.writeString(file.toPath(), buildHtml(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Could not save the guide: " + ex.getMessage(), ButtonType.OK);
            alert.setHeaderText("Save failed");
            alert.showAndWait();
        }
    }

    private String buildHtml() {
        DataStore ds = DataStore.getInstance();
        StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"><title>Family Financial Guide</title><style>body{font:14px Arial,sans-serif;color:#263238;max-width:1100px;margin:32px auto;padding:0 20px}h1{color:#176b68}h2{margin-top:28px;color:#176b68;border-bottom:1px solid #b9d8d5;padding-bottom:6px}table{border-collapse:collapse;width:100%;margin:10px 0 20px;table-layout:fixed}th,td{border:1px solid #d7e2e1;padding:7px;text-align:left;vertical-align:top;overflow-wrap:anywhere}th{background:#eff7f6}.note{color:#5c6b70;margin-top:24px}@media print{body{margin:0 auto;padding:0 10px}h2{break-after:avoid}tr{break-inside:avoid}}</style></head><body>");
        html.append("<h1>Family Financial Guide</h1><p>Generated ").append(escape(LocalDate.now().format(ds.getDateFormatter()))).append("</p>");
        for (Section section : sections) {
            html.append("<h2>").append(escape(section.title())).append("</h2><table><thead><tr>");
            for (String column : section.columns()) html.append("<th>").append(escape(column)).append("</th>");
            html.append("</tr></thead><tbody>");
            if (section.rows().isEmpty()) html.append("<tr><td colspan=\"").append(section.columns().size()).append("\">No information recorded.</td></tr>");
            for (List<String> row : section.rows()) {
                html.append("<tr>");
                for (int i = 0; i < section.columns().size(); i++) html.append("<td>").append(escape(i < row.size() ? row.get(i) : "")).append("</td>");
                html.append("</tr>");
            }
            html.append("</tbody></table>");
        }
        html.append("<p class=\"note\">This guide reflects information recorded in Sanchay. Check original statements and policy documents for current balances, terms, and instructions.</p></body></html>");
        return html.toString();
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
